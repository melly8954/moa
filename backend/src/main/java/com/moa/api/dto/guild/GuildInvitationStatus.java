package com.moa.api.dto.guild;

/** 길드 초대 상태 (specs/024-guild data-model.md). 만료는 expires_at으로 읽을 때 거른다 */
public enum GuildInvitationStatus {
	PENDING,
	ACCEPTED,
	DECLINED,
	CANCELLED
}
