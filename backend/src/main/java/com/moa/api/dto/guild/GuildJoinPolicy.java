package com.moa.api.dto.guild;

/** 길드 참가 방식 (specs/024-guild FR-003). 초대 전용 길드는 길드 찾기에 보이지 않고 길드원만 본다 */
public enum GuildJoinPolicy {
	/** 바로 가입 */
	OPEN,
	/** 신청 → 길드장·운영진이 받음 */
	APPROVAL,
	/** 초대받은 회원만 */
	INVITE_ONLY
}
