package com.moa.api.controller.v1.guild.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "보낸 길드 초대")
public record GuildInvitationCreatedResponse(@Schema(description = "초대 ID") Long invitationId) {
}
