package com.moa.api.entity.guild;

import com.moa.common.entity.BaseEntity;
import com.moa.common.entity.HardDelete;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 길드 참가 제한 (specs/024-guild FR-007). 내보내진 회원은 공개 가입·신청으로 다시 들어오지 못한다.
 */
@Getter
@Entity
@Table(name = "tb_guild_ban")
@HardDelete(reason = "운영진 초대를 수락하면 지운다 (FR-007)")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GuildBan extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "guild_id", nullable = false)
	private Long guildId;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	public GuildBan(Long guildId, Long userId) {
		this.guildId = guildId;
		this.userId = userId;
	}
}
