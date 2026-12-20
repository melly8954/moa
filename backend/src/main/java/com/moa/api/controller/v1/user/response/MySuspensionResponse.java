package com.moa.api.controller.v1.user.response;

import java.time.OffsetDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.user.MySuspensionDto;
import com.moa.api.dto.user.SuspensionType;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "내 정지 (읽기 전용 정지 띠, 접속 차단은 로그인되지 않아 여기 오지 않는다)")
public record MySuspensionResponse(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "정지 종류") SuspensionType type,
	@Schema(description = "정지 끝 시각. 영구면 null") @Nullable OffsetDateTime endsAt,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "정지 사유 (본인에게만 보인다)") String reason,
	@Schema(description = "운영 이메일. 설정이 없으면 null") @Nullable String supportEmail) {

	public static MySuspensionResponse from(MySuspensionDto dto) {
		return new MySuspensionResponse(dto.type(), ApiTimes.of(dto.endsAt()), dto.reason(), dto.supportEmail());
	}

	@Override
	public String toString() {
		return "MySuspensionResponse[type=" + type + ", reason=***]";
	}
}
