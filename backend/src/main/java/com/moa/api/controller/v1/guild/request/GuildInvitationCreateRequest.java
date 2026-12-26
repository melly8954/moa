package com.moa.api.controller.v1.guild.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "길드 초대 (specs/024-guild FR-012)")
public record GuildInvitationCreateRequest(@Schema(description = "초대할 회원 ID (회원 찾기에서 고름)") @NotNull Long userId) {
}
