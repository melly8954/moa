package com.moa.api.dto.guild;

/** 보는 사람과 길드의 관계 (contracts/guild-api.md GuildDetail.me) */
public enum GuildRelation {
	NONE,
	MEMBER,
	MANAGER,
	OWNER,
	PENDING,
	BANNED
}
