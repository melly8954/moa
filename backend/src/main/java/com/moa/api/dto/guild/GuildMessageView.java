package com.moa.api.dto.guild;

import java.util.List;

/** 이름을 붙인 메시지 */
public record GuildMessageView(GuildMessageDto message, GuildUser sender, GuildUser subject) {

	/** 메시지 한 묶음 */
	public record Page(List<GuildMessageView> items, boolean hasMore) {
	}
}
