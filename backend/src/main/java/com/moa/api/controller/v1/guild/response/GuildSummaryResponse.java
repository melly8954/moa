package com.moa.api.controller.v1.guild.response;

import java.time.OffsetDateTime;

import com.moa.api.dto.guild.GuildDto;
import com.moa.api.dto.guild.GuildJoinPolicy;
import com.moa.api.dto.guild.GuildRole;
import com.moa.api.dto.guild.GuildSummaryView;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

/** 길드 찾기·내 길드의 한 칸 (contracts/guild-api.md GuildSummary) */
@Schema(description = "길드 요약")
public record GuildSummaryResponse(
	@Schema(description = "길드 ID") Long id,
	@Schema(description = "이름") String name,
	@Schema(description = "소개") String description,
	@Schema(description = "주 게임 코드. 없으면 null") String gameCode,
	@Schema(description = "참가 방식") GuildJoinPolicy joinPolicy,
	@Schema(description = "길드원 수") int memberCount,
	@Schema(description = "길드원 상한") int capacity,
	@Schema(description = "길드장") GuildUserResponse owner,
	@Schema(description = "내 역할. 내 길드에서만, 아니면 null") GuildRole myRole,
	@Schema(description = "만든 시각") OffsetDateTime createdAt) {

	public static GuildSummaryResponse from(GuildSummaryView view) {
		GuildDto guild = view.guild();
		return new GuildSummaryResponse(guild.id(), guild.name(), guild.description(), guild.gameCode(),
			guild.joinPolicy(), guild.memberCount(), guild.capacity(), GuildUserResponse.from(view.owner()),
			view.myRole(), ApiTimes.of(guild.createdAt()));
	}
}
