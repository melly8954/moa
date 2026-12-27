package com.moa.api.dto.guild;

/** 이름을 붙인 가입 신청 */
public record GuildJoinRequestView(GuildJoinRequestDto request, GuildUser user) {
}
