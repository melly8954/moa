package com.moa.api.controller.v1.guild.response;

import com.moa.api.dto.guild.GuildUser;

import io.swagger.v3.oas.annotations.media.Schema;

/** 응답의 회원. 로그인 아이디는 싣지 않는다 (specs/024-guild FR-024) */
@Schema(description = "길드 회원")
public record GuildUserResponse(
	@Schema(description = "회원 ID") Long userId,
	@Schema(description = "표시 이름 (닉네임). 탈퇴한 회원은 \"탈퇴한 회원\"") String displayName) {

	public static GuildUserResponse from(GuildUser user) {
		return user == null ? null : new GuildUserResponse(user.userId(), user.displayName());
	}
}
