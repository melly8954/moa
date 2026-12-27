package com.moa.api.controller.v1.admin.user;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.user.UserAdminApplication;
import com.moa.api.controller.v1.admin.user.request.UserCreateRequest;
import com.moa.api.controller.v1.admin.user.request.UserDeleteRequest;
import com.moa.api.controller.v1.admin.user.request.UserIdsRequest;
import com.moa.api.controller.v1.admin.user.request.UserRenameRequest;
import com.moa.api.controller.v1.admin.user.request.UserRestoreRequest;
import com.moa.api.controller.v1.admin.user.request.UserRoleChangeRequest;
import com.moa.api.controller.v1.admin.user.request.UserSearchRequest;
import com.moa.api.controller.v1.admin.user.response.LoginFailureResponse;
import com.moa.api.controller.v1.admin.user.response.TemporaryPasswordResponse;
import com.moa.api.controller.v1.admin.user.response.UserAdminResponse;
import com.moa.api.controller.v1.admin.user.response.UserCreateResponse;
import com.moa.api.permission.UserPermissions;
import com.moa.common.response.PageResponse;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.CurrentUser;
import com.moa.common.security.permission.RequirePermission;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/**
 * 사용자 관리 (선택 헬퍼 user-admin). USER_MANAGE 권한. 화면 경로는 /admin/users.
 * 사용자에게 업무 역할을 주는 것은 rbac 헬퍼의 /api/v1/admin/users/{userId}/roles다.
 */
