package com.moa.api.controller.v1.auth.response;

import org.jspecify.annotations.Nullable;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "moa 018: 운영 이메일 (복구·문의를 받는 주소)")
public record SupportContactResponse(
	@Schema(description = "운영 이메일. 설정이 없으면 null", nullable = true,
		example = "help@moa.example") @Nullable String email) {
}
