package com.moa.api.controller.v1.admin.user.response;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

/** moa 019: 로그인 실패 잠금 상태 (specs/019-basic-signup FR-026, 2026-12-27) */
public record LoginFailureResponse(
	@Schema(description = "로그인 실패 잠금이 풀리는 시각 (시간대 포함). 잠기지 않았으면 없다") @Nullable OffsetDateTime lockedUntil) {

	public static LoginFailureResponse of(@Nullable LocalDateTime lockedUntil) {
		return new LoginFailureResponse(ApiTimes.of(lockedUntil));
	}
}
