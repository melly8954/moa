package com.moa.api.dto.party;

/**
 * 초대를 보낸 결과 (US11-AC1)
 *
 * @param partyTitle 알림 제목에 쓴다
 */
public record InviteResult(Long invitationId, String partyTitle) {
}
