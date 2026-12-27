package com.moa.api.dto.party;

/**
 * 파티 초대 상태 (specs/008-party data-model.md tb_party_invitation). 엔터티와 API가 함께 쓰는 값이라 dto에 둔다
 */
public enum InvitationStatus {
	/** 대기 중. expires_at이 지나면 대기여도 쓸 수 없다 */
	PENDING,
	/** 수락함 */
	ACCEPTED,
	/** 거절함 */
	DECLINED,
	/** 취소됨 (다른 길로 멤버가 됨, 탈퇴, 만료된 행을 새 초대가 덮음) */
	CANCELLED
}
