package com.moa.api.entity.guild;

import com.moa.api.dto.guild.GuildMessageType;
import com.moa.api.dto.guild.GuildSystemEvent;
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
 * 길드 채널 메시지 (specs/024-guild US3). 회원이 보낸 CHAT과 안내 SYSTEM이 있다.
 * 안내 문구는 저장하지 않고 화면이 system_event와 대상 회원 이름으로 만든다.
 */
@Getter
@Entity
@Table(name = "tb_guild_message")
@HardDelete(reason = "지우는 기능이 없고 길드가 해산돼도 남긴다")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GuildMessage extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "guild_id", nullable = false)
	private Long guildId;

	@Column(name = "channel_id", nullable = false)
	private Long channelId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private GuildMessageType type;

	@Column(name = "sender_user_id")
	private Long senderUserId;

	@Column(length = 1000)
	private String content;

	@Enumerated(EnumType.STRING)
	@Column(name = "system_event", length = 30)
	private GuildSystemEvent systemEvent;

	@Column(name = "subject_user_id")
	private Long subjectUserId;

	private GuildMessage(Long guildId, Long channelId, GuildMessageType type, Long senderUserId, String content,
		GuildSystemEvent systemEvent, Long subjectUserId) {
		this.guildId = guildId;
		this.channelId = channelId;
		this.type = type;
		this.senderUserId = senderUserId;
		this.content = content;
		this.systemEvent = systemEvent;
		this.subjectUserId = subjectUserId;
	}

	public static GuildMessage chat(Long guildId, Long channelId, Long senderUserId, String content) {
		return new GuildMessage(guildId, channelId, GuildMessageType.CHAT, senderUserId, content, null, null);
	}

	public static GuildMessage system(Long guildId, Long channelId, GuildSystemEvent event, Long subjectUserId) {
		return new GuildMessage(guildId, channelId, GuildMessageType.SYSTEM, null, null, event, subjectUserId);
	}
}
