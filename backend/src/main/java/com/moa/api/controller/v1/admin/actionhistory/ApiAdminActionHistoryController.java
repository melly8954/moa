package com.moa.api.controller.v1.admin.actionhistory;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.actionhistory.AdminActionHistoryApplication;
import com.moa.api.controller.v1.admin.actionhistory.request.AdminActionHistorySearchRequest;
import com.moa.api.controller.v1.admin.actionhistory.response.AdminActionHistoryListResponse;
import com.moa.api.permission.AdminActionHistoryPermissions;
import com.moa.common.response.PageResponse;
import com.moa.common.security.permission.RequirePermission;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/**
 * 관리자 작업 이력 조회 (moa, specs/023-admin-action-history US3). 보기만 한다. 고치거나 지우는 API는 없다 (FR-008).
 */
@Tag(name = "관리자 작업 이력 API")
@RequirePermission(AdminActionHistoryPermissions.READ)
@RestController
@RequestMapping("/api/v1/admin/action-histories")
@RequiredArgsConstructor
public class ApiAdminActionHistoryController {

	private final AdminActionHistoryApplication adminActionHistoryApplication;

	@Operation(summary = "작업 이력 목록",
		description = "최신순. 조건(from, to, actionType, actorLoginId, targetLoginId, targetUserId)은 모두 선택이고 함께 주면 AND. "
			+ "아이디는 작업 때 값과 정확히 같은 것을 찾는다. from이 to보다 늦으면 V001")
	@GetMapping
	public ResponseEntity<PageResponse<AdminActionHistoryListResponse>> getPage(
		@Valid @ModelAttribute AdminActionHistorySearchRequest search,
		@Parameter(description = "페이지 (0부터)") @RequestParam(defaultValue = "0") @Min(0) int page,
		@Parameter(description = "페이지 크기") @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return ResponseEntity.ok(PageResponse.from(
			adminActionHistoryApplication.getPage(search.toQuery(), PageRequest.of(page, size)),
			AdminActionHistoryListResponse::from));
	}
}
