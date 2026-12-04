package com.moa.api.controller.v1.auth.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "이메일 가입을 쓸 수 있는지")
public record EmailSignupAvailabilityResponse(
	@Schema(description = "메일이 꺼진 환경이면 false (FR-018)", example = "true") boolean emailSignupEnabled) {
}
