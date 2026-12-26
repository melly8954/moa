package com.moa.api.entity.guild;

import org.hibernate.annotations.SQLRestriction;

import com.moa.common.entity.SoftDeleteEntity;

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
 * 길드 글자 채널 (specs/024-guild FR-013). 지우면 소프트 삭제하고, 그 채널의 메시지는 볼 수 없다 (research.md R3).
 */
@Getter
@Entity
@Table(name = "tb_guild_channel")
@SQLRestriction(SoftDeleteEntity.NOT_DELETED)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GuildChannel extends SoftDeleteEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "guild_id", nullable = false)
	private Long guildId;

	@Column(nullable = false, length = 20)
	private String name;

	@Column(name = "name_key", nullable = false, length = 20)
	private String nameKey;

	@Column(name = "sort_order", nullable = false)
	private int sortOrder;

	public GuildChannel(Long guildId, String name, String nameKey, int sortOrder) {
		this.guildId = guildId;
		this.name = name;
		this.nameKey = nameKey;
		this.sortOrder = sortOrder;
	}

	public void rename(String name, String nameKey) {
		this.name = name;
		this.nameKey = nameKey;
	}
}
