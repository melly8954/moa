package com.moa.api.controller.v1.guild.request;

import com.moa.api.dto.guild.GuildRole;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "길드원 역할 바꾸기 (specs/024-guild US5-AC3)")
public record GuildRoleRequest(@Schema(description = "MANAGER 또는 MEMBER. 길드장은 넘기기로 바꾼다") @NotNull GuildRole role) {
}
