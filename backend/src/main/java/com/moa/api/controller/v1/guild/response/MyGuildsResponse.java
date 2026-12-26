package com.moa.api.controller.v1.guild.response;

import java.util.List;

import com.moa.api.dto.guild.MyGuildsView;

import io.swagger.v3.oas.annotations.media.Schema;

/** 내 길드 (specs/024-guild US7-AC1) */
@Schema(description = "내 길드")
public record MyGuildsResponse(
	@Schema(description = "속한 길드 (들어온 순)") List<GuildSummaryResponse> guilds,
	@Schema(description = "대기 신청") List<MyGuildJoinRequestResponse> joinRequests,
	@Schema(description = "받은 초대 (받은 순)") List<MyGuildInvitationResponse> invitations) {

	public static MyGuildsResponse from(MyGuildsView view) {
		return new MyGuildsResponse(view.guilds().stream().map(GuildSummaryResponse::from).toList(),
			view.joinRequests().stream().map(MyGuildJoinRequestResponse::from).toList(),
			view.invitations().stream().map(MyGuildInvitationResponse::from).toList());
	}
}
