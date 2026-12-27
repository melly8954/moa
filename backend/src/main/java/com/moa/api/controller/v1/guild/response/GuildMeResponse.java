package com.moa.api.controller.v1.guild.response;

import com.moa.api.dto.guild.GuildRelation;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "보는 사람과 길드의 관계")
public record GuildMeResponse(
	@Schema(description = "관계") GuildRelation relation,
	@Schema(description = "대기 신청 ID. PENDING일 때만") Long joinRequestId) {
}
