package com.moa.api.repository.jpa.party;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.moa.api.dto.party.InvitationStatus;
import com.moa.api.entity.party.PartyInvitation;

/** 파티 초대 (specs/008-party US11) */
public interface PartyInvitationRepository extends JpaRepository<PartyInvitation, Long> {

	/** 받은 초대. 대기 중이고 만료되지 않은 것을 받은 순으로 (US11-AC1, AC8) */
	List<PartyInvitation> findByInviteeUserIdAndStatusAndExpiresAtAfterOrderByIdAsc(Long inviteeUserId,
		InvitationStatus status, LocalDateTime now);

	/** 만료와 상관없이 이 회원의 대기 초대 (멤버가 되거나 탈퇴하면 모두 취소) */
	List<PartyInvitation> findByInviteeUserIdAndStatus(Long inviteeUserId, InvitationStatus status);

	Optional<PartyInvitation> findByPartyIdAndInviteeUserIdAndStatus(Long partyId, Long inviteeUserId,
		InvitationStatus status);

	/** 이 파티의 초대를 그 시각 뒤에 그 상태로 끝냈는지 (거절 뒤 다시 초대 막기, US11-AC13) */
	boolean existsByPartyIdAndInviteeUserIdAndStatusAndDecidedAtAfter(Long partyId, Long inviteeUserId,
		InvitationStatus status, LocalDateTime since);

	/**
	 * 해산한 파티의 대기 초대를 끝낸다. 행은 남겨 수락하면 B107로 알린다 (US11-AC8). 해산은 이어서 파티 엔터티를 고치므로
	 * 영속성 컨텍스트를 비우지 않는다
	 */
	@Modifying(flushAutomatically = true)
	@Query("update PartyInvitation i set i.status = :to, i.decidedAt = :now"
		+ " where i.partyId = :partyId and i.status = :from")
	int updateStatusByPartyId(@Param("partyId") Long partyId, @Param("from") InvitationStatus from,
		@Param("to") InvitationStatus to, @Param("now") LocalDateTime now);
}
