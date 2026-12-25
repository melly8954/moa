package com.moa.api.dto.guild;

import java.util.List;

/**
 * 길드 화면에 필요한 값 (contracts/guild-api.md GuildDetail). 이름은 Application이 붙인다.
 *
 * @param channels 길드원에게만 싣는다 (아니면 빈 목록)
 * @param joinRequestId 대기 신청이 있으면 그 ID
 * @param pendingRequestCount 길드장·운영진에게만, 아니면 null
 */
public record GuildSnapshot(GuildDto guild, List<GuildMemberDto> members, List<GuildChannelDto> channels,
	GuildRelation relation, Long joinRequestId, Integer pendingRequestCount) {
}
