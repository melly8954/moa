package com.moa.api.service.guild;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.moa.api.dto.guild.GuildJoinPolicy;
import com.moa.api.dto.guild.GuildJoinRequestDto;
import com.moa.api.dto.guild.GuildNotice;
import com.moa.api.entity.guild.Guild;
import com.moa.api.entity.guild.GuildJoinRequest;
import com.moa.api.repository.reader.guild.GuildReader;
import com.moa.api.repository.writer.guild.GuildWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;

import lombok.RequiredArgsConstructor;

/**
 * 승인 길드의 가입 신청 (specs/024-guild US2-AC4, US5-AC1·AC2, FR-008).
 */
@Service
@RequiredArgsConstructor
public class GuildJoinRequestService {

	/** "거절된 날"을 정하는 시간대 (FR-008) */
	private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

	private final GuildReader guildReader;
	private final GuildWriter guildWriter;
	private final GuildLimits limits;

	/**
	 * 가입을 신청한다 (US2-AC4).
	 *
	 * @return 신청과 알림 받을 길드장·운영진
	 * @throws ServiceException 없거나 초대 전용 길드 R001, 공개 길드 B606, 참가 제한 B605, 이미 길드원 B604, 정원 B602,
	 *     대기 신청 B607, 거절된 날 B608
	 */
	public Applied apply(Long guildId, Long userId, String message) {
		Guild guild = GuildRules.requireGuild(guildReader, guildId);
		if (guild.getJoinPolicy() == GuildJoinPolicy.INVITE_ONLY) {
			throw new ServiceException(ErrorCode.NOT_FOUND);
		}
		if (guild.getJoinPolicy() != GuildJoinPolicy.APPROVAL) {
			throw new ServiceException(ErrorCode.GUILD_JOIN_POLICY_MISMATCH);
		}
		if (guildReader.isBanned(guildId, userId)) {
			throw new ServiceException(ErrorCode.GUILD_BANNED);
		}
		if (guildReader.isMember(guildId, userId)) {
			throw new ServiceException(ErrorCode.GUILD_ALREADY_JOINED);
		}
		if (guild.getMemberCount() >= limits.capacity()) {
			throw new ServiceException(ErrorCode.GUILD_FULL);
		}
		if (guildReader.findPendingRequest(guildId, userId).isPresent()) {
			throw new ServiceException(ErrorCode.GUILD_JOIN_REQUEST_PENDING);
		}
		if (guildReader.wasRejectedSince(guildId, userId, startOfToday())) {
			throw new ServiceException(ErrorCode.GUILD_REAPPLY_TOO_SOON);
		}
		GuildJoinRequest saved;
		try {
			saved = guildWriter.saveRequest(new GuildJoinRequest(guildId, userId,
				message == null ? "" : message.strip()));
		} catch (DataIntegrityViolationException e) {
			throw new ServiceException(ErrorCode.GUILD_JOIN_REQUEST_PENDING);
		}
		return new Applied(GuildJoinRequestDto.from(saved),
			new GuildNotice(guildId, guild.getName(), userId, GuildRules.managers(guildReader, guildId)));
	}

	/**
	 * 대기 신청 목록 (US5-AC1). 신청순이다.
	 *
	 * @throws ServiceException 없는 길드 R001, 길드장·운영진이 아니면 A602
	 */
	public List<GuildJoinRequestDto> getPending(Long guildId, Long userId) {
		GuildRules.requireGuild(guildReader, guildId);
		GuildRules.requireManager(guildReader, guildId, userId);
		return guildReader.findPendingRequests(guildId).stream().map(GuildJoinRequestDto::from).toList();
	}

	/**
	 * 신청을 받는다 (US5-AC2). 길드원으로 들이는 일은 부르는 쪽이 이어서 한다.
	 *
	 * @return 신청한 회원
	 * @throws ServiceException 없는 길드 R001, 길드장·운영진이 아니면 A602, 대기 중인 신청이 아니면 R001
	 */
	public Long approve(Long guildId, Long requestId, Long actorId) {
		GuildJoinRequest request = requirePending(guildId, requestId, actorId);
		request.approve(LocalDateTime.now());
		return request.getUserId();
	}

	/**
	 * 신청을 거절한다 (US5-AC2). 그 회원은 다음 날부터 다시 신청할 수 있다.
	 *
	 * @throws ServiceException 없는 길드 R001, 길드장·운영진이 아니면 A602, 대기 중인 신청이 아니면 R001
	 */
	public GuildNotice reject(Long guildId, Long requestId, Long actorId) {
		GuildJoinRequest request = requirePending(guildId, requestId, actorId);
		request.reject(LocalDateTime.now());
		Guild guild = GuildRules.requireGuild(guildReader, guildId);
		return new GuildNotice(guildId, guild.getName(), request.getUserId(),
			GuildRules.managers(guildReader, guildId));
	}

	/**
	 * 내 대기 신청을 취소한다.
	 *
	 * @return 신청 목록이 바뀐 것을 알릴 길드장·운영진
	 * @throws ServiceException 없는 길드나 대기 신청 R001
	 */
	public GuildNotice cancelMine(Long guildId, Long userId) {
		Guild guild = GuildRules.requireGuild(guildReader, guildId);
		GuildJoinRequest request = guildReader.findPendingRequest(guildId, userId)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		request.cancel(LocalDateTime.now());
		return new GuildNotice(guildId, guild.getName(), userId, GuildRules.managers(guildReader, guildId));
	}

	/**
	 * 이 회원의 대기 신청을 모두 취소한다 (탈퇴, FR-021).
	 *
	 * @return 신청이 취소된 길드들
	 */
	public List<Long> cancelAllOf(Long userId) {
		LocalDateTime now = LocalDateTime.now();
		List<GuildJoinRequest> requests = guildReader.findPendingRequestsOf(userId);
		requests.forEach(request -> request.cancel(now));
		return requests.stream().map(GuildJoinRequest::getGuildId).distinct().toList();
	}

	/** 그 길드의 대기 신청 수와 받을 길드장·운영진 (JOIN_REQUESTS_CHANGED) */
	public PendingCount pendingCount(Long guildId) {
		return new PendingCount(guildId, guildReader.countPendingRequests(guildId),
			GuildRules.managers(guildReader, guildId));
	}

	private GuildJoinRequest requirePending(Long guildId, Long requestId, Long actorId) {
		GuildRules.requireGuild(guildReader, guildId);
		GuildRules.requireManager(guildReader, guildId, actorId);
		GuildJoinRequest request = guildReader.findRequest(guildId, requestId)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		if (!request.isPending()) {
			throw new ServiceException(ErrorCode.NOT_FOUND);
		}
		return request;
	}

	private static LocalDateTime startOfToday() {
		LocalDate today = LocalDate.now(KOREA);
		return ZonedDateTime.of(today.atStartOfDay(), KOREA).withZoneSameInstant(ZoneId.systemDefault())
			.toLocalDateTime();
	}

	/** 신청한 결과 */
	public record Applied(GuildJoinRequestDto request, GuildNotice notice) {
	}

	/** 대기 신청 수 */
	public record PendingCount(Long guildId, long pendingCount, List<Long> managerUserIds) {
	}
}
