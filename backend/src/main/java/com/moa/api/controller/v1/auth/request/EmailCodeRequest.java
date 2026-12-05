package com.moa.api.controller.v1.auth.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 인증 코드 받기 요청 (specs/019-basic-signup contracts/auth-api.md). 가입·비밀번호 재설정이 함께 쓴다.
 */
@Schema(description = "인증 코드 받기 요청")
public record EmailCodeRequest(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "이메일",
		example = "a@b.com") @NotBlank @Email @Size(max = 254) String email) {

	/**
	 * 앞뒤 공백을 지운 뒤 형식을 본다. 공백만 다른 이메일도 같은 이메일로 받는다 (US5-AC1, FR-005).
	 * 지우지 않으면 공백 붙은 이메일만 V001이 되어, 정규화(EmailNormalizer)보다 먼저 막힌다
	 */
	public EmailCodeRequest {
		email = email == null ? null : email.strip();
	}
}
