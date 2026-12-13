package com.moa.api.controller.v1.auth.response;

import com.moa.api.application.v1.auth.SocialEmailApplication;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * moa 022: 소셜 이메일 코드 확인 결과 (specs/022-naver-login contracts "POST /api/v1/auth/oauth/email-code/verify")
 */
@Schema(description = "소셜 이메일 코드 확인 결과")
public record SocialEmailVerifiedResponse(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED,
		description = "다음 화면. SIGN_UP: 닉네임 화면(/sign-up/nickname), LINK: 연동 화면(/sign-in/link)",
		example = "SIGN_UP") SocialEmailApplication.Next next) {
}
