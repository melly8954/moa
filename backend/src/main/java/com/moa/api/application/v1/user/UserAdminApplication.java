package com.moa.api.application.v1.user;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;

import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.moa.api.dto.actionhistory.AdminActionRecord;
import com.moa.api.dto.actionhistory.RestoreLock;
import com.moa.api.dto.role.GrantBlock;
import com.moa.api.dto.role.RoleUserDto;
import com.moa.api.dto.user.AccountSnapshot;
import com.moa.api.dto.user.CreatedUserDto;
import com.moa.api.dto.user.MemberRestoredEvent;
import com.moa.api.dto.user.NoticeChannel;
import com.moa.api.dto.user.PurgePendingFilter;
import com.moa.api.dto.user.SuspensionDto;
import com.moa.api.dto.user.UserAdminDto;
import com.moa.api.dto.user.UserAdminRowDto;
import com.moa.api.service.actionhistory.AdminActionHistoryService;
import com.moa.api.service.auth.LoginFailureService;
import com.moa.api.service.forbiddenword.ForbiddenWordFilterService;
import com.moa.api.service.role.AccessRoleService;
import com.moa.api.service.role.RoleUserService;
import com.moa.api.service.user.AccountSnapshotService;
import com.moa.api.service.user.AdminDeletionNoticeService;
import com.moa.api.service.user.MemberWithdrawalService;
import com.moa.api.service.user.NicknamePolicy;
import com.moa.api.service.user.SocialAccountService;
import com.moa.api.service.user.UserAdminService;
import com.moa.api.service.user.UserSuspensionService;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.Role;
import com.moa.common.security.oauth.SocialProvider;
import com.moa.common.security.permission.PermissionGuard;
import com.moa.common.security.permission.PermissionRegistry;
import com.moa.common.security.token.AuthTokenService;

import lombok.RequiredArgsConstructor;

/**
 * 사용자 관리 (선택 헬퍼 user-admin). 잠그기·비밀번호 초기화·지우기는 그 사용자를 모든 기기에서 로그아웃시킨다
 * (리프레시 토큰 폐기. 이미 받은 액세스 토큰은 만료될 때까지 쓸 수 있다).
 *
 * moa (specs/002-admin-users FR-005·FR-007, research R9·R10): 바꾸는 일 전에 다루기 범위를 본다. 최고 관리자가 아니면
 * 최고 관리자 계정은 못 다루고, 관리자 계정은 그 권한이 모두 내 권한 안에 있을 때만 다룬다. 계정 종류를 회원으로 바꾸면
 * 역할을 모두 빼고 로그아웃시킨다. 최고 관리자 계정은 본인 이름 바꾸기만 되고, 계정 종류·잠그기·풀기·비밀번호 초기화·삭제는
 * 누구든 B001이다 (FR-007, 2026-11-21 한 명 고정. 되돌리기는 개발자 DB 절차, FR-009)
 */
@Component
@RequiredArgsConstructor
public class UserAdminApplication {

	private final UserAdminService userAdminService;
	private final AuthTokenService authTokenService;
	private final RoleUserService roleUserService;
	private final AccessRoleService accessRoleService;
	private final PermissionGuard permissionGuard;
	private final PermissionRegistry permissionRegistry;
	private final SocialAccountService socialAccountService;
	// moa 018 US5: 관리자 삭제·복구 알림 메일 (specs/018-member-withdrawal FR-024·FR-026)
	private final AdminDeletionNoticeService adminDeletionNoticeService;
	// moa 021: 목록의 정지 상태·"정지 중" 조건, 영구 정지 계정 지우기 막기 (specs/021-member-suspension R8, FR-013)
	private final UserSuspensionService userSuspensionService;
	// moa 023: 관리자 작업 이력 (specs/023-admin-action-history FR-001). 작업과 같은 트랜잭션에서 남긴다
	private final AdminActionHistoryService adminActionHistoryService;
	private final AccountSnapshotService accountSnapshotService;
	// moa 019 US7: 로그인 실패 잠금 상태·풀기 (specs/019-basic-signup FR-026, 2026-12-27)
	private final LoginFailureService loginFailureService;
	// moa 018 US6: 관리자 탈퇴 취소 (specs/018-member-withdrawal FR-032, 2026-12-27)
	private final MemberWithdrawalService memberWithdrawalService;
	// moa 025: 회원 이름 바꾸기의 금칙어 검사 (specs/025-forbidden-words FR-002, US3-AC5). 프로필이 있고 형식이 맞을 때만 본다
	private final ForbiddenWordFilterService forbiddenWordFilterService;
	private final ApplicationEventPublisher eventPublisher;

