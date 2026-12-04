package com.moa.api.controller.v1.auth.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 재설정 코드를 맞혔을 때 (specs/019-basic-signup US3-AC3). 이 회원의 아이디를 보인다.
 */
@Schema(description = "재설정 코드 확인 결과")
public record PasswordResetVerifiedResponse(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "아이디", example = "moa_user") String loginId) {
}
