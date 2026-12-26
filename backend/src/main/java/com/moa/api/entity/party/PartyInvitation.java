package com.moa.api.entity.party;

import java.time.LocalDateTime;

import com.moa.api.dto.party.InvitationStatus;
import com.moa.common.entity.BaseEntity;
import com.moa.common.entity.HardDelete;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 파티 초대 (specs/008-party US11, FR-032). 파티와 회원 쌍마다 대기 초대는 하나다 (가상 열 pending_key 유니크).
 * 보낸 뒤 24시간이 지나면 대기여도 쓸 수 없다.
 */
@Getter
@Entity
@Table(name = "tb_party_invitation")
@HardDelete(reason = "끝난 초대는 상태로 남긴다. 해산하면 대기 초대를 CANCELLED로 바꾼다")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PartyInvitation extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "party_id", nullable = false)
	private Long partyId;

	@Column(name = "inviter_user_id", nullable = false)
	private Long inviterUserId;

	@Column(name = "invitee_user_id", nullable = false)
	private Long inviteeUserId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private InvitationStatus status;

	@Column(name = "expires_at", nullable = false)
	private LocalDateTime expiresAt;

	@Column(name = "decided_at")
	private LocalDateTime decidedAt;

	public PartyInvitation(Long partyId, Long inviterUserId, Long inviteeUserId, LocalDateTime expiresAt) {
		this.partyId = partyId;
		this.inviterUserId = inviterUserId;
		this.inviteeUserId = inviteeUserId;
		this.status = InvitationStatus.PENDING;
		this.expiresAt = expiresAt;
	}

	/** 대기 중이고 만료되지 않았다 */
	public boolean isUsable(LocalDateTime now) {
		return status == InvitationStatus.PENDING && expiresAt.isAfter(now);
	}

	public void accept(LocalDateTime now) {
		decide(InvitationStatus.ACCEPTED, now);
	}

	public void decline(LocalDateTime now) {
		decide(InvitationStatus.DECLINED, now);
	}

	public void cancel(LocalDateTime now) {
		decide(InvitationStatus.CANCELLED, now);
	}

	private void decide(InvitationStatus status, LocalDateTime now) {
		this.status = status;
		this.decidedAt = now;
	}
}