	@Transactional(readOnly = true)
	public Page<UserAdminRowDto> search(AuthPrincipal actor, String keyword, Role role, Boolean locked,
		boolean deleted, @Nullable PurgePendingFilter pending, boolean suspended, Pageable pageable) {
		Page<UserAdminDto> users = deleted ? userAdminService.searchDeleted(keyword, role, pending, pageable)
			: userAdminService.search(keyword, role, locked, suspended, LocalDateTime.now(), pageable);
		List<RowFacts> facts = rowFacts(actor, users.getContent());
		Map<Long, RowFacts> byId = new HashMap<>();
		facts.forEach(fact -> byId.put(fact.user().id(), fact));
		return users.map(user -> byId.get(user.id()).row());
	}

	@Transactional(readOnly = true)
	public UserAdminRowDto get(AuthPrincipal actor, Long id) {
		UserAdminRowDto row = rowFacts(actor, List.of(userAdminService.get(id))).getFirst().row();
		// moa 018 US5: 지우기 확인 창이 보낼 곳을 미리 보인다 (주소 원문은 주지 않는다, FR-024)
		return withNoticeChannel(row, adminDeletionNoticeService.channelOf(id));
	}

	@Transactional
	public CreatedUserDto create(AuthPrincipal actor, String loginId, String name, Role role) {
		return userAdminService.create(actor, loginId, name, role);
	}

	@Transactional
	public UserAdminDto rename(AuthPrincipal actor, Long id, String name) {
		requireManageable(actor, id);
		if (accountSnapshotService.snapshotOf(id).nickname() != null && NicknamePolicy.isValid(name)) {
			forbiddenWordFilterService.checkNickname("name", NicknamePolicy.normalize(name));
		}
		return userAdminService.rename(actor, id, name);
	}

	/** moa: ADMIN → USER면 역할을 모두 빼고, 계정 종류가 바뀌면 로그아웃시킨다 (토큰에 계정 종류가 들어 있다) */
	@Transactional
	public UserAdminDto changeRole(AuthPrincipal actor, Long id, Role role) {
		UserAdminDto before = requireManageable(actor, id);
		requireNotSuperAdmin(id);
		UserAdminDto changed = userAdminService.changeRole(actor, id, role);
		if (before.role() != role) {
			if (role != Role.ADMIN) {
				accessRoleService.removeAllRolesOf(id);
			}
			authTokenService.revokeAll(id);
		}
		return changed;
	}

	@Transactional
	public void lock(AuthPrincipal actor, Long id) {
		// moa 023: 행을 잠그고 작업 전 잠금 상태를 읽는다. 이미 잠긴 계정이면 작업 이력을 남기지 않는다 (FR-004)
		userAdminService.lockRows(List.of(id));
		requireManageable(actor, id);
		requireNotSuperAdmin(id);
		boolean wasLocked = userAdminService.get(id).locked();
		userAdminService.lock(actor, id);
		authTokenService.revokeAll(id);
		if (!wasLocked) {
			recordAction(actor, id, AdminActionRecord::lock);
		}
	}

	@Transactional
	public void unlock(AuthPrincipal actor, Long id) {
		// moa 023: 행을 잠그고 작업 전 잠금 상태를 읽는다. 잠기지 않은 계정이면 작업 이력을 남기지 않는다 (FR-004)
		userAdminService.lockRows(List.of(id));
		requireManageable(actor, id);
		requireNotSuperAdmin(id);
		boolean wasLocked = userAdminService.get(id).locked();
		userAdminService.unlock(actor, id);
		if (wasLocked) {
			recordAction(actor, id, AdminActionRecord::unlock);
		}
	}

