package com.moa.api.repository.jpa.party;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.moa.api.entity.party.PartyMember;

import jakarta.persistence.LockModeType;

public interface PartyMemberRepository extends JpaRepository<PartyMember, Long> {

	/** 들어온 순서. 같은 시각이면 id가 작은 쪽이 먼저다 (FR-010) */
	List<PartyMember> findByPartyIdOrderByJoinedAtAscIdAsc(Long partyId);

	/**
	 * 들어온 순서의 잠금 읽기. 일반 조회는 트랜잭션의 첫 조회 때 스냅숏을 보므로, 파티 락을 기다리는 사이 커밋된 멤버를 놓친다
	 * (research.md R6)
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select m from PartyMember m where m.partyId = :partyId order by m.joinedAt asc, m.id asc")
	List<PartyMember> findForUpdateByPartyId(@Param("partyId") Long partyId);

	List<PartyMember> findByPartyIdIn(List<Long> partyIds);

	Optional<PartyMember> findByUserId(Long userId);

	Optional<PartyMember> findByPartyIdAndUserId(Long partyId, Long userId);

	boolean existsByPartyIdAndUserId(Long partyId, Long userId);

	void deleteByPartyId(Long partyId);

	/**
	 * 탈퇴했는데 멤버 행이나 대기 신청·초대가 남은 회원 (specs/008-party FR-031, research R15). 탈퇴한 회원은 회원 엔터티의 기본 조회에서
	 * 빠지므로 네이티브 쿼리로 찾는다
	 */
	@Query(value = "select u.id from tb_user u where u.withdrawn_at is not null"
		+ " and (exists (select 1 from tb_party_member m where m.user_id = u.id)"
		+ " or exists (select 1 from tb_party_join_request r where r.user_id = u.id and r.status = 'PENDING')"
		+ " or exists (select 1 from tb_party_invitation i where i.invitee_user_id = u.id and i.status = 'PENDING'))"
		+ " order by u.id", nativeQuery = true)
	List<Long> findWithdrawnUserIdsWithLeftovers();
}
