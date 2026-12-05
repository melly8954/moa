package com.moa.api.dto.user;

/**
 * moa 018 US5: 관리자 삭제·복구 알림 메일을 어디로 보내는가 (specs/018-member-withdrawal FR-024, research R15).
 * 관리자 화면은 주소 원문 대신 이것만 본다
 */
public enum NoticeChannel {
	/** 회원 이메일 (019) */
	MEMBER_EMAIL,
	/** 먼저 연결한 소셜 계정의 이메일 (010) */
	SOCIAL_EMAIL,
	/** 보낼 주소가 없다 */
	NONE
}
