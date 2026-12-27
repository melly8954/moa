package com.moa.api.service.guild;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.moa.api.dto.guild.GuildChange;
import com.moa.api.dto.guild.GuildDisbandResult;
import com.moa.api.dto.guild.GuildJoinPolicy;
import com.moa.api.dto.guild.GuildMessageDto;
import com.moa.api.dto.guild.GuildRole;
import com.moa.api.dto.guild.GuildSystemEvent;
import com.moa.api.entity.guild.Guild;
import com.moa.api.entity.guild.GuildMember;
import com.moa.api.repository.reader.guild.GuildReader;
import com.moa.api.repository.writer.guild.GuildWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;

import lombok.RequiredArgsConstructor;

/**
 * 길드원이 되고 빠지고 역할이 바뀌는 일 (specs/024-guild US2, US4, US5, US7). 모든 쓰기는 길드 락 안에서 센다 (research.md R2).
 */
@Service
@RequiredArgsConstructor
public class GuildMemberService {

	private final GuildReader guildReader;
	private final GuildWriter guildWriter;
	private final GuildLimits limits;

	/** 길드원이 되는 길 (contracts/guild-api.md "멤버가 되는 길") */
	public enum Via {
		/** 공개 길드에 가입 */
		OPEN,
		/** 길드장·운영진이 신청을 받음 */
		APPROVAL,
		/** 초대를 수락. 참가 방식과 참가 제한을 보지 않고, 참가 제한을 지운다 (FR-007) */
		INVITE
	}

	public boolean isMember(Long guildId, Long userId) {
		return guildReader.isMember(guildId, userId);
	}

	/** 이 회원이 속한 길드들 */
	public List<Long> findGuildIdsOf(Long userId) {
		return guildReader.findMembershipsOf(userId).stream().map(GuildMember::getGuildId).toList();
	}

	/**
	 * 회원을 길드원으로 들인다. 순서는 contracts/guild-api.md "멤버가 되는 길"이다.
	 *
	 * @return JOINED 안내가 든 결과
	 * @throws ServiceException 없는 길드 R001(공개 가입으로 초대 전용 길드를 부르면 R001), 공개가 아닌 길드에 가입 B606,
	 *     참가 제한 B605, 이미 길드원 B604, 정원 B602, 길드 5개 B603
	 */
	public GuildChange admit(Long guildId, Long userId, Via via) {
		Guild guild = GuildRules.requireGuildForUpdate(guildReader, guildId);
		if (via == Via.OPEN && guild.getJoinPolicy() != GuildJoinPolicy.OPEN) {
			throw new ServiceException(guild.getJoinPolicy() == GuildJoinPolicy.INVITE_ONLY ? ErrorCode.NOT_FOUND
				: ErrorCode.GUILD_JOIN_POLICY_MISMATCH);
		}
		if (via != Via.INVITE && guildReader.isBanned(guildId, userId)) {
			throw new ServiceException(ErrorCode.GUILD_BANNED);
		}
		if (guildReader.isMember(guildId, userId)) {
			throw new ServiceException(ErrorCode.GUILD_ALREADY_JOINED);
		}
		if (guild.getMemberCount() >= limits.capacity()) {
			throw new ServiceException(ErrorCode.GUILD_FULL);
		}
		guildWriter.lockUser(userId);
		if (guildReader.countMembershipsOf(userId) >= limits.maxPerUser()) {
			throw new ServiceException(ErrorCode.GUILD_LIMIT_EXCEEDED);
		}
		LocalDateTime now = LocalDateTime.now();
		try {
			guildWriter.saveMember(new GuildMember(guildId, userId, GuildRole.MEMBER, now));
		} catch (DataIntegrityViolationException e) {
			throw new ServiceException(ErrorCode.GUILD_ALREADY_JOINED);
		}
		guild.memberJoined();
		// 그 길드에 낸 신청과 그 길드에서 받은 다른 초대는 뜻이 없다 (US4-AC2). 다른 길드의 것은 그대로다
		guildReader.findPendingRequest(guildId, userId).ifPresent(request -> request.cancel(now));
		guildReader.findPendingInvitation(guildId, userId).ifPresent(invitation -> invitation.cancel(now));
		if (via == Via.INVITE) {
			guildWriter.deleteBan(guildId, userId);
		}
		GuildMessageDto joined = GuildRules.saveSystem(guildReader, guildWriter, guildId, GuildSystemEvent.JOINED,
			userId);
		return new GuildChange(guildId, guild.getName(), List.of(joined), null, false);
	}

