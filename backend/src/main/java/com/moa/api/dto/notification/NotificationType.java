package com.moa.api.dto.notification;

/**
 * 개인 알림 종류 (specs/007-notifications research R5). 알림을 보내는 기능이 생길 때 그 기능의 스펙이 더한다
 * (예: COMMENT, INVITE, MESSAGE, SANCTION). 엔터티와 API가 함께 쓰는 값이라 dto에 둔다 (006 NoticeStatus와 같은 이유)
 */
public enum NotificationType {
	/** 운영자가 한 사용자에게 알리는 시스템 알림 */
	SYSTEM,
	/** 승인 파티에 참가 신청이 옴. 받는 사람: 방장 (specs/008-party FR-029) */
	PARTY_APPLIED,
	/** 참가 신청이 승인됨. 받는 사람: 신청자 */
	PARTY_APPROVED,
	/** 참가 신청이 거절됨. 받는 사람: 신청자 */
	PARTY_REJECTED,
	/** 방장을 이어받음. 받는 사람: 새 방장 */
	PARTY_HOST_CHANGED,
	/** 파티에서 내보내짐. 받는 사람: 내보내진 회원 */
	PARTY_KICKED,
	/** 방장이 파티를 해산함. 받는 사람: 방장 말고 멤버와 대기 신청자 */
	PARTY_DISSOLVED,
	/** 멤버가 파티에 초대함. 받는 사람: 초대받은 회원 (specs/008-party US11) */
	PARTY_INVITED,
	/** 길드장·운영진이 길드에 초대함. 받는 사람: 초대받은 회원 (specs/024-guild FR-020) */
	GUILD_INVITED,
	/** 승인 길드에 가입 신청이 옴. 받는 사람: 길드장과 운영진 */
	GUILD_APPLIED,
	/** 가입 신청을 받음. 받는 사람: 신청한 회원 */
	GUILD_APPROVED,
	/** 가입 신청을 거절함. 받는 사람: 신청한 회원 */
	GUILD_REJECTED,
	/** 길드에서 내보냄. 받는 사람: 내보내진 회원 */
	GUILD_KICKED,
	/** 길드장이 역할을 바꿈. 받는 사람: 그 회원 */
	GUILD_ROLE_CHANGED,
	/** 길드장을 넘기거나 잇게 됨. 받는 사람: 새 길드장 */
	GUILD_OWNER_CHANGED,
	/** 길드장이 해산함. 받는 사람: 길드장을 뺀 길드원과 대기 신청자 */
	GUILD_DISBANDED,
	/** 숏폼 처리가 끝나 공개됨 (specs/015-game-shortform FR-004). 받는 사람: 올린 회원 */
	SHORTFORM_READY,
	/** 숏폼 처리에 실패함. 받는 사람: 올린 회원 */
	SHORTFORM_FAILED,
	/** 1:1 문의에 처음 답변했다 (specs/017-customer-center FR-012) */
	INQUIRY_ANSWERED
}
