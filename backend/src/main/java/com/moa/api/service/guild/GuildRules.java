package com.moa.api.service.guild;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.moa.api.dto.guild.GuildDisbandResult;
import com.moa.api.dto.guild.GuildMessageDto;
import com.moa.api.dto.guild.GuildRole;
import com.moa.api.dto.guild.GuildSystemEvent;
import com.moa.api.entity.guild.Guild;
import com.moa.api.entity.guild.GuildChannel;
import com.moa.api.entity.guild.GuildJoinRequest;
import com.moa.api.entity.guild.GuildMember;
import com.moa.api.entity.guild.GuildMessage;
import com.moa.api.repository.reader.guild.GuildReader;
import com.moa.api.repository.writer.guild.GuildWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;

/**
 * 길드 Service들이 함께 쓰는 확인과 안내 남기기 (specs/024-guild). Service가 서로 부르지 않으려고 둔 도우미다.
 */
final class GuildRules {

	private GuildRules() {
	}

	/** 이름 비교 키: NFC, 앞뒤 공백 뺌, 소문자 (FR-002, FR-013) */
	static String key(String name) {
		return Normalizer.normalize(name.strip(), Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
	}

	/** 화면에 보일 이름: NFC, 앞뒤 공백 뺌 */
	static String display(String name) {
		return Normalizer.normalize(name.strip(), Normalizer.Form.NFC);
	}

	static Guild requireGuild(GuildReader reader, Long guildId) {
		return reader.find(guildId).orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
	}

	static Guild requireGuildForUpdate(GuildReader reader, Long guildId) {
		return reader.findForUpdate(guildId).orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
	}

	/**
	 * @throws ServiceException 길드원이 아니면 A603
	 */
	static GuildMember requireMember(GuildReader reader, Long guildId, Long userId) {
		return reader.findMember(guildId, userId).orElseThrow(() -> new ServiceException(ErrorCode.GUILD_MEMBER_ONLY));
	}

	/**
	 * @throws ServiceException 길드장·운영진이 아니면 A602
	 */
	static GuildMember requireManager(GuildReader reader, Long guildId, Long userId) {
		GuildMember member = reader.findMember(guildId, userId)
			.orElseThrow(() -> new ServiceException(ErrorCode.GUILD_MANAGER_ONLY));
		if (!member.getRole().isManager()) {
			throw new ServiceException(ErrorCode.GUILD_MANAGER_ONLY);
		}
		return member;
	}

	/**
	 * @throws ServiceException 길드장이 아니면 A601
	 */
	static void requireOwner(Guild guild, Long userId) {
		if (!guild.isOwner(userId)) {
			throw new ServiceException(ErrorCode.GUILD_OWNER_ONLY);
		}
	}

	/** 길드장과 운영진 */
	static List<Long> managers(GuildReader reader, Long guildId) {
		return reader.findManagerUserIds(guildId);
	}

	/** 맨 앞 채널에 안내를 남긴다 (FR-016). 채널은 늘 하나 이상이다 */
	static GuildMessageDto saveSystem(GuildReader reader, GuildWriter writer, Long guildId, GuildSystemEvent event,
		Long subjectUserId) {
		GuildChannel first = reader.findChannels(guildId).getFirst();
		return GuildMessageDto.from(writer.saveMessage(GuildMessage.system(guildId, first.getId(), event,
			subjectUserId)));
	}

	/** 길드장을 이을 회원: 가장 먼저 들어온 운영진, 없으면 가장 먼저 들어온 길드원 (FR-021) */
	static GuildMember successor(List<GuildMember> others) {
		return others.stream()
			.filter(member -> member.getRole() == GuildRole.MANAGER)
			.findFirst()
			.orElse(others.getFirst());
	}

	/**
	 * 해산한다 (FR-010). 길드장이 해산할 때와 혼자 남은 길드장이 나갈 때 쓴다. 길드 락을 잡은 뒤 부른다.
	 * 대기 신청은 취소하고 신청자도 알림 받을 사람에 넣는다.
	 */
	static GuildDisbandResult disband(GuildReader reader, GuildWriter writer, Guild guild, Long actorId) {
		Set<Long> recipients = new LinkedHashSet<>();
		List<Long> memberIds = reader.findMembers(guild.getId()).stream().map(GuildMember::getUserId).toList();
		memberIds.stream().filter(id -> !id.equals(guild.getOwnerUserId())).forEach(recipients::add);
		LocalDateTime now = LocalDateTime.now();
		for (GuildJoinRequest request : reader.findPendingRequests(guild.getId())) {
			request.cancel(now);
			recipients.add(request.getUserId());
		}
		writer.disband(guild, actorId, now);
		return new GuildDisbandResult(guild.getName(), new ArrayList<>(recipients), memberIds);
	}
}
