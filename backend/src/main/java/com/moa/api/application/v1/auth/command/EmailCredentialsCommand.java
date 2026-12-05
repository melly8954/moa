package com.moa.api.application.v1.auth.command;

/**
 * moa 019 FR-025: 소셜 회원에 더할 아이디·비밀번호 (specs/019-basic-signup contracts/auth-api.md "더하기").
 */
public record EmailCredentialsCommand(String loginId, String password) {
}
