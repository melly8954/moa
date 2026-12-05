package com.moa.api.controller.v1.auth.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * moa 010 FR-016: 로그인 연동 요청 (specs/010-social-login contracts "POST /api/v1/auth/oauth/link").
 * 대상 회원은 oauth_link 쿠키가 정한다. 화면이 보낸 아이디·회원 번호는 받지 않는다.
 */
@Schema(description = "로그인 연동 요청")
public record SocialLinkRequest(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED,
		description = "연동할 계정의 비밀번호") @NotBlank @Size(max = 100) String password) {
}
