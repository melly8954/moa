package com.moa.api.application.v1.guild;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.moa.api.application.v1.notification.NotificationApplication;
import com.moa.api.dto.guild.GuildView;
import com.moa.api.dto.notification.NotificationType;
import com.moa.api.service.guild.GuildInvitationService;
import com.moa.api.service.guild.GuildMemberService;
import com.moa.api.service.user.MemberActivityPolicy;
import com.moa.api.service.user.UserService;

import lombok.RequiredArgsConstructor;

/**
 * 길드 초대와 수락 (specs/024-guild US4). 회원 찾기는 파티와 같은 GET /api/v1/members/search를 쓴다 (research.md R5).
 */
@Component
@RequiredArgsConstructor
public class GuildInvitationApplication {

	private final GuildInvitationService guildInvitationService;
	private final GuildApplication guildApplication;
	private final MemberActivityPolicy memberActivityPolicy;
	private final UserService userService;
	private final NotificationApplication notificationApplication;

	/** 길드장·운영진이 회원을 초대한다. 받은 회원에게 알린다 (US4-AC1) */
	@Transactional
	public Long invite(Long inviterId, Long guildId, Long inviteeId) {
		memberActivityPolicy.requireInvitableMember(inviteeId);
		GuildInvitationService.Invited invited = guildInvitationService.invite(guildId, inviterId, inviteeId);
		String inviterName = userService.displayNames(List.of(inviterId)).get(inviterId);
		notificationApplication.notify(inviteeId, NotificationType.GUILD_INVITED,
			inviterName + "님이 「" + invited.notice().guildName() + "」 길드에 초대했습니다",
			GuildApplication.MY_GUILDS_LINK);
		return invited.invitationId();
	}

	/** 받은 초대를 수락한다. 참가 방식과 상관없이 바로 길드원이 된다 (US4-AC2, AC6) */
	@Transactional
	public GuildView accept(Long userId, Long invitationId) {
		guildApplication.requireAllowed(userId);
		Long guildId = guildInvitationService.accept(invitationId, userId);
		guildApplication.admit(guildId, userId, GuildMemberService.Via.INVITE);
		return guildApplication.get(guildId, userId);
	}

	/** 받은 초대를 거절한다. 초대한 쪽에 알리지 않는다 (US4-AC3) */
	@Transactional
	public void decline(Long userId, Long invitationId) {
		guildInvitationService.decline(invitationId, userId);
	}
}