	/**
	 * 길드원이 나간다 (US7-AC2~AC4). 혼자 남은 길드장이 나가면 해산한다.
	 *
	 * @return 해산했으면 disbanded = true이고 해산 결과는 disbandResult로 꺼낸다
	 * @throws ServiceException 없는 길드 R001, 길드원이 아니면 A603, 다른 길드원이 있는 길드장이면 B611
	 */
	public Leave leave(Long guildId, Long userId) {
		Guild guild = GuildRules.requireGuildForUpdate(guildReader, guildId);
		GuildMember member = GuildRules.requireMember(guildReader, guildId, userId);
		if (member.isOwner()) {
			if (guild.getMemberCount() > 1) {
				throw new ServiceException(ErrorCode.GUILD_OWNER_CANNOT_LEAVE);
			}
			GuildDisbandResult result = GuildRules.disband(guildReader, guildWriter, guild, userId);
			return new Leave(new GuildChange(guildId, guild.getName(), List.of(), null, true), result);
		}
		guildWriter.deleteMember(member);
		guild.memberLeft();
		GuildMessageDto left = GuildRules.saveSystem(guildReader, guildWriter, guildId, GuildSystemEvent.LEFT, userId);
		return new Leave(new GuildChange(guildId, guild.getName(), List.of(left), null, false), null);
	}

	/**
	 * 탈퇴한 회원을 뺀다 (FR-021). 길드장이면 가장 먼저 들어온 운영진, 없으면 가장 먼저 들어온 길드원이 잇고, 혼자였으면 해산한다.
	 */
	public Leave leaveByWithdrawal(Long guildId, Long userId) {
		Guild guild = GuildRules.requireGuildForUpdate(guildReader, guildId);
		GuildMember member = guildReader.findMember(guildId, userId)
			.orElseThrow(() -> new ServiceException(ErrorCode.GUILD_MEMBER_ONLY));
		List<GuildMember> others = guildReader.findMembers(guildId).stream()
			.filter(other -> !other.getUserId().equals(userId))
			.toList();
		if (member.isOwner() && others.isEmpty()) {
			GuildDisbandResult result = GuildRules.disband(guildReader, guildWriter, guild, userId);
			return new Leave(new GuildChange(guildId, guild.getName(), List.of(), null, true), result);
		}
		List<GuildMessageDto> messages = new ArrayList<>();
		Long newOwner = null;
		guildWriter.deleteMember(member);
		guild.memberLeft();
		messages.add(GuildRules.saveSystem(guildReader, guildWriter, guildId, GuildSystemEvent.LEFT, userId));
		if (member.isOwner()) {
			GuildMember next = GuildRules.successor(others);
			next.changeRole(GuildRole.OWNER);
			guild.changeOwner(next.getUserId());
			newOwner = next.getUserId();
			messages.add(GuildRules.saveSystem(guildReader, guildWriter, guildId, GuildSystemEvent.OWNER_CHANGED,
				newOwner));
		}
		return new Leave(new GuildChange(guildId, guild.getName(), messages, newOwner, false), null);
	}

