package com.moa.api.dto.party;

import java.time.LocalDateTime;

import com.moa.api.entity.party.PartyInvitation;

/** 파티 초대 (specs/008-party US11) */
public record PartyInvitationDto(Long id, Long partyId, Long inviterUserId, Long inviteeUserId,
	InvitationStatus status, LocalDateTime invitedAt, LocalDateTime expiresAt) {

	public static PartyInvitationDto from(PartyInvitation invitation) {
		return new PartyInvitationDto(invitation.getId(), invitation.getPartyId(), invitation.getInviterUserId(),
			invitation.getInviteeUserId(), invitation.getStatus(), invitation.getCreatedAt(),
			invitation.getExpiresAt());
	}
}
