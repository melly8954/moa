package com.moa.api.dto.guild;

/** 길드 안의 역할 (specs/024-guild FR-004). 길드장은 한 명이다 */
public enum GuildRole {
	OWNER,
	MANAGER,
	MEMBER;

	/** 길드장이나 운영진인지. 초대, 신청 처리, 내보내기, 채널 관리를 할 수 있다 */
	public boolean isManager() {
		return this == OWNER || this == MANAGER;
	}
}
