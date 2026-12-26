package com.moa.api.dto.guild;

import java.time.LocalDateTime;

import com.moa.api.entity.guild.GuildMessage;

/** 길드 메시지 한 개. 보낸 사람·대상의 이름은 Application이 붙인다 */
public record GuildMessageDto(Long id, Long guildId, Long channelId, GuildMessageType type, Long senderUserId,
	String content, GuildSystemEvent systemEvent, Long subjectUserId, LocalDateTime sentAt) {

	public static GuildMessageDto from(GuildMessage message) {
		return new GuildMessageDto(message.getId(), message.getGuildId(), message.getChannelId(), message.getType(),
			message.getSenderUserId(), message.getContent(), message.getSystemEvent(), message.getSubjectUserId(),
			message.getCreatedAt());
	}
}
