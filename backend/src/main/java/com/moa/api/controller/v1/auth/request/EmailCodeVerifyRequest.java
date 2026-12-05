package com.moa.api.controller.v1.auth.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 인증 코드 확인 요청 (specs/019-basic-signup contracts/auth-api.md). 가입·비밀번호 재설정이 함께 쓴다.
 */
@Schema(description = "인증 코드 확인 요청")
public record EmailCodeVerifyRequest(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "이메일",
		example = "a@b.com") @NotBlank @Email @Size(max = 254) String email,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "메일로 받은 6자리 숫자",
		example = "123456") @NotBlank @Pattern(regexp = "\\d{6}") String code) {

	/** 코드 받기(EmailCodeRequest)와 같이 앞뒤 공백을 지운 뒤 형식을 본다 (US5-AC1) */
	public EmailCodeVerifyRequest {
		email = email == null ? null : email.strip();
	}
}
