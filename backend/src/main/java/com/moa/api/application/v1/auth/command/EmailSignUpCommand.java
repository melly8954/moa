package com.moa.api.application.v1.auth.command;

import java.util.List;

import com.moa.api.dto.user.TermsAgreementDto;

/**
 * 아이디·비밀번호 가입의 계정 정보 (specs/019-basic-signup contracts/auth-api.md "계정 만들기"). 약관 모양은 010 가입과 같다.
 */
public record EmailSignUpCommand(String loginId, String password, String nickname,
	List<TermsAgreementDto> agreements) {
}
