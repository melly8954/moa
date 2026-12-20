package com.moa.api.service.user;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.moa.api.dto.user.SuspensionType;
import com.moa.api.dto.user.UserDto;
import com.moa.api.entity.user.User;
import com.moa.api.entity.user.UserSuspension;
import com.moa.api.repository.reader.user.UserReader;
import com.moa.api.repository.reader.user.UserSuspensionReader;
import com.moa.api.repository.writer.user.UserWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.mail.AuthMailProperties;
import com.moa.common.response.ApiTimes;
import com.moa.common.security.LoginAttemptedEvent;
import com.moa.common.security.Role;
import com.moa.common.security.recovery.WithdrawnAccountException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

	/** 없는 아이디도 비밀번호 비교 시간을 같게 해, 응답 시간으로 아이디가 있는지 알 수 없게 한다 */
	private static final String DUMMY_HASH = "{bcrypt}$2a$10$Q6j5vCfAfvKEAvADya60o.e0YeVnlmy.w1oEXksje43SQt56/PWli";

	private final UserReader userReader;
	private final UserWriter userWriter;
	private final PasswordEncoder passwordEncoder;
	private final ApplicationEventPublisher eventPublisher;
	private final WithdrawalProperties withdrawalProperties;
	// moa 018 US5: 관리자가 지운 계정 안내의 운영 이메일 (FR-025)
	private final AuthMailProperties authMailProperties;
	// moa 021: 접속 차단 정지 안내 (specs/021-member-suspension FR-011, research R5)
	private final UserSuspensionReader userSuspensionReader;

	/**
	 * @throws ServiceException 없으면 R001
	 */
	public UserDto find(Long id) {
		return userReader.find(id)
			.map(UserDto::from)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
	}

	/**
	 * 다른 회원에게 보일 이름들 (moa 008 파티 멤버·채팅). 탈퇴했거나 지워진 회원은 "탈퇴한 회원"이다 (MemberDisplay)
	 *
	 * @return 받은 ID마다 이름. 순서는 보장하지 않는다
	 */
	public Map<Long, String> displayNames(Collection<Long> ids) {
		Map<Long, String> found = userReader.findAll(ids).stream()
			.collect(Collectors.toMap(User::getId, User::getName));
		Map<Long, String> names = new HashMap<>();
		for (Long id : ids) {
			names.put(id, found.getOrDefault(id, MemberDisplay.WITHDRAWN_NAME));
		}
		return names;
	}

	/**
	 * 아이디·비밀번호를 확인한다. 아이디가 없는지 비밀번호가 틀렸는지 구분해 알리지 않는다.
	 * 성공·실패 모두 LoginAttemptedEvent를 낸다 (접속 이력 등이 받는다).
	 *
	 * 잠긴 계정은 비밀번호가 맞을 때만 A007로 알린다 (틀린 비밀번호로 잠김 여부를 알 수 없게).
	 * moa 018: 탈퇴도 같다. 비밀번호가 맞고 잠기지 않았을 때만 A401·A402로 알린다. 틀리면 탈퇴했어도 A006이다
	 * (specs/018-member-withdrawal research R5, US2-AC3·AC8)
	 *
	 * @throws ServiceException 아이디가 없거나, 비밀번호가 틀리거나, 비밀번호로 로그인할 수 없는 계정이면 A006. 잠긴 계정이면 A007.
	 *         탈퇴해 유예 중이면 A401({@link WithdrawnAccountException}, 복구 쿠키가 붙는다), 유예가 지났으면 A402.
	 *         moa 018 US5: 관리자가 지운 지 유예 기간 안의 계정(스스로 탈퇴하지 않음)이면 A404(details.supportEmail).
	 *         moa 021: 접속 차단 정지 중이면 A405(details.until·supportEmail). 탈퇴 다음에 본다 (specs/021-member-suspension R5)
	 */
	public UserDto authenticate(String loginId, String rawPassword) {
		User user = userReader.findByLoginId(loginId).orElse(null);
		// moa 018 US5: 지우지 않은 계정이 없을 때만 관리자가 지운 계정을 본다. 비밀번호 비교는 어느 길이든 한 번이다
		// (specs/018-member-withdrawal FR-027, research R18. 비밀번호가 틀리면 지금처럼 A006이라 지운 것을 알 수 없다)
		User deleted = user != null ? null
			: userReader.findAdminDeletedByLoginId(loginId, withdrawalProperties.purgeCutoff(LocalDateTime.now()))
				.orElse(null);
		User checked = user != null ? user : deleted;
		String hash = checked != null && checked.hasPassword() ? checked.getPassword() : DUMMY_HASH;
		boolean matches = passwordEncoder.matches(rawPassword, hash);
		if (checked == null || !checked.hasPassword() || !matches) {
			eventPublisher.publishEvent(LoginAttemptedEvent.failed(loginId, ErrorCode.INVALID_CREDENTIALS.getCode()));
			throw new ServiceException(ErrorCode.INVALID_CREDENTIALS);
		}
		if (deleted != null) {
			eventPublisher
				.publishEvent(LoginAttemptedEvent.failed(loginId, ErrorCode.ACCOUNT_DELETED_BY_ADMIN.getCode()));
			throw deletedByAdmin();
		}
		if (user.isLocked()) {
			eventPublisher.publishEvent(LoginAttemptedEvent.failed(loginId, ErrorCode.ACCOUNT_LOCKED.getCode()));
			throw new ServiceException(ErrorCode.ACCOUNT_LOCKED);
		}
		if (user.isWithdrawn()) {
			throw withdrawn(loginId, user);
		}
		Optional<UserSuspension> blocked = userSuspensionReader.find(user.getId())
			.filter(suspension -> suspension.getType() == SuspensionType.ACCESS_BLOCKED
				&& suspension.isActive(LocalDateTime.now()));
		if (blocked.isPresent()) {
			eventPublisher.publishEvent(LoginAttemptedEvent.failed(loginId, ErrorCode.ACCOUNT_SUSPENDED.getCode()));
			throw suspended(blocked.get().getEndsAt());
		}
		eventPublisher.publishEvent(LoginAttemptedEvent.succeeded(loginId, user.getId()));
		return UserDto.from(user);
	}

	/** moa 018 US5: 관리자가 지운 계정 안내. 운영 이메일이 있으면 details.supportEmail로 싣는다 (FR-025·FR-027) */
	private ServiceException deletedByAdmin() {
		return Optional.ofNullable(authMailProperties.supportContact())
			.map(email -> ServiceException.withDetails(ErrorCode.ACCOUNT_DELETED_BY_ADMIN,
				Map.<String, Object>of("supportEmail", email)))
			.orElseGet(() -> new ServiceException(ErrorCode.ACCOUNT_DELETED_BY_ADMIN));
	}

	/**
	 * moa 021: 접속 차단 정지 안내. 끝 시각(영구면 없음)과 운영 이메일(있으면)을 싣는다 (specs/021-member-suspension FR-011, D9).
	 * 사유는 싣지 않는다
	 */
	private ServiceException suspended(@Nullable LocalDateTime until) {
		Map<String, Object> details = new HashMap<>();
		if (until != null) {
			details.put("until", String.valueOf(ApiTimes.of(until)));
		}
		String supportEmail = authMailProperties.supportContact();
		if (supportEmail != null) {
			details.put("supportEmail", supportEmail);
		}
		return ServiceException.withDetails(ErrorCode.ACCOUNT_SUSPENDED, details);
	}

	/** moa 018: 본인 확인에 성공한 탈퇴 회원. 실패로 남긴다 (spec 가정) */
	private ServiceException withdrawn(String loginId, User user) {
		LocalDateTime withdrawnAt = user.getWithdrawnAt();
		if (withdrawalProperties.recoverable(withdrawnAt, LocalDateTime.now())) {
			eventPublisher.publishEvent(LoginAttemptedEvent.failed(loginId, ErrorCode.ACCOUNT_WITHDRAWN.getCode()));
			return new WithdrawnAccountException(user.getId(), withdrawnAt);
		}
		eventPublisher.publishEvent(LoginAttemptedEvent.failed(loginId, ErrorCode.ACCOUNT_PURGE_PENDING.getCode()));
		return new ServiceException(ErrorCode.ACCOUNT_PURGE_PENDING);
	}

	/**
	 * 첫 관리자 계정(ADMIN)을 만든다. 만든 계정은 비밀번호 변경 요구 상태다.
	 * moa: 건너뛸지(최고 관리자가 이미 있는지)와 최고 관리자 역할에 넣는 것은 UserApplication이 한다
	 * (specs/002-admin-users FR-001, specs/003-admin-roles research R20)
	 *
	 * @return 만든 계정 ID
	 * @throws ServiceException 비밀번호가 8자보다 짧으면 V001, 같은 아이디의 계정이 있으면 R002
	 */
	public Long bootstrapAdmin(String loginId, String temporaryPassword, String name) {
		if (temporaryPassword.length() < 8) {
			throw new ServiceException(ErrorCode.INVALID_INPUT, "첫 관리자 비밀번호는 8자 이상이어야 합니다.");
		}
		if (userReader.findByLoginId(loginId).isPresent()) {
			throw new ServiceException(ErrorCode.DUPLICATE_RESOURCE, "같은 아이디의 계정이 이미 있습니다: " + loginId);
		}
		User admin = new User(loginId, null, name == null || name.isBlank() ? "관리자" : name, Role.ADMIN);
		admin.resetPassword(passwordEncoder.encode(temporaryPassword));
		return userWriter.save(admin).getId();
	}

	/**
	 * 내 비밀번호를 바꾼다. 바꾸면 비밀번호 변경 요구가 풀린다. 다른 기기의 로그인은 그대로 둔다.
	 *
	 * @throws ServiceException 없으면 R001, 비밀번호가 없는 계정(소셜)이면 B001, 현재 비밀번호가 틀리거나 새 비밀번호가 같으면 V001
	 */
	public void changePassword(Long userId, String currentPassword, String newPassword) {
		User user = userReader.find(userId).orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		if (!user.hasPassword()) {
			throw new ServiceException(ErrorCode.INVALID_STATE, "비밀번호로 로그인하지 않는 계정입니다.");
		}
		if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
			throw new ServiceException(ErrorCode.INVALID_INPUT, "현재 비밀번호가 맞지 않습니다.");
		}
		if (currentPassword.equals(newPassword)) {
			throw new ServiceException(ErrorCode.INVALID_INPUT, "새 비밀번호가 지금 비밀번호와 같습니다.");
		}
		user.changePassword(passwordEncoder.encode(newPassword));
	}
}
