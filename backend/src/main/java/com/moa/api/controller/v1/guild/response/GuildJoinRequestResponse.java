package com.moa.api.controller.v1.guild.response;

import java.time.OffsetDateTime;

import com.moa.api.dto.guild.GuildJoinRequestView;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "길드 가입 신청 (운영진이 보는 목록)")
public record GuildJoinRequestResponse(
	@Schema(description = "신청 ID") Long joinRequestId,
	@Schema(description = "신청한 회원") GuildUserResponse user,
	@Schema(description = "한마디") String message,
	@Schema(description = "신청 시각") OffsetDateTime appliedAt) {

	public static GuildJoinRequestResponse from(GuildJoinRequestView view) {
		return new GuildJoinRequestResponse(view.request().id(), GuildUserResponse.from(view.user()),
			view.request().message(), ApiTimes.of(view.request().appliedAt()));
	}
}
