package com.moa.api.dto.party;

/**
 * 받은 초대 (contracts/party-api.md "내 파티" invitations)
 *
 * @param inviter 초대한 회원. 표시 이름을 붙였다
 */
public record ReceivedInvitationView(PartyInvitationDto invitation, PartyDto party, MemberRef inviter) {
}
