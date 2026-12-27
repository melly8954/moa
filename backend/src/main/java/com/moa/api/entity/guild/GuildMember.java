package com.moa.api.entity.guild;

import java.time.LocalDateTime;

import com.moa.api.dto.guild.GuildRole;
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
 * 길드원 (specs/024-guild). 한 회원은 길드 5개까지 속한다 (FR-005).
 */
@Getter
@Entity
@Table(name = "tb_guild_member")
@HardDelete(reason = "나가거나 내보내지면 행을 지운다. 이력은 채널의 안내 메시지로 남는다")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GuildMember extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "guild_id", nullable = false)
	private Long guildId;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private GuildRole role;

	/** 길드장을 잇는 순서다. 같으면 id가 작은 쪽이 먼저다 (FR-021) */
	@Column(name = "joined_at", nullable = false)
	private LocalDateTime joinedAt;

	public GuildMember(Long guildId, Long userId, GuildRole role, LocalDateTime joinedAt) {
		this.guildId = guildId;
		this.userId = userId;
		this.role = role;
		this.joinedAt = joinedAt;
	}

	public void changeRole(GuildRole role) {
		this.role = role;
	}

	public boolean isOwner() {
		return role == GuildRole.OWNER;
	}
}
