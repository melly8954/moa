package com.moa.api.entity.guild;

import org.hibernate.annotations.SQLRestriction;

import com.moa.api.dto.guild.GuildJoinPolicy;
import com.moa.common.entity.SoftDeleteEntity;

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
 * 길드 (specs/024-guild). 오래 가는 모임이다. 해산하면 소프트 삭제한다.
 * 길드원 수는 길드 락 안에서만 바꾼다 (research.md R2).
 */
@Getter
@Entity
@Table(name = "tb_guild")
@SQLRestriction(SoftDeleteEntity.NOT_DELETED)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Guild extends SoftDeleteEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 20)
	private String name;

	@Column(name = "name_key", nullable = false, length = 20)
	private String nameKey;

	@Column(nullable = false, length = 500)
	private String description;

	@Column(name = "game_code", length = 50)
	private String gameCode;

	@Enumerated(EnumType.STRING)
	@Column(name = "join_policy", nullable = false, length = 20)
	private GuildJoinPolicy joinPolicy;

	@Column(name = "owner_user_id", nullable = false)
	private Long ownerUserId;

	@Column(name = "member_count", nullable = false)
	private int memberCount;

	public Guild(String name, String nameKey, String description, String gameCode, GuildJoinPolicy joinPolicy,
		Long ownerUserId) {
		modify(name, nameKey, description, gameCode, joinPolicy);
		this.ownerUserId = ownerUserId;
		this.memberCount = 1;
	}

	/** 길드장이 정보를 고친다 (US6-AC1) */
	public void modify(String name, String nameKey, String description, String gameCode, GuildJoinPolicy joinPolicy) {
		this.name = name;
		this.nameKey = nameKey;
		this.description = description;
		this.gameCode = gameCode;
		this.joinPolicy = joinPolicy;
	}

	public void changeOwner(Long userId) {
		this.ownerUserId = userId;
	}

	public boolean isOwner(Long userId) {
		return ownerUserId.equals(userId);
	}

	public void memberJoined() {
		this.memberCount++;
	}

	public void memberLeft() {
		this.memberCount = Math.max(0, memberCount - 1);
	}
}
