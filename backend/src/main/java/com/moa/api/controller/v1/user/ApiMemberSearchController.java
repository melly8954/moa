package com.moa.api.controller.v1.user;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.user.MemberSearchApplication;
import com.moa.api.controller.v1.user.response.MemberSearchResponse;
import com.moa.common.response.PageResponse;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.CurrentUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/**
 * 회원 찾기 (specs/008-party FR-033). 고르기 목록이라 검색과 서버 페이징을 둔다.
 */
@Tag(name = "회원 찾기 API")
@RestController
@RequestMapping("/api/v1/members")
@RequiredArgsConstructor
public class ApiMemberSearchController {

	private final MemberSearchApplication memberSearchApplication;

	@Operation(summary = "닉네임으로 회원 찾기",
		description = "닉네임이 그 글자로 시작하는 회원. 나, 관리자 계정, 탈퇴한 회원은 빠진다. 비었거나 20자를 넘으면 V001")
	@GetMapping("/search")
	public ResponseEntity<PageResponse<MemberSearchResponse>> search(@CurrentUser AuthPrincipal user,
		@RequestParam String nickname,
		@RequestParam(defaultValue = "0") @Min(0) int page,
		@RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
		return ResponseEntity.ok(PageResponse.from(
			memberSearchApplication.search(user.userId(), nickname, PageRequest.of(page, size)),
			MemberSearchResponse::from));
	}
}
