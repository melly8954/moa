package com.moa.api.controller.v1.auth.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 코드 받기 응답. 이메일이 새 것이든 이미 쓰이든 같다 (specs/019-basic-signup FR-005).
 */
@Schema(description = "인증 코드 받기 응답")
public record EmailCodeResponse(
	@Schema(description = "코드가 유효한 초", example = "600") long expiresInSeconds,
	@Schema(description = "다시 받을 수 있을 때까지 초", example = "60") long resendAfterSeconds) {
}
