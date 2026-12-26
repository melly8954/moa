package com.moa.api.dto.party;

/** 받은 초대와 그 파티 (specs/008-party US11, 내 파티 "받은 초대") */
public record ReceivedInvitationDto(PartyInvitationDto invitation, PartyDto party) {
}
