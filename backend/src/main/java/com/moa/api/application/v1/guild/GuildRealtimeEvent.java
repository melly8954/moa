package com.moa.api.application.v1.guild;

import java.util.List;

/**
 * 길드 화면을 바꾸는 실시간 이벤트 (specs/024-guild contracts/guild-realtime.md "이벤트"). 커밋 뒤 GuildRealtimeNotifier가 보낸다.
 *
 * @param type MESSAGE, MEMBERS_CHANGED, GUILD_UPDATED, CHANNELS_CHANGED, GUILD_DISBANDED, KICKED, JOIN_REQUESTS_CHANGED
 * @param payload 화면에 갈 값 (응답과 같은 모양의 Map)
 * @param toUserId 개인 주소(/user/queue/guilds)로 보낼 회원. null이면 길드 주소(/topic/guilds/{id})
 * @param unsubscribeUserIds 보낸 뒤 길드 주소 구독을 끊을 회원들 (나감, 내보내짐, 해산)
 */
public record GuildRealtimeEvent(String type, Long guildId, Object payload, Long toUserId,
	List<Long> unsubscribeUserIds) {

	public static GuildRealtimeEvent toGuild(String type, Long guildId, Object payload) {
		return new GuildRealtimeEvent(type, guildId, payload, null, List.of());
	}

	public static GuildRealtimeEvent toUser(String type, Long guildId, Object payload, Long userId) {
		return new GuildRealtimeEvent(type, guildId, payload, userId, List.of());
	}

	/** 이 이벤트를 보낸 뒤 그 회원들의 길드 구독을 끊는다 */
	public GuildRealtimeEvent thenUnsubscribe(List<Long> userIds) {
		return new GuildRealtimeEvent(type, guildId, payload, toUserId, List.copyOf(userIds));
	}
}
