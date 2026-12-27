package com.moa.api.controller.ws.guild;

import java.security.Principal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import com.moa.api.application.v1.guild.GuildApplication;
import com.moa.api.application.v1.guild.GuildRealtimeNotifier;
import com.moa.api.application.v1.guild.GuildSubscriptionRegistry;

import lombok.RequiredArgsConstructor;

/**
 * 길드 주소 구독은 그 길드의 지금 길드원만 할 수 있다 (specs/024-guild contracts/guild-realtime.md "구독").
 * 허락한 구독은 기록해, 길드원에서 빠지면 서버가 끊을 수 있게 한다.
 */
@Component
@RequiredArgsConstructor
public class GuildSubscriptionInterceptor implements ChannelInterceptor {

	private static final Pattern GUILD_TOPIC = Pattern.compile("^" + Pattern.quote(GuildRealtimeNotifier.TOPIC_PREFIX)
		+ "(\\d+)$");

	private final GuildApplication guildApplication;
	private final GuildSubscriptionRegistry subscriptionRegistry;

	@Override
	public Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
		if (accessor == null || accessor.getCommand() == null) {
			return message;
		}
		Long userId = userId(accessor.getUser());
		switch (accessor.getCommand()) {
			case SUBSCRIBE -> checkSubscribe(accessor, userId);
			case UNSUBSCRIBE -> {
				if (userId != null) {
					subscriptionRegistry.remove(userId, accessor.getSessionId(), accessor.getSubscriptionId());
				}
			}
			case DISCONNECT -> {
				if (userId != null) {
					subscriptionRegistry.removeSession(userId, accessor.getSessionId());
				}
			}
		}
		return message;
	}

	private void checkSubscribe(StompHeaderAccessor accessor, Long userId) {
		String destination = accessor.getDestination();
		Matcher matcher = destination == null ? null : GUILD_TOPIC.matcher(destination);
		if (matcher == null || !matcher.matches()) {
			return;
		}
		Long guildId = Long.valueOf(matcher.group(1));
		if (userId == null || !guildApplication.isMember(guildId, userId)) {
			throw new MessageDeliveryException("길드원만 구독할 수 있습니다");
		}
		subscriptionRegistry.add(userId, new GuildSubscriptionRegistry.Subscription(accessor.getSessionId(),
			accessor.getSubscriptionId(), guildId));
	}

	private static Long userId(Principal user) {
		return user == null ? null : Long.valueOf(user.getName());
	}
}
