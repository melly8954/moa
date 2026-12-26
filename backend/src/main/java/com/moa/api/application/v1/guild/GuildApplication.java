package com.moa.api.application.v1.guild;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.moa.api.application.v1.notification.NotificationApplication;
import com.moa.api.dto.code.CodeDto;
import com.moa.api.dto.guild.GuildChange;
import com.moa.api.dto.guild.GuildDisbandResult;
import com.moa.api.dto.guild.GuildDto;
import com.moa.api.dto.guild.GuildForm;
import com.moa.api.dto.guild.GuildMessageDto;
import com.moa.api.dto.guild.GuildRole;
import com.moa.api.dto.guild.GuildSnapshot;
import com.moa.api.dto.guild.GuildSummaryView;
import com.moa.api.dto.guild.GuildUser;
import com.moa.api.dto.guild.GuildView;
import com.moa.api.dto.guild.MyGuildsSnapshot;
import com.moa.api.dto.guild.MyGuildsView;
import com.moa.api.dto.notification.NotificationType;
import com.moa.api.service.code.CodeService;
import com.moa.api.service.guild.GuildInvitationService;
import com.moa.api.service.guild.GuildJoinRequestService;
import com.moa.api.service.guild.GuildMemberService;
import com.moa.api.service.guild.GuildService;
import com.moa.api.service.user.MemberActivityPolicy;
import com.moa.api.service.user.UserService;

import lombok.RequiredArgsConstructor;

/**
 * 길드와 길드원 (specs/024-guild). 트랜잭션, 관리자 계정 막기, 게임 목록 읽기, 표시 이름 붙이기, 실시간 이벤트, 개인 알림을 맡는다.
 * 길드 규칙은 Service에 있다. 신청은 GuildJoinRequestApplication, 초대는 GuildInvitationApplication,
 * 채널과 채팅은 GuildChannelApplication이다.
 */
@Component
@RequiredArgsConstructor
public class GuildApplication {

	static final String GUILDS_LINK = "/guilds";
	static final String MY_GUILDS_LINK = "/my-guilds";
	private static final String GAME_GROUP = "GAME";

	private final GuildService guildService;
	private final GuildMemberService guildMemberService;
	private final GuildJoinRequestService guildJoinRequestService;
	private final GuildInvitationService guildInvitationService;
	private final CodeService codeService;
	private final UserService userService;
	private final MemberActivityPolicy memberActivityPolicy;
	private final NotificationApplication notificationApplication;
	private final ApplicationEventPublisher eventPublisher;

	/** 구독 검사에서 쓴다 (controller/ws/guild) */
	@Transactional(readOnly = true)
	public boolean isMember(Long guildId, Long userId) {
		return guildMemberService.isMember(guildId, userId);
	}

	/**
	 * 길드 화면 (US2-AC7, AC8).
	 *
	 * @param viewerUserId 로그인하지 않았으면 null
	 */
	@Transactional(readOnly = true)
	public GuildView get(Long guildId, Long viewerUserId) {
		return view(guildService.getSnapshot(guildId, viewerUserId));
	}

	/** 길드 찾기 (US2-AC1, AC2) */
	@Transactional(readOnly = true)
	public Page<GuildSummaryView> search(String name, String gameCode, Pageable pageable) {
		Page<GuildDto> page = guildService.search(name, gameCode, pageable);
		Map<Long, String> names = userService.displayNames(
			page.getContent().stream().map(GuildDto::ownerUserId).collect(Collectors.toSet()));
		return page.map(guild -> summary(guild, names, null));
	}

	/** 길드를 만든다 (US1) */
	@Transactional
	public GuildView create(Long userId, GuildForm form) {
		requireAllowed(userId);
		GuildDto guild = guildService.create(userId, form, games());
		return get(guild.id(), userId);
	}

	/** 길드장이 정보를 고친다 (US6-AC1) */
	@Transactional
	public GuildView modify(Long userId, Long guildId, GuildForm form) {
		if (guildService.modify(guildId, userId, form, games())) {
			publishJoinRequestsChanged(guildId);
		}
		GuildView view = view(guildService.getSnapshotForMembers(guildId));
		eventPublisher.publishEvent(
			GuildRealtimeEvent.toGuild("GUILD_UPDATED", guildId, GuildPayloads.guildUpdated(view)));
		return get(guildId, userId);
	}

	/** 길드장이 해산한다 (US6-AC5) */
	@Transactional
	public void disband(Long userId, Long guildId) {
		publishDisbanded(guildId, guildService.disband(guildId, userId));
	}

