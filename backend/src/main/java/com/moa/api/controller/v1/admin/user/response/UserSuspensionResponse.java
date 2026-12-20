package com.moa.api.controller.v1.admin.user.response;

import java.time.OffsetDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.user.SuspensionDto;
import com.moa.api.dto.user.SuspensionPeriod;
import com.moa.api.dto.user.SuspensionType;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

/** moa 021: 지금 걸린 정지 (specs/021-member-suspension contracts/suspension-api.md) */
@Schema(description = "moa 021: 정지")
public record UserSuspensionResponse(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "정지 종류") SuspensionType type,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "정지 기간") SuspensionPeriod period,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "시작 시각") OffsetDateTime startedAt,
	@Schema(description = "끝 시각. 영구면 null") @Nullable OffsetDateTime endsAt,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "사유") String reason) {

	public static UserSuspensionResponse from(SuspensionDto dto) {
		return new UserSuspensionResponse(dto.type(), dto.period(), ApiTimes.of(dto.startedAt()),
			ApiTimes.of(dto.endsAt()), dto.reason());
	}

	@Override
	public String toString() {
		return "UserSuspensionResponse[type=" + type + ", period=" + period + ", reason=***]";
	}
}
