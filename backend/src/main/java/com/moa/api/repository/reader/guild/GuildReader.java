package com.moa.api.repository.reader.guild;

import static com.moa.api.entity.guild.QGuild.guild;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.moa.api.dto.guild.GuildInvitationStatus;
import com.moa.api.dto.guild.GuildJoinPolicy;
import com.moa.api.dto.guild.GuildRequestStatus;
import com.moa.api.dto.guild.GuildRole;
import com.moa.api.entity.guild.Guild;
import com.moa.api.entity.guild.GuildChannel;
import com.moa.api.entity.guild.GuildInvitation;
import com.moa.api.entity.guild.GuildJoinRequest;
import com.moa.api.entity.guild.GuildMember;
import com.moa.api.entity.guild.GuildMessage;
import com.moa.api.repository.jpa.guild.GuildBanRepository;
import com.moa.api.repository.jpa.guild.GuildChannelRepository;
import com.moa.api.repository.jpa.guild.GuildInvitationRepository;
import com.moa.api.repository.jpa.guild.GuildJoinRequestRepository;
import com.moa.api.repository.jpa.guild.GuildMemberRepository;
import com.moa.api.repository.jpa.guild.GuildMessageRepository;
import com.moa.api.repository.jpa.guild.GuildRepository;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.jpa.impl.JPAQueryFactory;

import lombok.RequiredArgsConstructor;

/**
 * 길드 조회 (specs/024-guild). 해산한 길드와 지운 채널은 엔터티의 @SQLRestriction으로 빠진다.
 */
@Component
@RequiredArgsConstructor
public class GuildReader {

	private final JPAQueryFactory queryFactory;
	private final GuildRepository guildRepository;
	private final GuildMemberRepository memberRepository;
	private final GuildJoinRequestRepository joinRequestRepository;
	private final GuildInvitationRepository invitationRepository;
	private final GuildBanRepository banRepository;
	private final GuildChannelRepository channelRepository;
	private final GuildMessageRepository messageRepository;

	public Optional<Guild> find(Long id) {
		return guildRepository.findById(id);
	}

	/** 비관적 락 (research.md R2) */
	public Optional<Guild> findForUpdate(Long id) {
		return guildRepository.findForUpdateById(id);
	}

	public List<Guild> findAll(Collection<Long> ids) {
		return ids.isEmpty() ? List.of() : guildRepository.findByIdIn(ids);
	}

	public boolean existsByNameKey(String nameKey) {
		return guildRepository.existsByNameKey(nameKey);
	}

	/**
	 * 길드 찾기 (FR-019). 공개·승인 길드만 길드원 많은 순, 같으면 최근 만든 순이다.
	 *
	 * @param nameKey 이름 비교 키의 일부. 없으면 모두
	 * @param gameCode 없으면 모든 게임
	 */
	public Page<Guild> search(String nameKey, String gameCode, Pageable pageable) {
		BooleanBuilder where = new BooleanBuilder(guild.joinPolicy.in(GuildJoinPolicy.OPEN, GuildJoinPolicy.APPROVAL));
		if (nameKey != null) {
			where.and(guild.nameKey.contains(nameKey));
		}
		if (gameCode != null) {
			where.and(guild.gameCode.eq(gameCode));
		}
		List<Guild> content = queryFactory.selectFrom(guild)
			.where(where)
			.orderBy(guild.memberCount.desc(), guild.id.desc())
			.offset(pageable.getOffset())
			.limit(pageable.getPageSize())
			.fetch();
		Long total = queryFactory.select(guild.count()).from(guild).where(where).fetchOne();
		return new PageImpl<>(content, pageable, total == null ? 0 : total);
	}

	/** 들어온 순서 (길드장을 잇는 순서, FR-021) */
	public List<GuildMember> findMembers(Long guildId) {
		return memberRepository.findByGuildIdOrderByJoinedAtAscIdAsc(guildId);
	}

	public Optional<GuildMember> findMember(Long guildId, Long userId) {
		return memberRepository.findByGuildIdAndUserId(guildId, userId);
	}

	public boolean isMember(Long guildId, Long userId) {
		return memberRepository.existsByGuildIdAndUserId(guildId, userId);
	}

	/** 이 회원이 속한 길드들 (들어온 순) */
	public List<GuildMember> findMembershipsOf(Long userId) {
		return memberRepository.findByUserIdOrderByJoinedAtAscIdAsc(userId);
	}

	public long countMembershipsOf(Long userId) {
		return memberRepository.countByUserId(userId);
	}

	/** 길드장과 운영진 */
	public List<Long> findManagerUserIds(Long guildId) {
		return memberRepository.findByGuildIdAndRoleIn(guildId, List.of(GuildRole.OWNER, GuildRole.MANAGER))
			.stream()
			.map(GuildMember::getUserId)
			.toList();
	}

