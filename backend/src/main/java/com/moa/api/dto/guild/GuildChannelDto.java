package com.moa.api.dto.guild;

import com.moa.api.entity.guild.GuildChannel;

/** 길드 채널 */
public record GuildChannelDto(Long id, String name) {

	public static GuildChannelDto from(GuildChannel channel) {
		return new GuildChannelDto(channel.getId(), channel.getName());
	}
}
