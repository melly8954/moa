package com.moa.api.controller.v1.guild.response;

import java.time.OffsetDateTime;

import com.moa.api.dto.guild.GuildRole;
import com.moa.api.dto.guild.GuildView;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "길드원")
public record GuildMemberResponse(
	@Schema(description = "회원 ID") Long userId,
	@Schema(description = "표시 이름 (닉네임)") String displayName,
	@Schema(description = "역할") GuildRole role,
	@Schema(description = "들어온 시각") OffsetDateTime joinedAt) {

	public static GuildMemberResponse from(GuildView.Member member) {
		return new GuildMemberResponse(member.user().userId(), member.user().displayName(), member.role(),
			ApiTimes.of(member.joinedAt()));
	}
}
