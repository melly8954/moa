package com.moa.api.controller.v1.user;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.user.UserSuspensionApplication;
import com.moa.api.controller.v1.user.response.MySuspensionResponse;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.CurrentUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/** 내 정지 (specs/021-member-suspension contracts/suspension-api.md "회원", research R11) */
@Tag(name = "마이페이지 API")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ApiMySuspensionController {

	private final UserSuspensionApplication userSuspensionApplication;

	@Operation(summary = "내 정지", description = "정지 중이면 종류·끝 시각(영구면 null)·사유·운영 이메일, 아니면 204")
	@GetMapping("/users/me/suspension")
	public ResponseEntity<MySuspensionResponse> mine(@CurrentUser AuthPrincipal user) {
		return userSuspensionApplication.mine(user.userId())
			.map(MySuspensionResponse::from)
			.map(ResponseEntity::ok)
			.orElseGet(() -> ResponseEntity.noContent().build());
	}
}
