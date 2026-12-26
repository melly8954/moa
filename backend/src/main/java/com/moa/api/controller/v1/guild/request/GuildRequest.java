package com.moa.api.controller.v1.guild.request;

import com.moa.api.dto.guild.GuildForm;
import com.moa.api.dto.guild.GuildJoinPolicy;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "길드 만들기·고치기 (specs/024-guild FR-001)")
public record GuildRequest(
	@Schema(description = "이름 2~20자. 앞뒤 공백을 빼고 대소문자 없이 겹치지 않아야 한다") @NotBlank @Size(min = 2, max = 20) String name,
	@Schema(description = "소개 0~500자") @Size(max = 500) String description,
	@Schema(description = "주 게임 코드 (GAME 그룹). 없으면 비운다") @Size(max = 50) String gameCode,
	@Schema(description = "참가 방식") @NotNull GuildJoinPolicy joinPolicy) {

	public GuildForm toForm() {
		return new GuildForm(name, description, gameCode, joinPolicy);
	}
}
