package com.moa.api.dto.guild;

import java.time.LocalDateTime;
import java.util.List;

/** 내 길드 (US7-AC1). 속한 길드, 대기 신청, 받은 초대 */
public record MyGuildsSnapshot(List<Membership> guilds, List<Request> joinRequests, List<Invitation> invitations) {

	/** 속한 길드와 내 역할 */
	public record Membership(GuildDto guild, GuildRole myRole) {
	}

	/** 대기 신청 */
	public record Request(Long joinRequestId, GuildDto guild, LocalDateTime appliedAt) {
	}

	/** 받은 초대 */
	public record Invitation(GuildInvitationDto invitation, GuildDto guild) {
	}
}
