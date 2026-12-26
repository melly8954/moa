package com.moa.api.application.v1.party;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.moa.api.application.v1.notification.NotificationApplication;
import com.moa.api.dto.notification.NotificationType;
import com.moa.api.dto.party.InviteResult;
import com.moa.api.dto.party.PartyView;
import com.moa.api.service.party.PartyInvitationService;
import com.moa.api.service.party.PartyMemberService;
import com.moa.api.service.party.PartyService;
import com.moa.api.service.user.MemberActivityPolicy;
import com.moa.api.service.user.UserService;

import lombok.RequiredArgsConstructor;

/**
 * 파티 회원 직접 초대 (specs/008-party US11, research.md R16). 수락은 초대 코드 입장과 같은 길(admit, Via.INVITE)을 탄다.
 */
@Component
@RequiredArgsConstructor
public class PartyInvitationApplication {

	private static final String MY_PARTY_LINK = "/my-party";

	private final PartyInvitationService partyInvitationService;
	private final PartyApplication partyApplication;
	private final PartyService partyService;
	private final MemberActivityPolicy memberActivityPolicy;
	private final UserService userService;
	private final NotificationApplication notificationApplication;

	/** 멤버가 회원을 초대한다. 받은 회원에게 PARTY_INVITED를 보낸다 (US11-AC1) */
	@Transactional
	public Long invite(Long inviterUserId, Long partyId, Long inviteeUserId) {
		memberActivityPolicy.requireInvitableMember(inviteeUserId);
		InviteResult result = partyInvitationService.invite(partyId, inviterUserId, inviteeUserId);
		String inviterName = userService.displayNames(List.of(inviterUserId)).get(inviterUserId);
		notificationApplication.notify(inviteeUserId, NotificationType.PARTY_INVITED,
			inviterName + "님이 「" + result.partyTitle() + "」 파티에 초대했습니다", MY_PARTY_LINK);
		return result.invitationId();
	}

	/** 받은 초대의 파티. 비멤버로 본 모양이라 초대 코드는 싣지 않는다 (US11-AC7) */
	@Transactional(readOnly = true)
	public PartyView getParty(Long userId, Long invitationId) {
		Long partyId = partyInvitationService.getUsablePartyId(invitationId, userId);
		return partyApplication.view(partyService.getSnapshotForMembers(partyId));
	}

	/** 받은 초대를 수락해 멤버가 된다 (US11-AC2, AC6, AC7) */
	@Transactional
	public PartyView accept(Long userId, Long invitationId, String positionCode, String tierCode) {
		partyApplication.requireAllowed(userId);
		Long partyId = partyInvitationService.accept(invitationId, userId);
		partyApplication.requireTier(partyId, tierCode);
		partyApplication.admit(partyId, userId, positionCode, tierCode, PartyMemberService.Via.INVITE);
		return partyApplication.get(partyId, userId);
	}

	/** 받은 초대를 거절한다 (US11-AC3) */
	@Transactional
	public void decline(Long userId, Long invitationId) {
		partyInvitationService.decline(invitationId, userId);
	}
}
