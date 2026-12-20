package com.moa.api.application.v1.auth.command;

import org.jspecify.annotations.Nullable;

/**
 * moa 019 FR-025: 소셜 회원에 더할 아이디·비밀번호 (specs/019-basic-signup contracts/auth-api.md "더하기").
 *
 * @param nickname 새로 정할 닉네임. null이면 지금 닉네임 그대로 (2026-12-12, US5-AC11·AC12)
 */
public record EmailCredentialsCommand(String loginId, String password, @Nullable String nickname) {
}
