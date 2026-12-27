package com.moa.api.entity.guild;

import java.time.LocalDateTime;

import com.moa.api.dto.guild.GuildInvitationStatus;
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
 * 길드 초대 (specs/024-guild FR-012). 길드장·운영진이 보내고 받은 회원이 수락하거나 거절한다. 7일 동안 유효하다.
 */
@Getter
@Entity
@Table(name = "tb_guild_invitation")
@HardDelete(reason = "끝난 초대는 상태로 남긴다. 해산하면 대기 초대를 CANCELLED로 바꾼다")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GuildInvitation extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "guild_id", nullable = false)
	private Long guildId;

	@Column(name = "inviter_user_id", nullable = false)
	private Long inviterUserId;

	@Column(name = "invitee_user_id", nullable = false)
	private Long inviteeUserId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private GuildInvitationStatus status;

	@Column(name = "expires_at", nullable = false)
	private LocalDateTime expiresAt;

	@Column(name = "decided_at")
	private LocalDateTime decidedAt;

	public GuildInvitation(Long guildId, Long inviterUserId, Long inviteeUserId, LocalDateTime expiresAt) {
		this.guildId = guildId;
		this.inviterUserId = inviterUserId;
		this.inviteeUserId = inviteeUserId;
		this.status = GuildInvitationStatus.PENDING;
		this.expiresAt = expiresAt;
	}

	/** 대기 중이고 만료되지 않았는지 */
	public boolean isUsable(LocalDateTime now) {
		return status == GuildInvitationStatus.PENDING && expiresAt.isAfter(now);
	}

	public void accept(LocalDateTime now) {
		decide(GuildInvitationStatus.ACCEPTED, now);
	}

	public void decline(LocalDateTime now) {
		decide(GuildInvitationStatus.DECLINED, now);
	}

	public void cancel(LocalDateTime now) {
		decide(GuildInvitationStatus.CANCELLED, now);
	}

	private void decide(GuildInvitationStatus status, LocalDateTime now) {
		this.status = status;
		this.decidedAt = now;
	}
}
