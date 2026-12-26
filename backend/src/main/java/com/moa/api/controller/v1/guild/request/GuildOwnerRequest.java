package com.moa.api.controller.v1.guild.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "길드장 넘기기 (specs/024-guild US5-AC5)")
public record GuildOwnerRequest(@Schema(description = "새 길드장 회원 ID") @NotNull Long userId) {
}
