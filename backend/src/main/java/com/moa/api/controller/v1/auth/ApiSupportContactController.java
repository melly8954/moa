package com.moa.api.controller.v1.auth;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.auth.SupportContactApplication;
import com.moa.api.controller.v1.auth.response.SupportContactResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.PermitAll;
import lombok.RequiredArgsConstructor;

/**
 * moa 018 US5: 운영 이메일 (specs/018-member-withdrawal contracts "GET /api/v1/auth/support-contact", FR-025).
 * 로그인 없이 부른다. 공개해도 되는 운영 주소다
 */
@Tag(name = "운영 연락처 API", description = "복구·문의를 받는 운영 이메일")
@PermitAll
@SecurityRequirements
@RestController
@RequestMapping("/api/v1/auth/support-contact")
@RequiredArgsConstructor
public class ApiSupportContactController {

	private final SupportContactApplication supportContactApplication;

	@Operation(summary = "운영 이메일", description = "관리자가 삭제한 계정 안내에 보인다. 설정이 없으면 email이 null",
		responses = @ApiResponse(responseCode = "200", description = "운영 이메일", useReturnTypeSchema = true))
	@GetMapping
	public ResponseEntity<SupportContactResponse> get() {
		return ResponseEntity.ok(new SupportContactResponse(supportContactApplication.supportEmail()));
	}
}
