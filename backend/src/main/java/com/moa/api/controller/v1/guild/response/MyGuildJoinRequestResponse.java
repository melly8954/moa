package com.moa.api.controller.v1.guild.response;

import java.time.OffsetDateTime;

import com.moa.api.dto.guild.MyGuildsSnapshot;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "내 대기 신청")
public record MyGuildJoinRequestResponse(
	@Schema(description = "신청 ID") Long joinRequestId,
	@Schema(description = "길드") GuildRefResponse guild,
	@Schema(description = "신청 시각") OffsetDateTime appliedAt) {

	public static MyGuildJoinRequestResponse from(MyGuildsSnapshot.Request request) {
		return new MyGuildJoinRequestResponse(request.joinRequestId(), GuildRefResponse.from(request.guild()),
			ApiTimes.of(request.appliedAt()));
	}
}