	/** moa 019 US7: 로그인 실패로 잠겼으면 풀리는 시각, 아니면 null (FR-026). 없는 계정 R001. 읽기만이라 다루기 범위는 보지 않는다 */
	@Transactional(readOnly = true)
	public @Nullable LocalDateTime loginFailureLockedUntil(Long id) {
		return loginFailureService.lockedUntil(userAdminService.get(id).loginId(), LocalDateTime.now());
	}

	/**
	 * moa 019 US7: 로그인 실패 잠금을 푼다 (FR-026, 2026-12-27). 권한·막는 계정은 {@link #unlock}과 같다(자기 자신은 막지 않는다).
	 * 잠기지 않았으면 B509로 아무것도 바꾸지 않고, 풀었으면 같은 트랜잭션에서 작업 이력을 남긴다 (023 FR-001·FR-004)
	 */
	@Transactional
	public void releaseLoginFailure(AuthPrincipal actor, Long id) {
		userAdminService.lockRows(List.of(id));
		requireManageable(actor, id);
		requireNotSuperAdmin(id);
		loginFailureService.release(userAdminService.get(id).loginId(), LocalDateTime.now());
		recordAction(actor, id, AdminActionRecord::loginFailureUnlock);
	}

	@Transactional
	public String resetPassword(AuthPrincipal actor, Long id) {
		requireManageable(actor, id);
		requireNotSuperAdmin(id);
		String temporary = userAdminService.resetPassword(actor, id);
		authTokenService.revokeAll(id);
		return temporary;
	}

	/** moa: 지운 계정의 역할도 뺀다. moa 018: 사유를 남기고, 커밋된 뒤 알림 메일 (FR-023·FR-024) */
	@Transactional
	public void delete(AuthPrincipal actor, Long id, String reason) {
		// moa 021: 회원 행을 먼저 잠그고 그 뒤에 영구 정지를 본다. 동시에 영구 정지가 걸리면 차례로 돈다 (spec D4)
		userAdminService.lockForDelete(List.of(id));
		requireManageable(actor, id);
		requireNotSuperAdmin(id);
		// moa 021: 영구 정지 계정은 먼저 정지를 풀어야 지울 수 있다 (A407, spec D4)
		userSuspensionService.requireNoPermanent(List.of(id));
		// moa 023: 지우면 일반 조회에서 빠지므로 값을 먼저 읽는다
		Map<Long, AccountSnapshot> snapshots = accountSnapshotService.snapshotsOf(List.of(actor.userId(), id));
		LocalDateTime deletedAt = userAdminService.delete(actor, id, reason);
		accessRoleService.removeAllRolesOf(id);
		authTokenService.revokeAll(id);
		adminDeletionNoticeService.requestDeleted(id, reason, deletedAt);
		adminActionHistoryService.record(
			AdminActionRecord.adminDelete(snapshots.get(actor.userId()), snapshots.get(id), reason));
	}

	/**
	 * moa: 한꺼번에 지우기 (FR-006, research R18). 고른 계정을 모두 먼저 보고 나서 지운다. 없는 계정 R001, 다룰 수 없는 계정 A005,
	 * 최고 관리자 계정·자기 자신 B001이 하나라도 있으면 아무것도 지우지 않는다. 지운 계정마다 역할을 빼고 로그아웃시킨다
	 */
	@Transactional
	public void deleteAll(AuthPrincipal actor, List<Long> ids, String reason) {
		// moa 021: 모두 ID 순으로 먼저 잠근다. 잠근 뒤에 보고, 영구 정지를 확인한다 (교착 없음, spec D4)
		List<Long> targets = ids.stream().distinct().sorted().toList();
		userAdminService.lockForDelete(targets);
		List<UserAdminDto> users = targets.stream().map(userAdminService::get).toList();
		for (RowFacts fact : rowFacts(actor, users)) {
			userAdminService.requireNotProtected(fact.row().protection());
			userAdminService.requireNotSuperAdmin(fact.row().superAdmin());
			userAdminService.requireNotSelf(actor, fact.user().id());
		}
		// moa 021: 영구 정지 계정이 하나라도 있으면 아무것도 지우지 않고 그 계정들을 알린다 (A407 details.ids, spec D4)
		userSuspensionService.requireNoPermanent(targets);
		// moa 023: 모든 검사가 끝난 뒤 값을 먼저 읽고, 지운 계정마다 작업 이력 한 줄 (US1-AC5)
		AccountSnapshot actorSnapshot = accountSnapshotService.snapshotOf(actor.userId());
		Map<Long, AccountSnapshot> snapshots = accountSnapshotService.snapshotsOf(targets);
		for (Long id : targets) {
			LocalDateTime deletedAt = userAdminService.delete(actor, id, reason);
			accessRoleService.removeAllRolesOf(id);
			authTokenService.revokeAll(id);
			adminDeletionNoticeService.requestDeleted(id, reason, deletedAt);
			adminActionHistoryService.record(AdminActionRecord.adminDelete(actorSnapshot, snapshots.get(id), reason));
		}
	}