	/**
	 * 길드장·운영진이 길드원을 내보낸다 (US5-AC4). 그 회원은 공개 가입·신청으로 다시 들어오지 못한다 (FR-007).
	 *
	 * @throws ServiceException 없는 길드 R001, 길드장·운영진이 아니면 A602, 자기 자신 B616, 그 회원이 길드원이 아니면 R001,
	 *     운영진이 운영진·길드장을 내보내면 A605
	 */
	public GuildChange kick(Long guildId, Long actorId, Long targetUserId) {
		Guild guild = GuildRules.requireGuildForUpdate(guildReader, guildId);
		GuildMember actor = GuildRules.requireManager(guildReader, guildId, actorId);
		if (actorId.equals(targetUserId)) {
			throw new ServiceException(ErrorCode.GUILD_SELF_TARGET);
		}
		GuildMember target = guildReader.findMember(guildId, targetUserId)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		if (!actor.isOwner() && target.getRole() != GuildRole.MEMBER) {
			throw new ServiceException(ErrorCode.GUILD_TARGET_NOT_ALLOWED);
		}
		guildWriter.deleteMember(target);
		guild.memberLeft();
		guildWriter.saveBan(guildId, targetUserId);
		GuildMessageDto kicked = GuildRules.saveSystem(guildReader, guildWriter, guildId, GuildSystemEvent.KICKED,
			targetUserId);
		return new GuildChange(guildId, guild.getName(), List.of(kicked), null, false);
	}

	/**
	 * 길드장이 역할을 바꾼다 (US5-AC3). 같은 역할이면 아무것도 남기지 않는다.
	 *
	 * @throws ServiceException 없는 길드 R001, 길드장이 아니면 A601, 자기 자신 B616, 그 회원이 길드원이 아니면 R001,
	 *     길드장 역할로 바꾸려 하면 V001(길드장 넘기기를 쓴다)
	 */
	public GuildChange changeRole(Long guildId, Long ownerId, Long targetUserId, GuildRole role) {
		Guild guild = GuildRules.requireGuildForUpdate(guildReader, guildId);
		GuildRules.requireOwner(guild, ownerId);
		if (ownerId.equals(targetUserId)) {
			throw new ServiceException(ErrorCode.GUILD_SELF_TARGET);
		}
		if (role == GuildRole.OWNER) {
			throw new ServiceException(ErrorCode.INVALID_INPUT);
		}
		GuildMember target = guildReader.findMember(guildId, targetUserId)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		if (target.getRole() == role) {
			return new GuildChange(guildId, guild.getName(), List.of(), null, false);
		}
		target.changeRole(role);
		GuildMessageDto changed = GuildRules.saveSystem(guildReader, guildWriter, guildId,
			GuildSystemEvent.ROLE_CHANGED, targetUserId);
		return new GuildChange(guildId, guild.getName(), List.of(changed), null, false);
	}

	/**
	 * 길드장을 넘긴다 (US5-AC5). 이전 길드장은 운영진이 된다.
	 *
	 * @throws ServiceException 없는 길드 R001, 길드장이 아니면 A601, 자기 자신 B616, 그 회원이 길드원이 아니면 R001
	 */
	public GuildChange transferOwner(Long guildId, Long ownerId, Long targetUserId) {
		Guild guild = GuildRules.requireGuildForUpdate(guildReader, guildId);
		GuildRules.requireOwner(guild, ownerId);
		if (ownerId.equals(targetUserId)) {
			throw new ServiceException(ErrorCode.GUILD_SELF_TARGET);
		}
		GuildMember target = guildReader.findMember(guildId, targetUserId)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		GuildMember owner = GuildRules.requireMember(guildReader, guildId, ownerId);
		owner.changeRole(GuildRole.MANAGER);
		target.changeRole(GuildRole.OWNER);
		guild.changeOwner(targetUserId);
		GuildMessageDto changed = GuildRules.saveSystem(guildReader, guildWriter, guildId,
			GuildSystemEvent.OWNER_CHANGED, targetUserId);
		return new GuildChange(guildId, guild.getName(), List.of(changed), targetUserId, false);
	}

	/** 탈퇴했는데 길드원 행, 대기 신청, 대기 초대가 남은 회원 (FR-021) */
	public List<Long> findWithdrawnUserIdsWithLeftovers() {
		return guildReader.findWithdrawnUserIdsWithLeftovers();
	}

	/**
	 * 나간 결과.
	 *
	 * @param disband 해산했으면 해산 결과, 아니면 null
	 */
	public record Leave(GuildChange change, GuildDisbandResult disband) {
	}
}
