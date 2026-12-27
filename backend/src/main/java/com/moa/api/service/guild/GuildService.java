package com.moa.api.service.guild;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.moa.api.dto.guild.GuildChannelDto;
import com.moa.api.dto.guild.GuildDisbandResult;
import com.moa.api.dto.guild.GuildDto;
import com.moa.api.dto.guild.GuildForm;
import com.moa.api.dto.guild.GuildInvitationDto;
import com.moa.api.dto.guild.GuildJoinPolicy;
import com.moa.api.dto.guild.GuildMemberDto;
import com.moa.api.dto.guild.GuildRelation;
import com.moa.api.dto.guild.GuildRole;
import com.moa.api.dto.guild.GuildSnapshot;
import com.moa.api.dto.guild.MyGuildsSnapshot;
import com.moa.api.entity.guild.Guild;
import com.moa.api.entity.guild.GuildChannel;
import com.moa.api.entity.guild.GuildInvitation;
import com.moa.api.entity.guild.GuildJoinRequest;
import com.moa.api.entity.guild.GuildMember;
import com.moa.api.repository.reader.guild.GuildReader;
import com.moa.api.repository.writer.guild.GuildWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.response.ErrorResponse.FieldError;

import lombok.RequiredArgsConstructor;

/**
 * 길드 만들기, 보기, 고치기, 해산 (specs/024-guild US1, US2, US6, US7).
 */
@Service
@RequiredArgsConstructor
public class GuildService {

	static final String DEFAULT_CHANNEL = "일반";

	private final GuildReader guildReader;
	private final GuildWriter guildWriter;
	private final GuildLimits limits;

	/**
	 * 길드를 만든다 (US1). 만든 회원이 길드장이고 "일반" 채널이 생긴다.
	 *
	 * @param games 고를 수 있는 게임 코드 (켜진 GAME 그룹)
	 * @throws ServiceException 없는 게임 V001, 이름 겹침 B601, 길드 5개 B603
	 */
	public GuildDto create(Long userId, GuildForm form, Set<String> games) {
		String gameCode = requireGame(form.gameCode(), games);
		guildWriter.lockUser(userId);
		if (guildReader.countMembershipsOf(userId) >= limits.maxPerUser()) {
			throw new ServiceException(ErrorCode.GUILD_LIMIT_EXCEEDED);
		}
		String nameKey = GuildRules.key(form.name());
		if (guildReader.existsByNameKey(nameKey)) {
			throw new ServiceException(ErrorCode.GUILD_NAME_IN_USE);
		}
		Guild guild;
		try {
			guild = guildWriter.save(new Guild(GuildRules.display(form.name()), nameKey, description(form),
				gameCode, form.joinPolicy(), userId));
		} catch (DataIntegrityViolationException e) {
			throw new ServiceException(ErrorCode.GUILD_NAME_IN_USE);
		}
		guildWriter.saveMember(new GuildMember(guild.getId(), userId, GuildRole.OWNER, LocalDateTime.now()));
		guildWriter.saveChannel(new GuildChannel(guild.getId(), DEFAULT_CHANNEL, GuildRules.key(DEFAULT_CHANNEL), 1));
		return GuildDto.from(guild, limits.capacity());
	}

	/**
	 * 길드장이 정보를 고친다 (US6-AC1). 승인에서 다른 방식으로 바꾸면 대기 신청을 취소한다.
	 *
	 * @return 대기 신청을 취소했는지
	 * @throws ServiceException 없는 길드 R001, 길드장이 아니면 A601, 없는 게임 V001, 이름 겹침 B601
	 */
	public boolean modify(Long guildId, Long userId, GuildForm form, Set<String> games) {
		Guild guild = GuildRules.requireGuildForUpdate(guildReader, guildId);
		GuildRules.requireOwner(guild, userId);
		String gameCode = guild.getGameCode() != null && guild.getGameCode().equals(form.gameCode())
			? guild.getGameCode() : requireGame(form.gameCode(), games);
		String nameKey = GuildRules.key(form.name());
		if (!nameKey.equals(guild.getNameKey()) && guildReader.existsByNameKey(nameKey)) {
			throw new ServiceException(ErrorCode.GUILD_NAME_IN_USE);
		}
		boolean cancelRequests = guild.getJoinPolicy() == GuildJoinPolicy.APPROVAL
			&& form.joinPolicy() != GuildJoinPolicy.APPROVAL;
		guild.modify(GuildRules.display(form.name()), nameKey, description(form), gameCode, form.joinPolicy());
		try {
			guildWriter.flush();
		} catch (DataIntegrityViolationException e) {
			throw new ServiceException(ErrorCode.GUILD_NAME_IN_USE);
		}
		if (cancelRequests) {
			LocalDateTime now = LocalDateTime.now();
			guildReader.findPendingRequests(guildId).forEach(request -> request.cancel(now));
		}
		return cancelRequests;
	}

	/**
	 * 길드장이 해산한다 (US6-AC5).
	 *
	 * @throws ServiceException 없는 길드 R001, 길드장이 아니면 A601
	 */
	public GuildDisbandResult disband(Long guildId, Long userId) {
		Guild guild = GuildRules.requireGuildForUpdate(guildReader, guildId);
		GuildRules.requireOwner(guild, userId);
		return GuildRules.disband(guildReader, guildWriter, guild, userId);
	}