@Tag(name = "관리자 사용자 API")
@RequirePermission(UserPermissions.MANAGE)
@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class ApiAdminUserController {

	private final UserAdminApplication userAdminApplication;

	@Operation(summary = "사용자 목록",
		description = "최신순 페이징. 지운 사용자와 시스템 계정은 빠진다. moa: 역할, 최고 관리자, 요청한 사람이 다룰 수 없는 이유(protection). "
			+ "moa 018: deleted=true면 파기 예정 계정(스스로 탈퇴했거나 관리자가 지움, 파기 전)만, 요청 시각 최신순. "
			+ "pending으로 상태를 거른다(WITHDRAWAL·DELETION). "
			+ "moa 021: suspended=true면 지금 정지 중인 계정만. 행마다 지금 정지(suspension, 없으면 null)")
	@GetMapping
	public ResponseEntity<PageResponse<UserAdminResponse>> search(@CurrentUser AuthPrincipal actor,
		@Valid @ModelAttribute UserSearchRequest request,
		@RequestParam(defaultValue = "0") @Min(0) int page,
		@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return ResponseEntity.ok(PageResponse.from(userAdminApplication.search(actor, request.keyword(), request.role(),
			request.locked(), Boolean.TRUE.equals(request.deleted()), request.pending(),
			Boolean.TRUE.equals(request.suspended()),
			PageRequest.of(page, size)),
			UserAdminResponse::from));
	}

	@Operation(summary = "사용자 하나", description = "없으면 R001")
	@GetMapping("/{id}")
	public ResponseEntity<UserAdminResponse> get(@CurrentUser AuthPrincipal actor, @PathVariable Long id) {
		return ResponseEntity.ok(UserAdminResponse.from(userAdminApplication.get(actor, id)));
	}

	@Operation(summary = "사용자 만들기",
		description = "임시 비밀번호로 만들고 응답에 한 번만 보인다. 아이디 형식 V001, 중복 R002. moa: 계정 종류 ADMIN(관리자 계정)도 사용자 관리 권한으로 만든다")
	@PostMapping
	public ResponseEntity<UserCreateResponse> create(@CurrentUser AuthPrincipal actor,
		@Valid @RequestBody UserCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(UserCreateResponse.from(
			userAdminApplication.create(actor, request.loginId(), request.name(), request.role())));
	}

	@Operation(summary = "사용자 정보 바꾸기", description = "이름. 없으면 R001, 다룰 수 없는 계정(최고 관리자 계정, 나보다 권한이 많은 관리자 계정) A005")
	@PutMapping("/{id}")
	public ResponseEntity<UserAdminResponse> rename(@CurrentUser AuthPrincipal actor, @PathVariable Long id,
		@Valid @RequestBody UserRenameRequest request) {
		return ResponseEntity.ok(UserAdminResponse.from(userAdminApplication.rename(actor, id, request.name())));
	}

	@Operation(summary = "계정 종류 바꾸기",
		description = "moa: 회원(USER)·관리자 계정(ADMIN). 자기 자신 B001, "
			+ "다룰 수 없는 계정(최고 관리자 계정, 나보다 권한이 많은 관리자 계정) A005, 최고 관리자가 0명이 되면 B001. "
			+ "회원으로 바꾸면 역할을 모두 빼고, 바뀌면 모든 기기에서 로그아웃시킨다")
	@PutMapping("/{id}/role")
	public ResponseEntity<UserAdminResponse> changeRole(@CurrentUser AuthPrincipal actor, @PathVariable Long id,
		@Valid @RequestBody UserRoleChangeRequest request) {
		return ResponseEntity.ok(UserAdminResponse.from(userAdminApplication.changeRole(actor, id, request.role())));
	}

	@Operation(summary = "잠그기",
		description = "로그인·토큰 재발급을 막고 모든 기기에서 로그아웃시킨다. 자기 자신 B001, "
			+ "다룰 수 없는 계정(최고 관리자 계정, 나보다 권한이 많은 관리자 계정) A005, 최고 관리자가 0명이 되면 B001")
	@PutMapping("/{id}/lock")
	public ResponseEntity<Void> lock(@CurrentUser AuthPrincipal actor, @PathVariable Long id) {
		userAdminApplication.lock(actor, id);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "잠금 풀기", description = "다룰 수 없는 계정(최고 관리자 계정, 나보다 권한이 많은 관리자 계정) A005")
	@DeleteMapping("/{id}/lock")
	public ResponseEntity<Void> unlock(@CurrentUser AuthPrincipal actor, @PathVariable Long id) {
		userAdminApplication.unlock(actor, id);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "로그인 실패 잠금 상태",
		description = "moa 019 (specs/019-basic-signup FR-026): 로그인 실패로 잠겼으면 풀리는 시각, 아니면(기록 없음·안 잠김·시각 지남) "
			+ "lockedUntil null. 없으면 R001")
	@GetMapping("/{id}/login-failure")
	public ResponseEntity<LoginFailureResponse> loginFailure(@PathVariable Long id) {
		return ResponseEntity.ok(LoginFailureResponse.of(userAdminApplication.loginFailureLockedUntil(id)));
	}

	@Operation(summary = "로그인 실패 잠금 풀기",
		description = "moa 019 (specs/019-basic-signup FR-026): 그 계정 아이디의 로그인 실패 기록을 지우고 작업 이력을 남긴다. "
			+ "잠기지 않음 B509, 다룰 수 없는 계정(최고 관리자 계정, 나보다 권한이 많은 관리자 계정) A005, 최고 관리자 계정 B001")
	@DeleteMapping("/{id}/login-failure")
	public ResponseEntity<Void> releaseLoginFailure(@CurrentUser AuthPrincipal actor, @PathVariable Long id) {
		userAdminApplication.releaseLoginFailure(actor, id);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "비밀번호 초기화",
		description = "임시 비밀번호로 바꾸고 응답에 한 번만 보인다. 모든 기기에서 로그아웃시킨다. 비밀번호 없는 계정(소셜) B001, "
			+ "다룰 수 없는 계정(최고 관리자 계정, 나보다 권한이 많은 관리자 계정) A005")
	@PostMapping("/{id}/password-reset")
	public ResponseEntity<TemporaryPasswordResponse> resetPassword(@CurrentUser AuthPrincipal actor,
		@PathVariable Long id) {
		return ResponseEntity.ok(new TemporaryPasswordResponse(userAdminApplication.resetPassword(actor, id)));
	}

	@Operation(summary = "사용자 지우기",
		description = "소프트 삭제, 모든 기기에서 로그아웃. 같은 아이디로 다시 만들 수 있다. 자기 자신 B001, "
			+ "다룰 수 없는 계정(최고 관리자 계정, 나보다 권한이 많은 관리자 계정) A005, 최고 관리자가 0명이 되면 B001. 지운 계정의 역할도 뺀다. "
			+ "moa 018: 사유 필수(2~200자, V001 칸 reason). 저장된 뒤 받는 주소가 있으면 알림 메일. "
			+ "moa 021: 영구 정지 계정은 A407(먼저 정지를 푼다)")
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@CurrentUser AuthPrincipal actor, @PathVariable Long id,
		@Valid @RequestBody UserDeleteRequest request) {
		userAdminApplication.delete(actor, id, request.reason());
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "한꺼번에 지우기",
		description = "moa (specs/002-admin-users FR-006): 한 트랜잭션. 지우기와 같이 소프트 삭제, 역할 빼기, 모든 기기에서 로그아웃. "
			+ "없는 계정 R001, 다룰 수 없는 계정(나보다 권한이 많은 관리자 계정) A005, 최고 관리자 계정·자기 자신 B001이 "
			+ "하나라도 있으면 아무것도 지우지 않는다. moa 018: 사유 필수(모두 같은 사유), 회원마다 알림 메일. "
			+ "moa 021: 영구 정지 계정이 있으면 아무것도 지우지 않고 A407(details.ids)")
	@PostMapping("/bulk-delete")
	public ResponseEntity<Void> deleteAll(@CurrentUser AuthPrincipal actor,
		@Valid @RequestBody UserIdsRequest request) {
		userAdminApplication.deleteAll(actor, request.ids(), request.reason());
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "지운 사용자 복구",
		description = "moa 018 (specs/018-member-withdrawal FR-026): 관리자가 지운 지 30일이 안 된 회원. 사유를 지우고 복구 메일. "
			+ "지운 계정이 아님(지우지 않음·파기됨) R001, 30일 지남·관리자 계정 B401, 같은 아이디의 계정이 있음 B508. "
			+ "moa 2026-12-13: 본문 unlock이 true면 관리자 잠금도 같은 트랜잭션에서 푼다(없으면 잠금 그대로). "
			+ "복구 메일은 잠금이 남으면 \"아직 로그인이 제한돼 있다\"로 간다")
	@PostMapping("/{id}/restore")
	public ResponseEntity<UserAdminResponse> restore(@CurrentUser AuthPrincipal actor, @PathVariable Long id,
		@RequestBody(required = false) UserRestoreRequest request) {
		boolean unlock = request != null && request.unlockRequested();
		return ResponseEntity.ok(UserAdminResponse.from(userAdminApplication.restore(actor, id, unlock)));
	}
}