	public boolean isBanned(Long guildId, Long userId) {
		return banRepository.existsByGuildIdAndUserId(guildId, userId);
	}

	public List<GuildJoinRequest> findPendingRequests(Long guildId) {
		return joinRequestRepository.findByGuildIdAndStatusOrderByIdAsc(guildId, GuildRequestStatus.PENDING);
	}

	public long countPendingRequests(Long guildId) {
		return joinRequestRepository.countByGuildIdAndStatus(guildId, GuildRequestStatus.PENDING);
	}

	public List<GuildJoinRequest> findPendingRequestsOf(Long userId) {
		return joinRequestRepository.findByUserIdAndStatusOrderByIdAsc(userId, GuildRequestStatus.PENDING);
	}

	public Optional<GuildJoinRequest> findPendingRequest(Long guildId, Long userId) {
		return joinRequestRepository.findByGuildIdAndUserIdAndStatus(guildId, userId, GuildRequestStatus.PENDING);
	}

	public Optional<GuildJoinRequest> findRequest(Long guildId, Long requestId) {
		return joinRequestRepository.findByIdAndGuildId(requestId, guildId);
	}

	/** from 이후에 거절된 신청이 있는지 (거절한 날 다시 신청 막기, FR-008) */
	public boolean wasRejectedSince(Long guildId, Long userId, LocalDateTime from) {
		return joinRequestRepository.existsByGuildIdAndUserIdAndStatusAndDecidedAtGreaterThanEqual(guildId, userId,
			GuildRequestStatus.REJECTED, from);
	}

	/** 이 회원이 그 시각 뒤에 이 길드의 초대를 거절했는지 (US4-AC9) */
	public boolean hasDeclinedInvitationSince(Long guildId, Long inviteeUserId, LocalDateTime since) {
		return invitationRepository.existsByGuildIdAndInviteeUserIdAndStatusAndDecidedAtAfter(guildId, inviteeUserId,
			GuildInvitationStatus.DECLINED, since);
	}

	/** 이 회원이 그 시각 뒤에 이 길드(모든 채널)에 보낸 메시지 수 (US3-AC8) */
	public long countMessagesSentSince(Long guildId, Long senderUserId, LocalDateTime since) {
		return messageRepository.countByGuildIdAndSenderUserIdAndCreatedAtAfter(guildId, senderUserId, since);
	}

	public Optional<GuildInvitation> findInvitation(Long invitationId) {
		return invitationRepository.findById(invitationId);
	}

	/** 받은 초대 중 대기 중이고 만료되지 않은 것 (받은 순) */
	public List<GuildInvitation> findUsableInvitationsOf(Long userId, LocalDateTime now) {
		return invitationRepository.findByInviteeUserIdAndStatusAndExpiresAtAfterOrderByIdAsc(userId,
			GuildInvitationStatus.PENDING, now);
	}

	public List<GuildInvitation> findPendingInvitationsOf(Long userId) {
		return invitationRepository.findByInviteeUserIdAndStatus(userId, GuildInvitationStatus.PENDING);
	}

	public Optional<GuildInvitation> findPendingInvitation(Long guildId, Long userId) {
		return invitationRepository.findByGuildIdAndInviteeUserIdAndStatus(guildId, userId,
			GuildInvitationStatus.PENDING);
	}

	/** 살아 있는 채널을 순서대로 */
	public List<GuildChannel> findChannels(Long guildId) {
		return channelRepository.findByGuildIdOrderBySortOrderAscIdAsc(guildId);
	}

	public Optional<GuildChannel> findChannel(Long guildId, Long channelId) {
		return channelRepository.findByIdAndGuildId(channelId, guildId);
	}

	public boolean existsChannelName(Long guildId, String nameKey) {
		return channelRepository.existsByGuildIdAndNameKey(guildId, nameKey);
	}

	/** 마지막 메시지들 또는 before 앞의 것. 오래된 것부터 돌려준다 */
	public List<GuildMessage> findMessagesBefore(Long channelId, Long before, int limit) {
		PageRequest page = PageRequest.of(0, limit);
		List<GuildMessage> found = before == null
			? messageRepository.findByChannelIdOrderByIdDesc(channelId, page)
			: messageRepository.findByChannelIdAndIdLessThanOrderByIdDesc(channelId, before, page);
		return found.reversed();
	}

	public List<GuildMessage> findMessagesAfter(Long channelId, Long after, int limit) {
		return messageRepository.findByChannelIdAndIdGreaterThanOrderByIdAsc(channelId, after,
			PageRequest.of(0, limit));
	}

	public List<Long> findWithdrawnUserIdsWithLeftovers() {
		return memberRepository.findWithdrawnUserIdsWithLeftovers();
	}
}
