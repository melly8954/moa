package com.moa.api.controller.v1.guild.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "길드 채널에 메시지 보내기 (specs/024-guild FR-014)")
public record GuildMessageCreateRequest(
	@Schema(description = "내용 1~1000자. 글자만") @NotBlank @Size(min = 1, max = 1000) String content) {
}
