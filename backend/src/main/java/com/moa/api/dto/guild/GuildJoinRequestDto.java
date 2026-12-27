package com.moa.api.dto.guild;

import java.time.LocalDateTime;

import com.moa.api.entity.guild.GuildJoinRequest;

/** 대기 중인 가입 신청 */
public record GuildJoinRequestDto(Long id, Long guildId, Long userId, String message, LocalDateTime appliedAt) {

	public static GuildJoinRequestDto from(GuildJoinRequest request) {
		return new GuildJoinRequestDto(request.getId(), request.getGuildId(), request.getUserId(),
			request.getMessage(), request.getCreatedAt());
	}
}
