package com.moa.api.service.user;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.moa.api.dto.role.GrantBlock;
import com.moa.api.dto.user.CreatedUserDto;
import com.moa.api.dto.user.PurgePendingFilter;
import com.moa.api.dto.user.PurgePendingStatus;
import com.moa.api.dto.user.UserAdminDto;
import com.moa.api.entity.user.User;
import com.moa.api.entity.user.UserProfile;
import com.moa.api.repository.reader.user.UserAdminReader;
import com.moa.api.repository.reader.user.UserProfileReader;
import com.moa.api.repository.reader.user.UserReader;
import com.moa.api.repository.reader.user.UserSocialAccountReader;
import com.moa.api.repository.writer.user.UserAdminWriter;
import com.moa.api.repository.writer.user.UserProfileWriter;
import com.moa.common.audit.AuditProperties;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.Role;

import lombok.RequiredArgsConstructor;

/**
 * 사용자 관리 (선택 헬퍼 user-admin).
 *
 * <ul>
 *   <li>moa: 계정 종류(USER 회원, ADMIN 관리자 계정)는 사용자 관리 권한으로 만들고 바꾼다. 키트의 "ADMIN은 ADMIN만"을 없앴다
 *       (specs/002-admin-users FR-005, research R9)</li>
 *   <li>moa: 어느 계정을 다룰 수 있는지(최고 관리자 계정은 최고 관리자만, 관리자 계정은 권한이 내 안쪽일 때만)는
 *       UserAdminApplication이 역할 쪽과 함께 정해 {@link #requireNotProtected}로 넘긴다 (FR-007)</li>
 *   <li>자기 자신의 역할 바꾸기·잠그기·지우기는 B001</li>
 *   <li>시스템 계정(app.audit.system-actor-id)은 목록에 없고 건드릴 수 없다 (R001)</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class UserAdminService {

	private static final String TEMPORARY_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#$%";
	private static final int TEMPORARY_LENGTH = 12;
	private static final SecureRandom RANDOM = new SecureRandom();

	private final UserReader userReader;
	private final UserAdminReader userAdminReader;
	private final UserAdminWriter userAdminWriter;
	private final PasswordEncoder passwordEncoder;
	private final AuditProperties auditProperties;
	// moa: 소셜 회원 역할 막기, 닉네임 키·태그 맞추기 (specs/010-social-login FR-007, research R14)
	private final UserSocialAccountReader userSocialAccountReader;
	private final UserProfileReader userProfileReader;
	private final UserProfileWriter userProfileWriter;
	private final NicknameTags nicknameTags;
	// moa 018 US5: 지운 계정의 완전 삭제 예정일과 복구 기한 (specs/018-member-withdrawal FR-026)
	private final WithdrawalProperties withdrawalProperties;

	/** moa 021: suspended면 지금 정지 중인 계정만 (specs/021-member-suspension research R8) */
	public Page<UserAdminDto> search(String keyword, Role role, Boolean locked, boolean suspended, LocalDateTime now,
		Pageable pageable) {
		return userAdminReader.findPage(auditProperties.systemActorId(), keyword, role, locked, suspended, now,
			pageable).map(UserAdminDto::from);
	}

	/**
	 * moa 018 US6 (2026-12-27): 파기 예정 계정(탈퇴 예정, 관리자가 지움, 파기 전), 요청 시각 최신 순 (FR-031).
	 * 옛 US5 "삭제된 계정" (specs/018-member-withdrawal)
	 */
	public Page<UserAdminDto> searchDeleted(String keyword, Role role, @Nullable PurgePendingFilter pending,
		Pageable pageable) {
		return userAdminReader.findPurgePendingPage(auditProperties.systemActorId(), keyword, role, pending, pageable)
			.map(UserAdminDto::from);
	}

	/** moa 018 US5: 지운 계정의 완전 삭제 예정일. 지우지 않았으면 null. US6: 탈퇴 예정은 탈퇴한 때부터, 지운 관리자 계정은 null */
	public LocalDateTime purgeAtOf(UserAdminDto user) {
		PurgePendingStatus status = user.pendingStatus();
		return status == null || status == PurgePendingStatus.DELETED_NOT_PURGED ? null
			: withdrawalProperties.purgeAt(user.requestedAt());
	}

	/** moa 018 US5: 관리자가 복구할 수 있는지. 회원이고 지운 지 유예 기간이 안 됨 */
	public boolean isRestorable(UserAdminDto user, LocalDateTime now) {
		// moa 018 US6: 탈퇴 예정은 탈퇴한 지 유예 기간 안이고 관리자가 지우지 않았을 때 (FR-032)
		if (user.withdrawnAt() != null) {
			return user.deletedAt() == null && withdrawalProperties.recoverable(user.withdrawnAt(), now);
		}
		return user.deletedAt() != null && user.role() == Role.USER
			&& withdrawalProperties.recoverable(user.deletedAt(), now);
	}

	/**
	 * @throws ServiceException 없으면 R001
	 */
	public UserAdminDto get(Long id) {
		return UserAdminDto.from(require(id));
	}

	/**
	 * 임시 비밀번호로 만든다. 다음 로그인 때 바꿔야 한다.
	 *
	 * @throws ServiceException 아이디가 겹치면 R002
	 */
	public CreatedUserDto create(AuthPrincipal actor, String loginId, String name, Role role) {
		if (userAdminReader.existsLoginId(loginId)) {
			throw new ServiceException(ErrorCode.DUPLICATE_RESOURCE, "이미 쓰는 아이디입니다: " + loginId);
		}
		String temporary = temporaryPassword();
		User user = new User(loginId, null, name, role);
		user.resetPassword(passwordEncoder.encode(temporary));
		return new CreatedUserDto(UserAdminDto.from(userAdminWriter.save(user)), temporary);
	}

	/**
	 * moa: 프로필(tb_user_profile)이 있는 회원은 닉네임 규칙(NicknamePolicy)을 지키고 닉네임 키·태그를 함께 맞춘다
	 * (specs/010-social-login research R14, specs/009-mypage FR-003). 태그는 새 키에서 비어 있으면 그대로, 아니면 새로.
	 * 프로필이 없는 회원(관리자 등)은 키트 규칙만 따른다.
	 *
	 * @throws ServiceException 없으면 R001, 프로필이 있는데 닉네임 규칙에 안 맞으면 V001(칸 name),
	 *     새 닉네임의 태그가 다 차면 B201, 같은 닉네임으로 동시에 바뀌어 태그가 겹치면 R002
	 */
	public UserAdminDto rename(AuthPrincipal actor, Long id, String name) {
		User user = requireManageable(actor, id);
		Optional<UserProfile> profile = userProfileReader.find(id);
		if (profile.isEmpty()) {
			user.rename(name);
			return UserAdminDto.from(user);
		}
		String nickname = NicknamePolicy.validate(name, "name");
		String key = NicknamePolicy.key(nickname);
		UserProfile found = profile.get();
		found.changeNickname(key, nicknameTags.keepOrAssign(key, found.getNicknameKey(), found.getNicknameTag()));
		user.rename(nickname);
		try {
			userProfileWriter.save(found);
		} catch (DataIntegrityViolationException ex) {
			if (NicknameTags.isTagConflict(ex)) {
				throw new ServiceException(ErrorCode.DUPLICATE_RESOURCE,
					"같은 닉네임으로 바꾸는 요청이 동시에 있었습니다. 다시 시도해 주세요.");
			}
			throw ex;
		}
		return UserAdminDto.from(user);
	}

	/**
	 * 다음 토큰 재발급부터 반영된다 (액세스 토큰이 끝날 때까지는 이전 역할).
	 *
	 * @throws ServiceException 없으면 R001, 자기 자신이면 B001, moa: 소셜 회원에게 ADMIN이면 A011
	 */
	public UserAdminDto changeRole(AuthPrincipal actor, Long id, Role role) {
		User user = requireOther(actor, id);
		// moa: 소셜 회원에게 ADMIN을 주지 않는다 (specs/010-social-login FR-007, US1-AC6)
		if (role == Role.ADMIN && userSocialAccountReader.existsByUserId(id)) {
			throw new ServiceException(ErrorCode.SOCIAL_MEMBER_ROLE_NOT_ALLOWED);
		}
		user.changeRole(role);
		return UserAdminDto.from(user);
	}

	/**
	 * 이미 잠겼으면 그대로 둔다. 로그아웃(토큰 폐기)은 부르는 쪽이 한다.
	 *
	 * @throws ServiceException 없으면 R001, 자기 자신이면 B001
	 */
	public void lock(AuthPrincipal actor, Long id) {
		User user = requireManageable(actor, id);
		requireNotSelf(actor, id);
		user.lock(LocalDateTime.now());
	}

	/**
	 * @throws ServiceException 없으면 R001
	 */
	public void unlock(AuthPrincipal actor, Long id) {
		requireManageable(actor, id).unlock();
	}

	/**
	 * 임시 비밀번호로 바꾼다. 다음 로그인 때 바꿔야 한다. 로그아웃(토큰 폐기)은 부르는 쪽이 한다.
	 *
	 * @return 임시 비밀번호 (이 응답에서만 보인다)
	 * @throws ServiceException 없으면 R001, 비밀번호가 없는 계정(소셜)이면 B001
	 */
	public String resetPassword(AuthPrincipal actor, Long id) {
		User user = requireManageable(actor, id);
		if (!user.hasPassword()) {
			throw new ServiceException(ErrorCode.INVALID_STATE, "비밀번호로 로그인하지 않는 계정입니다.");
		}
		String temporary = temporaryPassword();
		user.resetPassword(passwordEncoder.encode(temporary));
		return temporary;
	}

	/**
	 * 소프트 삭제. 같은 아이디로 다시 만들 수 있다. 로그아웃(토큰 폐기)은 부르는 쪽이 한다.
	 * moa 018 US5: 사유를 함께 남긴다 (specs/018-member-withdrawal FR-023)
	 *
	 * @return 지운 시각 (알림 메일의 처리 시각·완전 삭제 예정일)
	 * @throws ServiceException 없으면 R001, 자기 자신이면 B001
	 */
	/**
	 * moa 021: 지우기 전에 대상 회원 행을 ID 순으로 잠근다. 정지·정지 바꾸기도 같은 행을 잠가, 동시에 영구 정지와 지우기를 하면 차례로 돈다
	 * (specs/021-member-suspension D4). 한꺼번에 지우기도 늘 같은 순서로 잠가 교착이 나지 않는다. 트랜잭션의 첫 조회로 부른다
	 *
	 * @throws ServiceException 하나라도 없으면(지웠거나 파기됨 포함) R001
	 */
	public void lockForDelete(Collection<Long> ids) {
		for (Long id : ids.stream().distinct().sorted().toList()) {
			if (userReader.findForUpdateIncludingWithdrawn(id).isEmpty()) {
				throw new ServiceException(ErrorCode.NOT_FOUND);
			}
		}
	}

	/**
	 * moa 023: 대상 계정 행을 ID 순으로 잠근다. 잠금·잠금 해제가 작업 전 잠금 상태를 읽기 전에 부른다. 동시에 둘이 같은 계정을 잠가도
	 * 둘 다 "안 잠김"으로 읽어 작업 이력이 두 번 남지 않게 한다 (specs/023-admin-action-history research R4). 하는 일은
	 * {@link #lockForDelete}와 같고 이름만 쓰임에 맞춘다
	 *
	 * @throws ServiceException 하나라도 없으면(지웠거나 파기됨 포함) R001
	 */
	public void lockRows(List<Long> ids) {
		lockForDelete(ids);
	}

	public LocalDateTime delete(AuthPrincipal actor, Long id, String reason) {
		// moa 018 US5: 같은 계정을 둘이 함께 지우면 한 번만 지운다. 행을 잠가 다시 보고, 먼저 지운 쪽이 있으면 R001 (메일도 한 번)
		if (userReader.findForUpdateIncludingWithdrawn(id).isEmpty()) {
			throw new ServiceException(ErrorCode.NOT_FOUND);
		}
		User user = requireManageable(actor, id);
		requireNotSelf(actor, id);
		user.delete(actor.userId(), reason);
		return user.getDeletedAt();
	}

	/**
	 * moa 018 US5: 관리자가 지운 회원을 복구한다 (specs/018-member-withdrawal FR-026, research R17). 지운 행을 잠가 다시 본다.
	 *
	 * @throws ServiceException 지운 계정이 아니면(지우지 않음, 파기됨, 없음) R001, 관리자 계정이거나 지운 지 유예 기간이 지났으면 B401,
	 *     같은 아이디의 계정이 있으면 B508
	 */
	public UserAdminDto restore(AuthPrincipal actor, Long id, LocalDateTime now) {
		if (id.equals(auditProperties.systemActorId())) {
			throw new ServiceException(ErrorCode.NOT_FOUND);
		}
		User deleted = userAdminReader.findDeletedForUpdate(id)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		if (deleted.getRole() != Role.USER || !withdrawalProperties.recoverable(deleted.getDeletedAt(), now)) {
			throw new ServiceException(ErrorCode.ADMIN_RESTORE_NOT_AVAILABLE);
		}
		if (userAdminReader.existsLoginId(deleted.getLoginId())) {
			throw new ServiceException(ErrorCode.LOGIN_ID_TAKEN);
		}
		try {
			userAdminWriter.restoreDeleted(id, now, actor.userId());
		} catch (DataIntegrityViolationException ex) {
			// 위 확인과 이 사이에 같은 아이디의 계정이 생겼다 (uk_user_login_id_active_key)
			throw new ServiceException(ErrorCode.LOGIN_ID_TAKEN);
		}
		return UserAdminDto.from(require(id));
	}

	private User require(Long id) {
		if (id.equals(auditProperties.systemActorId())) {
			throw new ServiceException(ErrorCode.NOT_FOUND);
		}
		return userReader.find(id).orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
	}

	/**
	 * moa: 이 계정을 다룰 수 없는 이유가 있으면 막는다 (specs/002-admin-users FR-007, research R9).
	 *
	 * @throws ServiceException 이유가 있으면 A005
	 */
	public void requireNotProtected(GrantBlock protection) {
		if (protection == GrantBlock.SUPER_ADMIN_ONLY) {
			throw new ServiceException(ErrorCode.FORBIDDEN, "최고 관리자 계정은 최고 관리자만 다룰 수 있어요.");
		}
		if (protection == GrantBlock.WIDER_PERMISSIONS) {
			throw new ServiceException(ErrorCode.FORBIDDEN, "나보다 권한이 많은 계정은 다룰 수 없어요.");
		}
	}

	/**
	 * moa: 최고 관리자 계정은 이름 바꾸기 말고는 누구도 바꾸지 못한다 (specs/002-admin-users FR-007, 2026-11-21 한 명 고정).
	 * 되돌리기는 개발자 DB 절차다 (FR-009)
	 *
	 * @throws ServiceException 최고 관리자 계정이면 B001
	 */
	public void requireNotSuperAdmin(boolean superAdmin) {
		if (superAdmin) {
			throw new ServiceException(ErrorCode.INVALID_STATE, "최고 관리자 계정은 바꿀 수 없어요. 개발자에게 요청해요.");
		}
	}

	/** 다룰 수 있는지는 {@link #requireNotProtected}가 먼저 본다 (moa) */
	private User requireManageable(AuthPrincipal actor, Long id) {
		return require(id);
	}

	private User requireOther(AuthPrincipal actor, Long id) {
		User user = require(id);
		requireNotSelf(actor, id);
		return user;
	}

	/**
	 * moa: 한꺼번에 지우기 전에 고른 계정을 미리 볼 때도 쓴다 (specs/002-admin-users FR-006, research R18)
	 *
	 * @throws ServiceException 자기 자신이면 B001
	 */
	public void requireNotSelf(AuthPrincipal actor, Long id) {
		if (id.equals(actor.userId())) {
			throw new ServiceException(ErrorCode.INVALID_STATE, "자기 자신에게는 할 수 없습니다.");
		}
	}

	private static String temporaryPassword() {
		StringBuilder builder = new StringBuilder(TEMPORARY_LENGTH);
		for (int i = 0; i < TEMPORARY_LENGTH; i++) {
			builder.append(TEMPORARY_CHARS.charAt(RANDOM.nextInt(TEMPORARY_CHARS.length())));
		}
		return builder.toString();
	}
}
