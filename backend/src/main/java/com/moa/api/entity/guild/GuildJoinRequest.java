package com.moa.api.entity.guild;

import java.time.LocalDateTime;

import com.moa.api.dto.guild.GuildRequestStatus;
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
 * 길드 가입 신청 (specs/024-guild FR-008). 같은 길드에 대기 신청은 하나다 (uk_guild_join_request_..._pending_key).
 */
@Getter
@Entity
@Table(name = "tb_guild_join_request")
@HardDelete(reason = "처리된 신청은 상태로 남긴다. 거절한 날 다시 신청을 막는 데 쓴다")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GuildJoinRequest extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "guild_id", nullable = false)
	private Long guildId;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(nullable = false, length = 200)
	private String message;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private GuildRequestStatus status;

	@Column(name = "decided_at")
	private LocalDateTime decidedAt;

	public GuildJoinRequest(Long guildId, Long userId, String message) {
		this.guildId = guildId;
		this.userId = userId;
		this.message = message;
		this.status = GuildRequestStatus.PENDING;
	}

	public boolean isPending() {
		return status == GuildRequestStatus.PENDING;
	}

	public void approve(LocalDateTime now) {
		decide(GuildRequestStatus.APPROVED, now);
	}

	public void reject(LocalDateTime now) {
		decide(GuildRequestStatus.REJECTED, now);
	}

	public void cancel(LocalDateTime now) {
		decide(GuildRequestStatus.CANCELLED, now);
	}

	private void decide(GuildRequestStatus status, LocalDateTime now) {
		this.status = status;
		this.decidedAt = now;
	}
}
