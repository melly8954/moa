package com.moa.api.controller.ws.guild;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import lombok.RequiredArgsConstructor;

/**
 * 길드 구독 검사를 붙인다. 키트 WebSocketConfig는 고치지 않고 설정을 하나 더 둔다 (파티와 같다)
 */
@Configuration
@RequiredArgsConstructor
public class GuildWebSocketConfig implements WebSocketMessageBrokerConfigurer {

	private final GuildSubscriptionInterceptor guildSubscriptionInterceptor;

	@Override
	public void configureClientInboundChannel(ChannelRegistration registration) {
		registration.interceptors(guildSubscriptionInterceptor);
	}
}
