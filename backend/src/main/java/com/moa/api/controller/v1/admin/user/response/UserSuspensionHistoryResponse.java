package com.moa.api.controller.v1.admin.user.response;

import java.time.OffsetDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.user.SuspensionEndType;
import com.moa.api.dto.user.SuspensionHistoryDto;
import com.moa.api.dto.user.SuspensionPeriod;
import com.moa.api.dto.user.SuspensionType;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

/** moa 021: 정지 이력 한 줄 (specs/021-member-suspension contracts "정지 이력") */
@Schema(description = "moa 021: 정지 이력")
public record UserSuspensionHistoryResponse(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "이력 ID") Long id,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "정지 종류") SuspensionType type,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "정지 기간") SuspensionPeriod period,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "시작 시각") OffsetDateTime startedAt,
	@Schema(description = "끝 시각. 영구면 null") @Nullable OffsetDateTime endsAt,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "사유") String reason,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "정지한 관리자") AdminRef suspendedBy,
	@Schema(description = "끝. 지금 걸린 정지면 null") @Nullable End end) {

	public static UserSuspensionHistoryResponse from(SuspensionHistoryDto dto) {
		End end = dto.endType() == null ? null
			: new End(dto.endType(), ApiTimes.of(dto.endedAt()),
				dto.endedById() == null ? null : new AdminRef(dto.endedById(), dto.endedByName()));
		return new UserSuspensionHistoryResponse(dto.id(), dto.type(), dto.period(), ApiTimes.of(dto.startedAt()),
			ApiTimes.of(dto.endsAt()), dto.reason(), new AdminRef(dto.suspendedById(), dto.suspendedByName()), end);
	}

	@Override
	public String toString() {
		return "UserSuspensionHistoryResponse[id=" + id + ", type=" + type + ", reason=***]";
	}

	@Schema(description = "관리자")
	public record AdminRef(
		@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "관리자 ID") Long id,
		@Schema(description = "이름. 그 계정을 읽을 수 없으면 null") @Nullable String name) {
	}

	@Schema(description = "정지가 끝난 방법")
	public record End(
		@Schema(requiredMode = Schema.RequiredMode.REQUIRED,
			description = "RELEASED(관리자 해제)·REPLACED(바뀜)·EXPIRED(기간 끝남, 읽을 때 정함)") SuspensionEndType type,
		@Schema(description = "끝난 시각") @Nullable OffsetDateTime at,
		@Schema(description = "끝낸 관리자. 기간이 끝났으면 null") @Nullable AdminRef by) {
	}
}
