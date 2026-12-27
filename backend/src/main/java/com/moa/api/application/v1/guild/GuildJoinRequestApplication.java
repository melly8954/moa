package com.moa.api.application.v1.guild;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.moa.api.application.v1.notification.NotificationApplication;
import com.moa.api.dto.guild.GuildJoinRequestDto;
import com.moa.api.dto.guild.GuildJoinRequestView;
import com.moa.api.dto.guild.GuildNotice;
import com.moa.api.dto.guild.GuildUser;
import com.moa.api.dto.guild.GuildView;
import com.moa.api.dto.notification.NotificationType;
import com.moa.api.service.guild.GuildJoinRequestService;
import com.moa.api.service.guild.GuildMemberService;
import com.moa.api.service.user.UserService;

import lombok.RequiredArgsConstructor;

/**
 * 승인 길드의 가입 신청 (specs/024-guild US2-AC4, US5-AC1·AC2).
 */
@Component
@RequiredArgsConstructor
public class GuildJoinRequestApplication {

	private final GuildJoinRequestService guildJoinRequestService;
	private final GuildApplication guildApplication;
	private final UserService userService;
	private final NotificationApplication notificationApplication;

	/** 가입을 신청한다. 길드장·운영진에게 알린다 (US2-AC4) */
	@Transactional
	public Long apply(Long userId, Long guildId, String message) {
		guildApplication.requireAllowed(userId);
		GuildJoinRequestService.Applied applied = guildJoinRequestService.apply(guildId, userId, message);
		GuildNotice notice = applied.notice();
		String name = userService.displayNames(List.of(userId)).get(userId);
		String title = name + "님이 「" + notice.guildName() + "」 길드에 가입을 신청했습니다";
		notice.managerUserIds().forEach(managerId -> notificationApplication.notify(managerId,
			NotificationType.GUILD_APPLIED, title, GuildApplication.guildLink(guildId)));
		guildApplication.publishJoinRequestsChanged(guildId);
		return applied.request().id();
	}

	/** 대기 신청 목록 (US5-AC1) */
	@Transactional(readOnly = true)
	public List<GuildJoinRequestView> getPending(Long userId, Long guildId) {
		List<GuildJoinRequestDto> requests = guildJoinRequestService.getPending(guildId, userId);
		Map<Long, String> names = userService.displayNames(
			requests.stream().map(GuildJoinRequestDto::userId).distinct().toList());
		return requests.stream()
			.map(request -> new GuildJoinRequestView(request, new GuildUser(request.userId(),
				names.get(request.userId()))))
			.toList();
	}

	/** 신청을 받는다 (US5-AC2) */
	@Transactional
	public GuildView approve(Long actorId, Long guildId, Long requestId) {
		Long applicantId = guildJoinRequestService.approve(guildId, requestId, actorId);
		guildApplication.admit(guildId, applicantId, GuildMemberService.Via.APPROVAL);
		GuildView view = guildApplication.get(guildId, actorId);
		notificationApplication.notify(applicantId, NotificationType.GUILD_APPROVED,
			"「" + view.guild().name() + "」 길드 가입이 승인되었습니다", GuildApplication.guildLink(guildId));
		return view;
	}

	/** 신청을 거절한다 (US5-AC2) */
	@Transactional
	public void reject(Long actorId, Long guildId, Long requestId) {
		GuildNotice notice = guildJoinRequestService.reject(guildId, requestId, actorId);
		notificationApplication.notify(notice.userId(), NotificationType.GUILD_REJECTED,
			"「" + notice.guildName() + "」 길드 가입 신청이 받아들여지지 않았습니다", GuildApplication.GUILDS_LINK);
		guildApplication.publishJoinRequestsChanged(guildId);
	}

	/** 내 대기 신청을 취소한다. 알림은 보내지 않는다 */
	@Transactional
	public void cancelMine(Long userId, Long guildId) {
		guildJoinRequestService.cancelMine(guildId, userId);
		guildApplication.publishJoinRequestsChanged(guildId);
	}
}
