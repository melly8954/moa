package com.moa.api.service.party;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.moa.api.dto.party.InviteResult;
import com.moa.api.dto.party.JoinPolicy;
import com.moa.api.dto.party.PartyDto;
import com.moa.api.dto.party.PartyInvitationDto;
import com.moa.api.dto.party.ReceivedInvitationDto;
import com.moa.api.entity.party.Party;
import com.moa.api.entity.party.PartyInvitation;
import com.moa.api.repository.reader.party.PartyReader;
import com.moa.api.repository.writer.party.PartyWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;

import lombok.RequiredArgsConstructor;

/**
 * 파티 회원 직접 초대 (specs/008-party US11, FR-032, research.md R16). 수락으로 멤버가 되는 일은 PartyMemberService.admit이 한다.
 */
@Service
@RequiredArgsConstructor
public class PartyInvitationService {

	/** 초대가 유효한 시간 (FR-032) */
	static final Duration VALID_FOR = Duration.ofHours(24);

	/** 거절한 회원을 같은 파티가 다시 초대하지 못하는 시간 (FR-032, US11-AC13) */
	static final Duration REINVITE_AFTER_DECLINE = Duration.ofHours(24);

	private final PartyReader partyReader;
	private final PartyWriter partyWriter;

	/**
	 * 방장이, 공개 파티면 멤버도 회원을 초대한다 (US11-AC1, AC11). 받는 회원이 관리자 계정이거나 없는지는 Application이 먼저 본다.
	 *
	 * @throws ServiceException 해산·없는 파티 R001, 멤버가 아니면 A102, 승인·비공개 파티의 방장 아닌 멤버 A101, 이미 멤버이거나
	 *         대기 초대가 있으면 B114, 참가 제한 B104, 24시간 안에 거절당했으면 B115
	 */
	public InviteResult invite(Long partyId, Long inviterUserId, Long inviteeUserId) {
		Party party = partyReader.find(partyId).orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		if (!partyReader.isMember(partyId, inviterUserId)) {
			throw new ServiceException(ErrorCode.PARTY_MEMBER_ONLY);
		}
		if (!canInvite(party, inviterUserId)) {
			throw new ServiceException(ErrorCode.PARTY_HOST_ONLY);
		}
		if (partyReader.isMember(partyId, inviteeUserId)) {
			throw new ServiceException(ErrorCode.PARTY_ALREADY_INVITED);
		}
		if (partyReader.isBanned(partyId, inviteeUserId)) {
			throw new ServiceException(ErrorCode.PARTY_BANNED);
		}
		LocalDateTime now = LocalDateTime.now();
		if (partyReader.hasDeclinedInvitationSince(partyId, inviteeUserId, now.minus(REINVITE_AFTER_DECLINE))) {
			throw new ServiceException(ErrorCode.PARTY_REINVITE_TOO_SOON);
		}
		PartyInvitation pending = partyReader.findPendingInvitation(partyId, inviteeUserId).orElse(null);
		if (pending != null) {
			if (pending.isUsable(now)) {
				throw new ServiceException(ErrorCode.PARTY_ALREADY_INVITED);
			}
			// 만료된 대기 행은 새 초대가 덮는다 (data-model.md)
			pending.cancel(now);
			partyWriter.saveInvitation(pending);
		}
		try {
			PartyInvitation saved = partyWriter.saveInvitation(
				new PartyInvitation(partyId, inviterUserId, inviteeUserId, now.plus(VALID_FOR)));
			return new InviteResult(saved.getId(), party.getTitle());
		} catch (DataIntegrityViolationException e) {
			// 같은 회원을 동시에 초대함
			throw new ServiceException(ErrorCode.PARTY_ALREADY_INVITED);
		}
	}

