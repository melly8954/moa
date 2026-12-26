package com.moa.api.application.v1.guild;

import java.util.List;
import java.util.Map;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.moa.api.dto.guild.GuildChannelDto;
import com.moa.api.dto.guild.GuildMessageDto;
import com.moa.api.dto.guild.GuildMessagePage;
import com.moa.api.dto.guild.GuildMessageView;
import com.moa.api.dto.guild.GuildUser;
import com.moa.api.service.guild.GuildChannelService;
import com.moa.api.service.guild.GuildMessageService;
import com.moa.api.service.user.UserService;

import lombok.RequiredArgsConstructor;

/**
 * 길드 채널과 채팅 (specs/024-guild US3, US6-AC2~AC4). 보내기는 REST로 하고, 커밋 뒤 길드 주소로 보낸다.
 */
@Component
@RequiredArgsConstructor
public class GuildChannelApplication {

	private final GuildChannelService guildChannelService;
	private final GuildMessageService guildMessageService;
	private final GuildApplication guildApplication;
	private final UserService userService;
	private final ApplicationEventPublisher eventPublisher;

	/** 채널을 더한다 (US6-AC2) */
	@Transactional
	public GuildChannelDto create(Long userId, Long guildId, String name) {
		GuildChannelDto channel = guildChannelService.create(guildId, userId, name);
		publishChannelsChanged(guildId);
		return channel;
	}

	/** 채널 이름을 바꾼다 (US6-AC4) */
	@Transactional
	public GuildChannelDto rename(Long userId, Long guildId, Long channelId, String name) {
		GuildChannelDto channel = guildChannelService.rename(guildId, channelId, userId, name);
		publishChannelsChanged(guildId);
		return channel;
	}

	/** 채널을 지운다 (US6-AC4) */
	@Transactional
	public void delete(Long userId, Long guildId, Long channelId) {
		guildChannelService.delete(guildId, channelId, userId);
		publishChannelsChanged(guildId);
	}

	/** 메시지 한 묶음. 오래된 것부터 (US3-AC2, AC7) */
	@Transactional(readOnly = true)
	public GuildMessageView.Page getPage(Long userId, Long guildId, Long channelId, Long before, Long after,
		int size) {
		GuildMessagePage page = guildMessageService.getPage(guildId, channelId, userId, before, after, size);
		Map<Long, String> names = userService.displayNames(page.items().stream()
			.flatMap(message -> GuildPayloads.userIdsOf(message).stream())
			.distinct()
			.toList());
		return new GuildMessageView.Page(page.items().stream().map(message -> view(message, names)).toList(),
			page.hasMore());
	}

	/** 메시지를 보낸다 (US3-AC1) */
	@Transactional
	public GuildMessageView send(Long userId, Long guildId, Long channelId, String content) {
		GuildMessageDto message = guildMessageService.send(guildId, channelId, userId, content);
		guildApplication.publishMessage(message);
		return view(message, userService.displayNames(List.of(userId)));
	}

	private void publishChannelsChanged(Long guildId) {
		eventPublisher.publishEvent(GuildRealtimeEvent.toGuild("CHANNELS_CHANGED", guildId,
			GuildPayloads.channelsChanged(guildChannelService.getChannels(guildId))));
	}

	private static GuildMessageView view(GuildMessageDto message, Map<Long, String> names) {
		return new GuildMessageView(message, user(message.senderUserId(), names), user(message.subjectUserId(), names));
	}

	private static GuildUser user(Long userId, Map<Long, String> names) {
		return userId == null ? null : new GuildUser(userId, names.get(userId));
	}
}
