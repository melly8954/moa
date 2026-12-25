package com.moa.api.dto.guild;

import java.util.List;

/**
 * 길드원이 바뀐 결과. Application이 커밋 뒤 실시간 이벤트와 알림을 보낸다.
 *
 * @param guildName 알림 제목에 쓴다
 * @param messages 남긴 안내 (앞에서부터 보낸다)
 * @param newOwnerUserId 길드장이 바뀌었으면 새 길드장, 아니면 null
 * @param disbanded 길드가 해산했는지 (혼자 남은 길드장이 나감)
 */
public record GuildChange(Long guildId, String guildName, List<GuildMessageDto> messages, Long newOwnerUserId,
	boolean disbanded) {
}
