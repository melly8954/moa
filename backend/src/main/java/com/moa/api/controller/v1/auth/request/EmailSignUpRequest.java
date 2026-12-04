package com.moa.api.controller.v1.auth.request;

import java.util.List;

import com.moa.api.application.v1.auth.command.EmailSignUpCommand;
import com.moa.api.controller.v1.auth.request.OAuthSignUpRequest.Agreement;
import com.moa.api.dto.user.TermsAgreementDto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 아이디·비밀번호 가입 요청 (specs/019-basic-signup contracts/auth-api.md "계정 만들기"). 아이디·비밀번호 규칙(LoginIdPolicy,
 * PasswordPolicy)과 닉네임 규칙, 약관 버전은 서비스가 확인한다. 약관 모양은 010 가입과 같다.
 */
@Schema(description = "아이디·비밀번호 가입 요청")
public record EmailSignUpRequest(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED,
		description = "로그인 아이디. 영문 소문자로 시작하는 4~20자 영문 소문자·숫자·_ (대문자는 소문자로 바꾼다)",
		example = "moa_user") @NotNull @Size(max = 50) String loginId,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "비밀번호. 8~100자, 영문·숫자 각 1개 이상, 아이디와 다름",
		example = "moa12345") @NotNull @Size(max = 100) String password,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "닉네임. 다른 회원과 겹쳐도 된다",
		example = "모아") @NotNull @Size(max = 50) String nickname,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED,
		description = "동의한 약관. SERVICE·PRIVACY 둘 다 현재 버전이어야 한다") @NotNull @Size(
			max = 10) List<@Valid Agreement> agreements) {

	public EmailSignUpCommand toCommand() {
		return new EmailSignUpCommand(loginId, password, nickname,
			agreements.stream().map(agreement -> new TermsAgreementDto(agreement.type(), agreement.version()))
				.toList());
	}
}
