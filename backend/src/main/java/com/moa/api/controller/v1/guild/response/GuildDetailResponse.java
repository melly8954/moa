package com.moa.api.controller.v1.guild.response;

import java.time.OffsetDateTime;
import java.util.List;

import com.moa.api.dto.guild.GuildDto;
import com.moa.api.dto.guild.GuildJoinPolicy;
import com.moa.api.dto.guild.GuildView;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

/** 길드 화면 (contracts/guild-api.md GuildDetail) */
@Schema(description = "길드 상세")
public record GuildDetailResponse(
	@Schema(description = "길드 ID") Long id,
	@Schema(description = "이름") String name,
	@Schema(description = "소개") String description,
	@Schema(description = "주 게임 코드. 없으면 null") String gameCode,
	@Schema(description = "참가 방식") GuildJoinPolicy joinPolicy,
	@Schema(description = "길드원 수") int memberCount,
	@Schema(description = "길드원 상한") int capacity,
	@Schema(description = "길드장") GuildUserResponse owner,
	@Schema(description = "만든 시각") OffsetDateTime createdAt,
	@Schema(description = "길드원. 길드장, 운영진, 길드원 순, 같은 역할은 들어온 순") List<GuildMemberResponse> members,
	@Schema(description = "채널. 길드원에게만, 아니면 빈 목록") List<GuildChannelResponse> channels,
	@Schema(description = "나와의 관계") GuildMeResponse me,
	@Schema(description = "대기 신청 수. 길드장·운영진에게만, 아니면 null") Integer pendingRequestCount) {

	public static GuildDetailResponse from(GuildView view) {
		GuildDto guild = view.guild();
		return new GuildDetailResponse(guild.id(), guild.name(), guild.description(), guild.gameCode(),
			guild.joinPolicy(), guild.memberCount(), guild.capacity(), GuildUserResponse.from(view.owner()),
			ApiTimes.of(guild.createdAt()), view.members().stream().map(GuildMemberResponse::from).toList(),
			view.channels().stream().map(GuildChannelResponse::from).toList(),
			new GuildMeResponse(view.relation(), view.joinRequestId()), view.pendingRequestCount());
	}
}