	/**
	 * 길드 화면 (US2-AC7, AC8). 초대 전용 길드는 길드원에게만 보인다 (FR-011).
	 *
	 * @param viewerUserId 로그인하지 않았으면 null
	 * @throws ServiceException 없거나 볼 수 없는 길드 R001
	 */
	public GuildSnapshot getSnapshot(Long guildId, Long viewerUserId) {
		Guild guild = GuildRules.requireGuild(guildReader, guildId);
		List<GuildMember> members = guildReader.findMembers(guildId);
		GuildMember me = viewerUserId == null ? null
			: members.stream().filter(member -> member.getUserId().equals(viewerUserId)).findFirst().orElse(null);
		if (me == null && guild.getJoinPolicy() == GuildJoinPolicy.INVITE_ONLY) {
			throw new ServiceException(ErrorCode.NOT_FOUND);
		}
		GuildRelation relation = GuildRelation.NONE;
		Long joinRequestId = null;
		if (me != null) {
			relation = GuildRelation.valueOf(me.getRole().name());
		} else if (viewerUserId != null) {
			GuildJoinRequest pending = guildReader.findPendingRequest(guildId, viewerUserId).orElse(null);
			if (pending != null) {
				relation = GuildRelation.PENDING;
				joinRequestId = pending.getId();
			} else if (guildReader.isBanned(guildId, viewerUserId)) {
				relation = GuildRelation.BANNED;
			}
		}
		List<GuildChannelDto> channels = me == null ? List.of()
			: guildReader.findChannels(guildId).stream().map(GuildChannelDto::from).toList();
		Integer pendingCount = me != null && me.getRole().isManager()
			? (int)guildReader.countPendingRequests(guildId) : null;
		return new GuildSnapshot(GuildDto.from(guild, limits.capacity()), sorted(members), channels, relation,
			joinRequestId,
			pendingCount);
	}

	/** 실시간 이벤트에 쓸 길드원 보기 (길드원에게 보낸다) */
	public GuildSnapshot getSnapshotForMembers(Long guildId) {
		Guild guild = GuildRules.requireGuild(guildReader, guildId);
		List<GuildChannelDto> channels = guildReader.findChannels(guildId).stream().map(GuildChannelDto::from)
			.toList();
		return new GuildSnapshot(GuildDto.from(guild, limits.capacity()), sorted(guildReader.findMembers(guildId)),
			channels,
			GuildRelation.MEMBER, null, null);
	}

	/**
	 * 길드 찾기 (US2-AC1, AC2, FR-019).
	 *
	 * @param name 이름 일부. 비었으면 모두
	 * @param gameCode 비었으면 모든 게임
	 */
	public Page<GuildDto> search(String name, String gameCode, Pageable pageable) {
		String nameKey = name == null || name.isBlank() ? null : GuildRules.key(name);
		String game = gameCode == null || gameCode.isBlank() ? null : gameCode.strip();
		return guildReader.search(nameKey, game, pageable).map(found -> GuildDto.from(found, limits.capacity()));
	}

	/** 내 길드 (US7-AC1). 해산한 길드의 신청·초대는 빠진다 */
	public MyGuildsSnapshot getMine(Long userId) {
		List<GuildMember> memberships = guildReader.findMembershipsOf(userId);
		List<GuildJoinRequest> requests = guildReader.findPendingRequestsOf(userId);
		List<GuildInvitation> invitations = guildReader.findUsableInvitationsOf(userId, LocalDateTime.now());
		Set<Long> guildIds = new LinkedHashSet<>();
		memberships.forEach(member -> guildIds.add(member.getGuildId()));
		requests.forEach(request -> guildIds.add(request.getGuildId()));
		invitations.forEach(invitation -> guildIds.add(invitation.getGuildId()));
		Map<Long, GuildDto> guilds = guildReader.findAll(guildIds).stream()
			.collect(Collectors.toMap(Guild::getId, found -> GuildDto.from(found, limits.capacity())));
		return new MyGuildsSnapshot(
			memberships.stream()
				.filter(member -> guilds.containsKey(member.getGuildId()))
				.map(member -> new MyGuildsSnapshot.Membership(guilds.get(member.getGuildId()), member.getRole()))
				.toList(),
			requests.stream()
				.filter(request -> guilds.containsKey(request.getGuildId()))
				.map(request -> new MyGuildsSnapshot.Request(request.getId(), guilds.get(request.getGuildId()),
					request.getCreatedAt()))
				.toList(),
			invitations.stream()
				.filter(invitation -> guilds.containsKey(invitation.getGuildId()))
				.map(invitation -> new MyGuildsSnapshot.Invitation(GuildInvitationDto.from(invitation),
					guilds.get(invitation.getGuildId())))
				.toList());
	}

	/** 역할(길드장, 운영진, 길드원) 다음 들어온 순 */
	private static List<GuildMemberDto> sorted(List<GuildMember> members) {
		Map<GuildRole, List<GuildMember>> byRole = members.stream()
			.collect(Collectors.groupingBy(GuildMember::getRole));
		List<GuildMemberDto> result = new ArrayList<>();
		for (GuildRole role : GuildRole.values()) {
			byRole.getOrDefault(role, List.of()).stream().map(GuildMemberDto::from).forEach(result::add);
		}
		return result;
	}

	private static String description(GuildForm form) {
		return form.description() == null ? "" : form.description().strip();
	}

	private static String requireGame(String gameCode, Set<String> games) {
		if (gameCode == null || gameCode.isBlank()) {
			return null;
		}
		String game = gameCode.strip();
		if (!games.contains(game)) {
			throw new ServiceException(ErrorCode.INVALID_INPUT, ErrorCode.INVALID_INPUT.getMessage(),
				List.of(new FieldError("gameCode", "고를 수 없는 게임입니다.")));
		}
		return game;
	}
}
