package com.moa.api.controller.v1.guild.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "채널 만들기·이름 바꾸기 (specs/024-guild FR-013)")
public record GuildChannelRequest(@Schema(description = "이름 1~20자") @NotBlank @Size(min = 1, max = 20) String name) {
}
