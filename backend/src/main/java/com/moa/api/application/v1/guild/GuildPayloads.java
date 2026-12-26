package com.moa.api.application.v1.guild;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.moa.api.dto.guild.GuildChannelDto;
import com.moa.api.dto.guild.GuildMessageDto;
import com.moa.api.dto.guild.GuildUser;
import com.moa.api.dto.guild.GuildView;
import com.moa.common.response.ApiTimes;

/**
 * 실시간 이벤트의 payload (contracts/guild-realtime.md "이벤트"). REST 응답과 같은 이름·모양으로 만든다.
 */
final class GuildPayloads {

	private GuildPayloads() {
	}

	static List<Long> userIdsOf(GuildMessageDto message) {
		List<Long> ids = new ArrayList<>();
		if (message.senderUserId() != null) {
			ids.add(message.senderUserId());
		}
		if (message.subjectUserId() != null) {
			ids.add(message.subjectUserId());
		}
		return ids;
	}

	/** GuildMessage (contracts/guild-api.md) */
	static Map<String, Object> message(GuildMessageDto message, Map<Long, String> names) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("id", message.id());
		payload.put("channelId", message.channelId());
		payload.put("type", message.type().name());
		payload.put("sender", user(message.senderUserId(), names));
		payload.put("content", message.content());
		payload.put("systemEvent", message.systemEvent() == null ? null : message.systemEvent().name());
		payload.put("subject", user(message.subjectUserId(), names));
		payload.put("sentAt", String.valueOf(ApiTimes.of(message.sentAt())));
		return payload;
	}

	/** {members, memberCount, ownerUserId} */
	static Map<String, Object> membersChanged(GuildView view) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("members", view.members().stream().map(GuildPayloads::member).toList());
		payload.put("memberCount", view.guild().memberCount());
		payload.put("ownerUserId", view.guild().ownerUserId());
		return payload;
	}

	/** {name, description, gameCode, joinPolicy} */
	static Map<String, Object> guildUpdated(GuildView view) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("name", view.guild().name());
		payload.put("description", view.guild().description());
		payload.put("gameCode", view.guild().gameCode());
		payload.put("joinPolicy", view.guild().joinPolicy().name());
		return payload;
	}

	/** {channels: [{id, name}]} */
	static Map<String, Object> channelsChanged(List<GuildChannelDto> channels) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("channels", channels.stream().map(channel -> {
			Map<String, Object> item = new LinkedHashMap<>();
			item.put("id", channel.id());
			item.put("name", channel.name());
			return item;
		}).toList());
		return payload;
	}

	private static Map<String, Object> member(GuildView.Member member) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("userId", member.user().userId());
		payload.put("displayName", member.user().displayName());
		payload.put("role", member.role().name());
		payload.put("joinedAt", String.valueOf(ApiTimes.of(member.joinedAt())));
		return payload;
	}

	private static Map<String, Object> user(Long userId, Map<Long, String> names) {
		if (userId == null) {
			return null;
		}
		GuildUser user = new GuildUser(userId, names.get(userId));
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("userId", user.userId());
		payload.put("displayName", user.displayName());
		return payload;
	}
}