	/** 내 길드 (US7-AC1, US4-AC1) */
	@Transactional(readOnly = true)
	public MyGuildsView myGuilds(Long userId) {
		requireAllowed(userId);
		MyGuildsSnapshot mine = guildService.getMine(userId);
		Set<Long> userIds = new LinkedHashSet<>();
		mine.guilds().forEach(item -> userIds.add(item.guild().ownerUserId()));
		mine.invitations().forEach(item -> userIds.add(item.invitation().inviterUserId()));
		Map<Long, String> names = userService.displayNames(userIds);
		return new MyGuildsView(
			mine.guilds().stream().map(item -> summary(item.guild(), names, item.myRole())).toList(),
			mine.joinRequests(),
			mine.invitations().stream()
				.map(item -> new MyGuildsView.Invitation(item.invitation(), item.guild(),
					user(item.invitation().inviterUserId(), names)))
				.toList());
	}

	/** 공개 길드에 가입한다 (US2-AC3) */
	@Transactional
	public GuildView join(Long userId, Long guildId) {
		requireAllowed(userId);
		admit(guildId, userId, GuildMemberService.Via.OPEN);
		return get(guildId, userId);
	}

	/** 길드원이 나간다 (US7-AC2~AC4) */
	@Transactional
	public void leave(Long userId, Long guildId) {
		publishLeave(guildMemberService.leave(guildId, userId), userId);
	}

	/** 길드장·운영진이 내보낸다 (US5-AC4) */
	@Transactional
	public void kick(Long actorId, Long guildId, Long targetUserId) {
		GuildChange change = guildMemberService.kick(guildId, actorId, targetUserId);
		publishChange(change);
		eventPublisher.publishEvent(GuildRealtimeEvent.toUser("KICKED", guildId, Map.of("guildId", guildId),
			targetUserId).thenUnsubscribe(List.of(targetUserId)));
		notificationApplication.notify(targetUserId, NotificationType.GUILD_KICKED,
			"「" + change.guildName() + "」 길드에서 내보내졌습니다", GUILDS_LINK);
	}

	/** 길드장이 역할을 바꾼다 (US5-AC3) */
	@Transactional
	public GuildView changeRole(Long ownerId, Long guildId, Long targetUserId, GuildRole role) {
		GuildChange change = guildMemberService.changeRole(guildId, ownerId, targetUserId, role);
		if (!change.messages().isEmpty()) {
			publishChange(change);
			String roleName = role == GuildRole.MANAGER ? "운영진으로" : "길드원으로";
			notificationApplication.notify(targetUserId, NotificationType.GUILD_ROLE_CHANGED,
				"「" + change.guildName() + "」 길드의 역할이 " + roleName + " 바뀌었습니다", guildLink(guildId));
		}
		return get(guildId, ownerId);
	}

	/** 길드장을 넘긴다 (US5-AC5) */
	@Transactional
	public GuildView transferOwner(Long ownerId, Long guildId, Long targetUserId) {
		publishChange(guildMemberService.transferOwner(guildId, ownerId, targetUserId));
		return get(guildId, ownerId);
	}

	/**
	 * 회원 탈퇴 처리 (FR-021). 속한 길드에서 모두 나가고 대기 신청과 받은 초대를 취소한다. 탈퇴 트랜잭션이 커밋된 뒤 불리므로 새 트랜잭션에서 돈다.
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void leaveByWithdrawal(Long userId) {
		for (Long guildId : guildMemberService.findGuildIdsOf(userId)) {
			publishLeave(guildMemberService.leaveByWithdrawal(guildId, userId), userId);
		}
		guildJoinRequestService.cancelAllOf(userId).forEach(this::publishJoinRequestsChanged);
		guildInvitationService.cancelAllOf(userId);
	}

	/** 탈퇴했는데 길드원 행, 대기 신청, 대기 초대가 남은 회원 (정리기가 부른다) */
	@Transactional(readOnly = true)
	public List<Long> findWithdrawalLeftovers() {
		return guildMemberService.findWithdrawnUserIdsWithLeftovers();
	}

	/**
	 * 길드원이 되는 공통 처리 (가입, 승인, 초대 수락). 부르는 쪽의 트랜잭션 안에서 돈다.
	 */
	void admit(Long guildId, Long userId, GuildMemberService.Via via) {
		GuildChange change = guildMemberService.admit(guildId, userId, via);
		publishChange(change);
		publishJoinRequestsChanged(guildId);
	}

	/**
	 * 관리자·운영자 계정이면 막는다 (FR-023).
	 *
	 * @throws com.moa.common.exception.ServiceException A604
	 */
	void requireAllowed(Long userId) {
		memberActivityPolicy.requireGuildAllowed(userId);
	}

	/** 안내 메시지와 길드원 변화, 새 길드장 알림을 보낸다 */
	void publishChange(GuildChange change) {
		change.messages().forEach(this::publishMessage);
		publishMembersChanged(change.guildId());
		if (change.newOwnerUserId() != null) {
			notificationApplication.notify(change.newOwnerUserId(), NotificationType.GUILD_OWNER_CHANGED,
				"「" + change.guildName() + "」 길드의 길드장이 되었습니다", guildLink(change.guildId()));
		}
	}

