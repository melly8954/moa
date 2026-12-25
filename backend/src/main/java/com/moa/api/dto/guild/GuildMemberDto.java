package com.moa.api.dto.guild;

import java.time.LocalDateTime;

import com.moa.api.entity.guild.GuildMember;

/** 길드원 한 명 */
public record GuildMemberDto(Long userId, GuildRole role, LocalDateTime joinedAt) {

	public static GuildMemberDto from(GuildMember member) {
		return new GuildMemberDto(member.getUserId(), member.getRole(), member.getJoinedAt());
	}
}
