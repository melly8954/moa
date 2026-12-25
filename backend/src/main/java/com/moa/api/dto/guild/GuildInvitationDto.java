package com.moa.api.dto.guild;

import java.time.LocalDateTime;

import com.moa.api.entity.guild.GuildInvitation;

/** 길드 초대 */
public record GuildInvitationDto(Long id, Long guildId, Long inviterUserId, Long inviteeUserId,
	LocalDateTime invitedAt, LocalDateTime expiresAt) {

	public static GuildInvitationDto from(GuildInvitation invitation) {
		return new GuildInvitationDto(invitation.getId(), invitation.getGuildId(), invitation.getInviterUserId(),
			invitation.getInviteeUserId(), invitation.getCreatedAt(), invitation.getExpiresAt());
	}
}