	/**
	 * moa 018 US5: 관리자가 지운 회원을 30일 안에 복구한다 (specs/018-member-withdrawal FR-026, research R17).
	 * 지운 행을 잠가 다시 보고, 사유를 지우고, 커밋된 뒤 복구 메일. 역할과 로그인은 돌아오지 않는다
	 * <p>
	 * moa 2026-12-13 (US5-AC15): unlock이면 같은 트랜잭션·같은 행 잠금 안에서 기존 잠금 해제({@link UserAdminService#unlock})도 한다.
	 * 복구 메일은 결과대로 고른다: 잠금이 없거나 풀었으면 "로그인할 수 있다", 남았으면 "아직 로그인이 제한돼 있다"
	 *
	 * @param unlock 관리자 잠금도 함께 풀지
	 */
	@Transactional
	public UserAdminRowDto restore(AuthPrincipal actor, Long id, boolean unlock) {
		LocalDateTime now = LocalDateTime.now();
		// moa 018 US6: 탈퇴 예정 회원이면 탈퇴 취소 (FR-032, 2026-12-27). 행을 먼저 잠가 회원의 스스로 복구·파기와 겹치지 않게 한다
		if (memberWithdrawalService.lockIfWithdrawn(id)) {
			return cancelWithdrawal(actor, id, unlock, now);
		}
		UserAdminDto restored = userAdminService.restore(actor, id, now);
		// moa 023: 복구 때 잠금 처리 (FR-005·FR-006). 잠금을 함께 풀어도 "잠금 해제" 기록은 따로 남기지 않는다
		boolean wasLocked = restored.locked();
		if (unlock && restored.locked()) {
			userAdminService.unlock(actor, id);
			restored = userAdminService.get(id);
		}
		adminDeletionNoticeService.requestRestored(id, now, restored.locked());
		RestoreLock restoreLock = !wasLocked ? RestoreLock.NONE
			: restored.locked() ? RestoreLock.KEPT : RestoreLock.UNLOCKED;
		recordAction(actor, id,
			(actorSnapshot, target) -> AdminActionRecord.restore(actorSnapshot, target, restoreLock));
		return rowFacts(actor, List.of(restored)).getFirst().row();
	}

	/**
	 * moa 018 US6: 관리자가 탈퇴 예정 회원의 탈퇴를 취소한다 (specs/018-member-withdrawal FR-032, 2026-12-27).
	 * 잠금 처리·메일 고르기는 {@link #restore}의 관리자 삭제 복구와 같고, 메일 종류와 작업 이력 종류(탈퇴 취소)만 다르다
	 */
	private UserAdminRowDto cancelWithdrawal(AuthPrincipal actor, Long id, boolean unlock, LocalDateTime now) {
		memberWithdrawalService.cancelByAdmin(id, now);
		// 회원이 스스로 복구할 때와 같이 남은 토큰을 지우고 "복구됨"을 낸다 (FR-017)
		authTokenService.revokeAll(id);
		eventPublisher.publishEvent(new MemberRestoredEvent(id, now));
		UserAdminDto restored = userAdminService.get(id);
		boolean wasLocked = restored.locked();
		if (unlock && restored.locked()) {
			userAdminService.unlock(actor, id);
			restored = userAdminService.get(id);
		}
		adminDeletionNoticeService.requestWithdrawalCanceled(id, now, restored.locked());
		RestoreLock restoreLock = !wasLocked ? RestoreLock.NONE
			: restored.locked() ? RestoreLock.KEPT : RestoreLock.UNLOCKED;
		recordAction(actor, id,
			(actorSnapshot, target) -> AdminActionRecord.adminWithdrawalCancel(actorSnapshot, target, restoreLock));
		return rowFacts(actor, List.of(restored)).getFirst().row();
	}