	/** 채널에 메시지를 보낸다 (MESSAGE) */
	void publishMessage(GuildMessageDto message) {
		Map<Long, String> names = userService.displayNames(GuildPayloads.userIdsOf(message));
		eventPublisher.publishEvent(GuildRealtimeEvent.toGuild("MESSAGE", message.guildId(),
			GuildPayloads.message(message, names)));
	}

	/** 길드원 목록과 길드장이 바뀌었다 (MEMBERS_CHANGED) */
	void publishMembersChanged(Long guildId) {
		GuildView view = view(guildService.getSnapshotForMembers(guildId));
		eventPublisher.publishEvent(
			GuildRealtimeEvent.toGuild("MEMBERS_CHANGED", guildId, GuildPayloads.membersChanged(view)));
	}

	/** 그 길드의 길드장·운영진에게 신청 목록이 바뀌었다고 알린다 (JOIN_REQUESTS_CHANGED) */
	void publishJoinRequestsChanged(Long guildId) {
		GuildJoinRequestService.PendingCount count = guildJoinRequestService.pendingCount(guildId);
		for (Long managerId : count.managerUserIds()) {
			eventPublisher.publishEvent(GuildRealtimeEvent.toUser("JOIN_REQUESTS_CHANGED", guildId,
				Map.of("guildId", guildId, "pendingCount", count.pendingCount()), managerId));
		}
	}

	/** 해산을 알린다. 길드장을 뺀 길드원과 대기 신청자에게 알림을 보내고 길드 구독을 끊는다 (US6-AC5) */
	void publishDisbanded(Long guildId, GuildDisbandResult result) {
		String title = "「" + result.guildName() + "」 길드가 해산되었습니다";
		result.recipients().forEach(recipient -> notificationApplication.notify(recipient,
			NotificationType.GUILD_DISBANDED, title, GUILDS_LINK));
		eventPublisher.publishEvent(GuildRealtimeEvent.toGuild("GUILD_DISBANDED", guildId, Map.of())
			.thenUnsubscribe(result.memberUserIds()));
	}

	/** 이름을 붙인 길드 화면 */
	GuildView view(GuildSnapshot snapshot) {
		Set<Long> userIds = new LinkedHashSet<>();
		userIds.add(snapshot.guild().ownerUserId());
		snapshot.members().forEach(member -> userIds.add(member.userId()));
		Map<Long, String> names = userService.displayNames(userIds);
		List<GuildView.Member> members = snapshot.members().stream()
			.map(member -> new GuildView.Member(user(member.userId(), names), member.role(), member.joinedAt()))
			.toList();
		return new GuildView(snapshot.guild(), user(snapshot.guild().ownerUserId(), names), members,
			snapshot.channels(), snapshot.relation(), snapshot.joinRequestId(), snapshot.pendingRequestCount());
	}

	static String guildLink(Long guildId) {
		return GUILDS_LINK + "/" + guildId;
	}

	private void publishLeave(GuildMemberService.Leave leave, Long userId) {
		if (leave.disband() != null) {
			publishDisbanded(leave.change().guildId(), leave.disband());
			return;
		}
		GuildChange change = leave.change();
		// 나간 회원의 길드 주소 구독은 LEFT 안내를 보낸 뒤 끊는다
		List<GuildMessageDto> messages = change.messages();
		Map<Long, String> names = userService.displayNames(GuildPayloads.userIdsOf(messages.getFirst()));
		eventPublisher.publishEvent(GuildRealtimeEvent.toGuild("MESSAGE", change.guildId(),
			GuildPayloads.message(messages.getFirst(), names)).thenUnsubscribe(List.of(userId)));
		messages.stream().skip(1).forEach(this::publishMessage);
		publishMembersChanged(change.guildId());
		if (change.newOwnerUserId() != null) {
			notificationApplication.notify(change.newOwnerUserId(), NotificationType.GUILD_OWNER_CHANGED,
				"「" + change.guildName() + "」 길드의 길드장이 되었습니다", guildLink(change.guildId()));
		}
	}

	/** 고를 수 있는 게임 (켜진 GAME 그룹의 켜진 코드). 그룹이 없거나 꺼졌으면 빈 목록 */
	private Set<String> games() {
		boolean enabled = codeService.getGroups().stream()
			.anyMatch(group -> group.groupCode().equals(GAME_GROUP) && group.enabled());
		return enabled
			? codeService.getCodes(GAME_GROUP, false).stream().map(CodeDto::code).collect(Collectors.toSet())
			: Set.of();
	}

	private static GuildSummaryView summary(GuildDto guild, Map<Long, String> names, GuildRole myRole) {
		return new GuildSummaryView(guild, user(guild.ownerUserId(), names), myRole);
	}

	private static GuildUser user(Long userId, Map<Long, String> names) {
		return userId == null ? null : new GuildUser(userId, names.get(userId));
	}
}
