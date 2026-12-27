package com.moa.api.dto.guild;

import java.time.LocalDateTime;
import java.util.List;

/** 이름을 붙인 길드 화면 (contracts/guild-api.md GuildDetail) */
public record GuildView(GuildDto guild, GuildUser owner, List<Member> members, List<GuildChannelDto> channels,
	GuildRelation relation, Long joinRequestId, Integer pendingRequestCount) {

	/** 길드원 */
	public record Member(GuildUser user, GuildRole role, LocalDateTime joinedAt) {
	}
}
