package com.moa.api.controller.v1.guild.response;

import com.moa.api.dto.guild.GuildChannelDto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "길드 채널")
public record GuildChannelResponse(@Schema(description = "채널 ID") Long id, @Schema(description = "이름") String name) {

	public static GuildChannelResponse from(GuildChannelDto channel) {
		return new GuildChannelResponse(channel.id(), channel.name());
	}
}
