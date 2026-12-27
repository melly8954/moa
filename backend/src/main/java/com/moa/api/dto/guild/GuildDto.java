package com.moa.api.dto.guild;

import java.time.LocalDateTime;

import com.moa.api.entity.guild.Guild;

/**
 * 길드 한 개. 길드장 이름은 Application이 붙인다.
 *
 * @param capacity 길드원 상한 (설정값)
 */
public record GuildDto(Long id, String name, String description, String gameCode, GuildJoinPolicy joinPolicy,
	Long ownerUserId, int memberCount, int capacity, LocalDateTime createdAt) {

	public static GuildDto from(Guild guild, int capacity) {
		return new GuildDto(guild.getId(), guild.getName(), guild.getDescription(), guild.getGameCode(),
			guild.getJoinPolicy(), guild.getOwnerUserId(), guild.getMemberCount(), capacity, guild.getCreatedAt());
	}
}
