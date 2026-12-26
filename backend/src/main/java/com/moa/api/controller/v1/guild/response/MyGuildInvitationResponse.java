package com.moa.api.controller.v1.guild.response;

import java.time.OffsetDateTime;

import com.moa.api.dto.guild.MyGuildsView;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "받은 길드 초대")
public record MyGuildInvitationResponse(
	@Schema(description = "초대 ID") Long invitationId,
	@Schema(description = "길드") GuildRefResponse guild,
	@Schema(description = "초대한 회원") GuildUserResponse inviter,
	@Schema(description = "받은 시각") OffsetDateTime invitedAt,
	@Schema(description = "만료 시각") OffsetDateTime expiresAt) {

	public static MyGuildInvitationResponse from(MyGuildsView.Invitation item) {
		return new MyGuildInvitationResponse(item.invitation().id(), GuildRefResponse.from(item.guild()),
			GuildUserResponse.from(item.inviter()), ApiTimes.of(item.invitation().invitedAt()),
			ApiTimes.of(item.invitation().expiresAt()));
	}
}
