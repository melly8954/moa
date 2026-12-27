package com.moa.api.service.guild;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.moa.api.dto.guild.GuildNotice;
import com.moa.api.entity.guild.Guild;
import com.moa.api.entity.guild.GuildInvitation;
import com.moa.api.repository.reader.guild.GuildReader;
import com.moa.api.repository.writer.guild.GuildWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;

import lombok.RequiredArgsConstructor;

/**
 * 길드 초대 (specs/024-guild US4, FR-012, research.md R5). 파티 초대와 같은 모양이다.
 */
@Service
@RequiredArgsConstructor
public class GuildInvitationService {

	/** 받은 회원이 거절하면 이 시간 동안 같은 길드가 다시 초대하지 못한다 (US4-AC9) */
	private static final Duration REINVITE_AFTER_DECLINE = Duration.ofHours(24);

	private final GuildReader guildReader;
	private final GuildWriter guildWriter;
	private final GuildLimits limits;

	/**
	 * 길드장·운영진이 회원을 초대한다 (US4-AC1). 받을 수 있는 회원인지(탈퇴·관리자 계정)는 부르는 쪽이 먼저 본다.
	 * 내보내진 회원도 초대할 수 있다 (US4-AC6).
	 *
	 * @return 초대 ID와 알림에 쓸 길드 이름
	 * @throws ServiceException 없는 길드 R001, 길드장·운영진이 아니면 A602, 이미 길드원이거나 대기 초대가 있으면 B610,
	 *     24시간 안에 거절했으면 B618
	 */
	public Invited invite(Long guildId, Long inviterId, Long inviteeId) {
		Guild guild = GuildRules.requireGuild(guildReader, guildId);
		GuildRules.requireManager(guildReader, guildId, inviterId);
		if (guildReader.isMember(guildId, inviteeId)) {
			throw new ServiceException(ErrorCode.GUILD_ALREADY_INVITED);
		}
		LocalDateTime now = LocalDateTime.now();
		if (guildReader.hasDeclinedInvitationSince(guildId, inviteeId, now.minus(REINVITE_AFTER_DECLINE))) {
			throw new ServiceException(ErrorCode.GUILD_REINVITE_TOO_SOON);
		}
		GuildInvitation pending = guildReader.findPendingInvitation(guildId, inviteeId).orElse(null);
		if (pending != null) {
			if (pending.isUsable(now)) {
				throw new ServiceException(ErrorCode.GUILD_ALREADY_INVITED);
			}
			// 만료된 대기 초대는 끝내고 새로 보낸다 (대기 초대는 쌍마다 하나)
			pending.cancel(now);
		}
		try {
			GuildInvitation saved = guildWriter.saveInvitation(new GuildInvitation(guildId, inviterId, inviteeId,
				now.plusDays(limits.invitationDays())));
			return new Invited(saved.getId(), new GuildNotice(guildId, guild.getName(), inviteeId, List.of()));
		} catch (DataIntegrityViolationException e) {
			throw new ServiceException(ErrorCode.GUILD_ALREADY_INVITED);
		}
	}

	/**
	 * 받은 초대를 수락한다 (US4-AC2). 길드원으로 들이는 일은 부르는 쪽이 이어서 한다.
	 *
	 * @return 초대한 길드
	 * @throws ServiceException 없거나 남의 초대 R001, 끝났거나 만료됐거나 해산한 길드의 초대 B609
	 */
	public Long accept(Long invitationId, Long userId) {
		GuildInvitation invitation = requireUsable(invitationId, userId);
		invitation.accept(LocalDateTime.now());
		return invitation.getGuildId();
	}

	/**
	 * 받은 초대를 거절한다 (US4-AC3). 초대한 쪽에 알리지 않는다.
	 *
	 * @throws ServiceException 없거나 남의 초대 R001, 끝났거나 만료된 초대 B609
	 */
	public void decline(Long invitationId, Long userId) {
		requireUsable(invitationId, userId).decline(LocalDateTime.now());
	}

	/** 이 회원이 받은 대기 초대를 모두 끝낸다 (탈퇴, FR-021) */
	public void cancelAllOf(Long userId) {
		LocalDateTime now = LocalDateTime.now();
		guildReader.findPendingInvitationsOf(userId).forEach(invitation -> invitation.cancel(now));
	}

	private GuildInvitation requireUsable(Long invitationId, Long userId) {
		GuildInvitation invitation = guildReader.findInvitation(invitationId)
			.filter(found -> found.getInviteeUserId().equals(userId))
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		if (!invitation.isUsable(LocalDateTime.now()) || guildReader.find(invitation.getGuildId()).isEmpty()) {
			throw new ServiceException(ErrorCode.GUILD_INVITATION_INVALID);
		}
		return invitation;
	}

	/** 초대한 결과 */
	public record Invited(Long invitationId, GuildNotice notice) {
	}
}
