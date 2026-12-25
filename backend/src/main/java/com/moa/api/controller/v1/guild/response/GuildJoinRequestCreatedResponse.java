package com.moa.api.controller.v1.guild.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "만든 가입 신청")
public record GuildJoinRequestCreatedResponse(@Schema(description = "신청 ID") Long joinRequestId) {
}
