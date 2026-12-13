package com.moa.api.controller.v1.auth.response;

import org.jspecify.annotations.Nullable;

import com.moa.api.application.v1.auth.SocialEmailApplication;
import com.moa.common.security.oauth.SocialProvider;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * moa 022: 이메일 확인 화면 값 (specs/022-naver-login contracts "GET /api/v1/auth/oauth/email-code")
 */
@Schema(description = "소셜 이메일 확인 대기")
public record SocialEmailPendingResponse(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "제공자가 준 이메일(코드를 보낼 곳)",
		example = "kim@example.com") String email,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "제공자",
		example = "NAVER") SocialProvider provider,
	@Schema(description = "이미 코드를 맞힌 가입 대기가 있으면 SIGN_UP(닉네임 화면으로). 아니면 null",
		example = "SIGN_UP") SocialEmailApplication.@Nullable Next next) {

	/** 이메일이 로그에 찍히지 않게 막는다 */
	@Override
	public String toString() {
		return "SocialEmailPendingResponse[provider=" + provider + ", next=" + next + "]";
	}
}
