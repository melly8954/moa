package com.moa.api.controller.v1.guild.response;

import java.util.List;

import com.moa.api.dto.guild.GuildMessageView;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "길드 메시지 한 묶음")
public record GuildMessagePageResponse(
	@Schema(description = "메시지. 오래된 것부터") List<GuildMessageResponse> items,
	@Schema(description = "더 있는지 (before 쪽이면 더 오래된 것, after 쪽이면 더 새로운 것)") boolean hasMore) {

	public static GuildMessagePageResponse from(GuildMessageView.Page page) {
		return new GuildMessagePageResponse(page.items().stream().map(GuildMessageResponse::from).toList(),
			page.hasMore());
	}
}
