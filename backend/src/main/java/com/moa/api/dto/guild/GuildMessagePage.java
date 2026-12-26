package com.moa.api.dto.guild;

import java.util.List;

/** 메시지 한 묶음. 오래된 것부터다 */
public record GuildMessagePage(List<GuildMessageDto> items, boolean hasMore) {
}
