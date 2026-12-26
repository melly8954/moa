package com.moa.api.dto.guild;

/** 길드 찾기·내 길드의 한 칸 */
public record GuildSummaryView(GuildDto guild, GuildUser owner, GuildRole myRole) {
}
