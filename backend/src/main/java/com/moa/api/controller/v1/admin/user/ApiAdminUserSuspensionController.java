package com.moa.api.controller.v1.admin.user;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.user.UserSuspensionApplication;
import com.moa.api.controller.v1.admin.user.request.UserSuspendRequest;
import com.moa.api.controller.v1.admin.user.response.UserSuspendResponse;
import com.moa.api.controller.v1.admin.user.response.UserSuspensionHistoryResponse;
import com.moa.api.controller.v1.admin.user.response.UserSuspensionResponse;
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
 * moa 021: 회원 정지 (specs/021-member-suspension contracts/suspension-api.md "관리자"). 002 사용자 관리에 더한다.
 * 권한은 사용자 관리와 같은 USER_MANAGE다
 */
@Tag(name = "관리자 사용자 API")
@RequirePermission(UserPermissions.MANAGE)
@RestController
@RequestMapping("/api/v1/admin/users/{id}")
@RequiredArgsConstructor
public class ApiAdminUserSuspensionController {

	private final UserSuspensionApplication userSuspensionApplication;

	@Operation(summary = "지금 정지", description = "moa 021: 정지 중이면 종류·기간·시작·끝(영구면 null)·사유, 아니면 204")
	@GetMapping("/suspension")
	public ResponseEntity<UserSuspensionResponse> current(@PathVariable Long id) {
		return userSuspensionApplication.current(id)
			.map(UserSuspensionResponse::from)
			.map(ResponseEntity::ok)
			.orElseGet(() -> ResponseEntity.noContent().build());
	}

	@Operation(summary = "정지",
		description = "moa 021: 회원(USER)을 읽기 전용·접속 차단으로 1·3·7·30일 또는 영구 정지한다. 이미 정지 중이면 새 정지로 바꾼다. "
			+ "입력이 틀리면 V001(칸 type·period·reason, 사유는 앞뒤 공백을 뺀 2~200자). 없는 회원 R001, "
			+ "회원이 아니거나 시스템·탈퇴 유예·관리자가 지운 계정 B001. 접속 차단이면 모든 기기에서 로그아웃시킨다. "
			+ "저장된 뒤 받는 주소가 있으면 알림 메일")
	@PostMapping("/suspension")
	public ResponseEntity<UserSuspendResponse> suspend(@CurrentUser AuthPrincipal admin, @PathVariable Long id,
		@Valid @RequestBody UserSuspendRequest request) {
		UserSuspensionResponse suspension = UserSuspensionResponse.from(
			userSuspensionApplication.suspend(admin, id, request.type(), request.period(), request.reason()));
		return ResponseEntity.ok(new UserSuspendResponse(suspension, userSuspensionApplication.noticeChannel(id)));
	}

	@Operation(summary = "정지 해제",
		description = "moa 021: 지금 걸린 정지를 푼다. 정지 중이 아니면(없거나 끝 시각 지남) B001, 없는 회원 R001. "
			+ "저장된 뒤 받는 주소가 있으면 알림 메일")
	@DeleteMapping("/suspension")
	public ResponseEntity<Void> release(@CurrentUser AuthPrincipal admin, @PathVariable Long id) {
		userSuspensionApplication.release(admin, id);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "정지 이력", description = "moa 021: 최근 것부터. 끝난 방법 RELEASED·REPLACED·EXPIRED, 지금 걸린 정지는 end가 null")
	@GetMapping("/suspensions")
	public ResponseEntity<PageResponse<UserSuspensionHistoryResponse>> history(@PathVariable Long id,
		@RequestParam(defaultValue = "0") @Min(0) int page,
		@RequestParam(defaultValue = "5") @Min(1) @Max(100) int size) {
		return ResponseEntity.ok(PageResponse.from(userSuspensionApplication.history(id, PageRequest.of(page, size)),
			UserSuspensionHistoryResponse::from));
	}
}
