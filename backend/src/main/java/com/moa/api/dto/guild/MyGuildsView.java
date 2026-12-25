package com.moa.api.dto.guild;

import java.util.List;

/** 이름을 붙인 내 길드 */
public record MyGuildsView(List<GuildSummaryView> guilds, List<MyGuildsSnapshot.Request> joinRequests,
	List<Invitation> invitations) {

	/** 받은 초대와 초대한 회원 */
	public record Invitation(GuildInvitationDto invitation, GuildDto guild, GuildUser inviter) {
	}
}
