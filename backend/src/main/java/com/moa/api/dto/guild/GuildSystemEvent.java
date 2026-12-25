package com.moa.api.dto.guild;

/** 채널 안내 종류 (specs/024-guild FR-016). 문구는 화면이 대상 회원 이름으로 만든다 */
public enum GuildSystemEvent {
	JOINED,
	LEFT,
	KICKED,
	ROLE_CHANGED,
	OWNER_CHANGED
}
