package com.moa.api.controller.v1.auth.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 새 비밀번호 요청 (specs/019-basic-signup contracts/auth-api.md "비밀번호 재설정"). 규칙(FR-004)은 서버가 본다 (V001 칸 newPassword).
 */
@Schema(description = "새 비밀번호 요청")
public record PasswordResetRequest(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "새 비밀번호. 8~100자, 영문과 숫자를 하나 이상씩",
		example = "moa12345") @NotNull @Size(max = 100) String newPassword) {
}
