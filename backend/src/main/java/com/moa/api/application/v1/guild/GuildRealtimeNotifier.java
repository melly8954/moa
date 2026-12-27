package com.moa.api.application.v1.guild;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 길드 실시간 이벤트를 보낸다 (specs/024-guild contracts/guild-realtime.md). 커밋 뒤에 보낸다 (파티와 같은 방식).
 * 모양은 {@code {type, guildId, payload, occurredAt}}이다.
 */
@Component
public class GuildRealtimeNotifier {

	public static final String TOPIC_PREFIX = "/topic/guilds/";
	public static final String USER_DESTINATION = "/queue/guilds";

	private final SimpMessagingTemplate messagingTemplate;
	private final MessageChannel brokerChannel;
	private final GuildSubscriptionRegistry subscriptionRegistry;

	public GuildRealtimeNotifier(SimpMessagingTemplate messagingTemplate,
		@Qualifier("brokerChannel") MessageChannel brokerChannel, GuildSubscriptionRegistry subscriptionRegistry) {
		this.messagingTemplate = messagingTemplate;
		this.brokerChannel = brokerChannel;
		this.subscriptionRegistry = subscriptionRegistry;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void on(GuildRealtimeEvent event) {
		Map<String, Object> message = new LinkedHashMap<>();
		message.put("type", event.type());
		message.put("guildId", event.guildId());
		message.put("payload", event.payload());
		message.put("occurredAt", OffsetDateTime.now().toString());
		if (event.toUserId() == null) {
			messagingTemplate.convertAndSend(TOPIC_PREFIX + event.guildId(), (Object)message);
		} else {
			messagingTemplate.convertAndSendToUser(String.valueOf(event.toUserId()), USER_DESTINATION,
				(Object)message);
		}
		event.unsubscribeUserIds().forEach(userId -> unsubscribe(userId, event.guildId()));
	}

	/** 브로커에 UNSUBSCRIBE를 보내 그 구독을 지운다. 연결과 다른 구독(알림, 파티)은 그대로다 */
	private void unsubscribe(Long userId, Long guildId) {
		for (GuildSubscriptionRegistry.Subscription subscription : subscriptionRegistry.takeAll(userId, guildId)) {
			SimpMessageHeaderAccessor accessor = SimpMessageHeaderAccessor.create(SimpMessageType.UNSUBSCRIBE);
			accessor.setSessionId(subscription.sessionId());
			accessor.setSubscriptionId(subscription.subscriptionId());
			accessor.setLeaveMutable(true);
			brokerChannel.send(MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders()));
		}
	}
}