	/**
	 * 받은 초대를 수락 상태로 바꾸고 그 파티를 돌려준다 (US11-AC2). 멤버로 들이는 일은 이어서 Application이 admit으로 한다.
	 * admit이 실패하면 트랜잭션이 되돌아가 초대는 대기로 남는다 (US11-AC6).
	 *
	 * @throws ServiceException 없거나 남의 초대 R001, 끝났거나 만료됐거나 해산했으면 B107
	 */
	public Long accept(Long invitationId, Long userId) {
		PartyInvitation invitation = requireUsable(invitationId, userId);
		invitation.accept(LocalDateTime.now());
		return invitation.getPartyId();
	}

	/**
	 * 받은 초대의 파티 (수락 창에서 포지션·티어 조건을 보인다, US11-AC7). 비공개 파티여도 받은 회원은 본다.
	 *
	 * @throws ServiceException 없거나 남의 초대 R001, 끝났거나 만료됐거나 해산했으면 B107
	 */
	public Long getUsablePartyId(Long invitationId, Long userId) {
		return requireUsable(invitationId, userId).getPartyId();
	}

	/**
	 * 받은 초대를 거절한다 (US11-AC3). 초대한 쪽에 알리지 않고 참가 제한도 만들지 않는다. 같은 파티는 24시간 동안 다시 초대하지
	 * 못한다 (US11-AC13).
	 *
	 * @throws ServiceException 없거나 남의 초대 R001, 끝났거나 만료됐거나 해산했으면 B107
	 */
	public void decline(Long invitationId, Long userId) {
		requireUsable(invitationId, userId).decline(LocalDateTime.now());
	}

	/** 받은 초대. 대기 중이고 만료되지 않았고 파티가 있고 아직 쓸 수 있는 것만 받은 순 (US11-AC1, AC8, AC12) */
	public List<ReceivedInvitationDto> getReceived(Long userId) {
		List<PartyInvitation> invitations = partyReader.findUsableInvitationsOf(userId, LocalDateTime.now());
		Map<Long, Party> parties = partyReader.findAll(invitations.stream().map(PartyInvitation::getPartyId).toList())
			.stream()
			.collect(Collectors.toMap(Party::getId, Function.identity()));
		return invitations.stream()
			.filter(invitation -> parties.containsKey(invitation.getPartyId()))
			.filter(invitation -> canInvite(parties.get(invitation.getPartyId()), invitation.getInviterUserId()))
			.map(invitation -> new ReceivedInvitationDto(PartyInvitationDto.from(invitation),
				PartyDto.from(parties.get(invitation.getPartyId()))))
			.toList();
	}

	/** 탈퇴한 회원의 대기 초대를 모두 취소한다 (FR-031) */
	public void cancelAllOf(Long userId) {
		LocalDateTime now = LocalDateTime.now();
		partyReader.findPendingInvitationsOf(userId).forEach(invitation -> invitation.cancel(now));
	}

	/**
	 * 참가 방식을 건너뛰는 초대는 방장만 한다. 공개 파티는 누구나 바로 들어오니 멤버도 초대한다 (FR-032, 2026-12-27)
	 */
	private static boolean canInvite(Party party, Long inviterUserId) {
		return party.isHost(inviterUserId) || party.getJoinPolicy() == JoinPolicy.OPEN;
	}

	/**
	 * 쓸 수 있는 받은 초대. 방장이 아닌 멤버가 보낸 초대는 그사이 파티가 공개가 아니게 됐으면 쓸 수 없다 (US11-AC12)
	 */
	private PartyInvitation requireUsable(Long invitationId, Long userId) {
		PartyInvitation invitation = partyReader.findInvitation(invitationId)
			.filter(found -> found.getInviteeUserId().equals(userId))
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		Party party = partyReader.find(invitation.getPartyId()).orElse(null);
		if (!invitation.isUsable(LocalDateTime.now()) || party == null
			|| !canInvite(party, invitation.getInviterUserId())) {
			throw new ServiceException(ErrorCode.PARTY_INVITE_INVALID);
		}
		return invitation;
	}
}
