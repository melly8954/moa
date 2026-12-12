package com.moa.api.controller.v1.auth.request;

import org.jspecify.annotations.Nullable;

import com.moa.api.application.v1.auth.command.EmailCredentialsCommand;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * moa 019 FR-025: 소셜 계정에 아이디·비밀번호 더하기 요청 (specs/019-basic-signup contracts/auth-api.md "더하기").
 * 규칙(LoginIdPolicy, PasswordPolicy, NicknamePolicy)은 서비스가 확인한다. 약관은 받지 않는다.
 * moa 2026-12-12: 닉네임은 선택이다. 없거나 공백뿐이면 지금 닉네임 그대로다 (US5-AC11·AC12)
 */
@Schema(description = "소셜 계정에 아이디·비밀번호 더하기 요청")
public record EmailCredentialsRequest(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED,
		description = "로그인 아이디. 영문 소문자로 시작하는 4~20자 영문 소문자·숫자·_ (대문자는 소문자로 바꾼다)",
		example = "moa_user") @NotNull @Size(max = 50) String loginId,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "비밀번호. 8~100자, 영문·숫자 각 1개 이상, 아이디와 다름",
		example = "moa12345") @NotNull @Size(max = 100) String password,
	@Schema(description = "새로 정할 닉네임. 없거나 공백뿐이면 지금 닉네임 그대로. 규칙은 009 닉네임 바꾸기와 같다(B202 변경 간격 포함)",
		nullable = true, example = "모아") @Nullable @Size(max = 50) String nickname) {

	public EmailCredentialsCommand toCommand() {
		return new EmailCredentialsCommand(loginId, password, nickname == null || nickname.isBlank() ? null : nickname);
	}
}
