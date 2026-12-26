package com.moa.api.controller.v1.guild.response;

import com.moa.api.dto.guild.GuildDto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 내 길드의 신청·초대에 싣는 길드 */
@Schema(description = "길드 이름과 게임")
public record GuildRefResponse(
	@Schema(description = "길드 ID") Long id,
	@Schema(description = "이름") String name,
	@Schema(description = "주 게임 코드. 없으면 null") String gameCode) {

	public static GuildRefResponse from(GuildDto guild) {
		return new GuildRefResponse(guild.id(), guild.name(), guild.gameCode());
	}
}