	/** moa 023: 작업자·대상 값을 읽어 작업 이력 한 줄을 남긴다 (specs/023-admin-action-history FR-001). 작업과 같은 트랜잭션 */
	private void recordAction(AuthPrincipal actor, Long targetId,
		BiFunction<AccountSnapshot, AccountSnapshot, AdminActionRecord> record) {
		Map<Long, AccountSnapshot> snapshots = accountSnapshotService.snapshotsOf(List.of(actor.userId(), targetId));
		adminActionHistoryService.record(record.apply(snapshots.get(actor.userId()), snapshots.get(targetId)));
	}

	/** moa: 최고 관리자 계정이면 B001 (FR-007, research R13) */
	private void requireNotSuperAdmin(Long id) {
		userAdminService.requireNotSuperAdmin(accessRoleService.isSuperAdmin(id));
	}

	/** moa: 다루기 범위 (R9). 없는 계정 R001, 다룰 수 없으면 A005 */
	private UserAdminDto requireManageable(AuthPrincipal actor, Long id) {
		UserAdminDto user = userAdminService.get(id);
		userAdminService.requireNotProtected(rowFacts(actor, List.of(user)).getFirst().row().protection());
		return user;
	}

	/**
	 * moa: 한 쪽의 계정에 역할·최고 관리자·다루기 범위·소셜 제공자를 붙인다. 쿼리를 계정마다 하지 않고 한 번에 한다
	 * (R10·R17)
	 */
	private List<RowFacts> rowFacts(AuthPrincipal actor, List<UserAdminDto> users) {
		List<Long> ids = users.stream().map(UserAdminDto::id).toList();
		Map<Long, List<RoleUserDto.RoleRef>> roles = roleUserService.accessRolesOf(ids);
		Set<Long> superAdmins = accessRoleService.findSuperAdminIds(ids);
		Map<Long, List<SocialProvider>> providers = socialAccountService.providersOf(ids);
		Map<Long, SuspensionDto> suspensions = userSuspensionService.findActiveAll(ids, LocalDateTime.now());
		boolean actorHasAll = permissionGuard.hasAll(actor);
		Set<String> mine = permissionGuard.permissions(actor);
		Map<Long, Set<String>> permissions = actorHasAll ? Map.of() : accessRoleService.permissionsOf(ids);
		return users.stream().map(user -> {
			GrantBlock protection = null;
			if (!actorHasAll && user.role() == Role.ADMIN) {
				if (superAdmins.contains(user.id())) {
					protection = GrantBlock.SUPER_ADMIN_ONLY;
				} else if (!permissions.getOrDefault(user.id(), Set.of()).stream()
					.filter(permissionRegistry::contains)
					.allMatch(mine::contains)) {
					protection = GrantBlock.WIDER_PERMISSIONS;
				}
			}
			return new RowFacts(user, new UserAdminRowDto(user, roles.getOrDefault(user.id(), List.of()),
				superAdmins.contains(user.id()), protection, providers.getOrDefault(user.id(), List.of()),
				userAdminService.purgeAtOf(user), userAdminService.isRestorable(user, LocalDateTime.now()), null,
				suspensions.get(user.id())));
		}).toList();
	}

	private static UserAdminRowDto withNoticeChannel(UserAdminRowDto row, NoticeChannel channel) {
		return new UserAdminRowDto(row.user(), row.accessRoles(), row.superAdmin(), row.protection(),
			row.socialProviders(), row.purgeAt(), row.restorable(), channel, row.suspension());
	}

	private record RowFacts(UserAdminDto user, UserAdminRowDto row) {
	}
}
