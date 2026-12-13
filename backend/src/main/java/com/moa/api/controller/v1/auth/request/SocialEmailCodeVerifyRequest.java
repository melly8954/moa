package com.moa.api.controller.v1.auth.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * moa 022: 소셜 이메일 코드 확인 요청 (specs/022-naver-login contracts "POST /api/v1/auth/oauth/email-code/verify").
 * 이메일은 oauth_email 쿠키가 정한다. 화면이 보낸 이메일은 받지 않는다.
 */
@Schema(description = "소셜 이메일 코드 확인 요청")
public record SocialEmailCodeVerifyRequest(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "메일로 받은 6자리 숫자",
		example = "123456") @NotBlank @Pattern(regexp = "\\d{6}") String code) {

	/** 코드가 로그에 찍히지 않게 막는다 */
	@Override
	public String toString() {
		return "SocialEmailCodeVerifyRequest[]";
	}
}
