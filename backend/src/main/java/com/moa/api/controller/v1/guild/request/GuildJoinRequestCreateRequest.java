package com.moa.api.controller.v1.guild.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "길드 가입 신청 (specs/024-guild FR-008)")
public record GuildJoinRequestCreateRequest(@Schema(description = "한마디 0~200자") @Size(max = 200) String message) {
}
