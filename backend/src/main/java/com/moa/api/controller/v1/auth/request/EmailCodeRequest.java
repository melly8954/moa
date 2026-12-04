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
}
