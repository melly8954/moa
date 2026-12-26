package com.moa.api.controller.v1.guild.response;

import java.time.OffsetDateTime;

import com.moa.api.dto.guild.GuildMessageDto;
import com.moa.api.dto.guild.GuildMessageType;
import com.moa.api.dto.guild.GuildMessageView;
import com.moa.api.dto.guild.GuildSystemEvent;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

/** 채널 메시지. 안내 문구는 화면이 systemEvent와 subject로 만든다 */
@Schema(description = "길드 메시지")
public record GuildMessageResponse(
	@Schema(description = "메시지 ID (커서)") Long id,
	@Schema(description = "채널 ID") Long channelId,
	@Schema(description = "종류") GuildMessageType type,
	@Schema(description = "보낸 회원. SYSTEM이면 null") GuildUserResponse sender,
	@Schema(description = "내용. SYSTEM이면 null") String content,
	@Schema(description = "안내 종류. CHAT이면 null") GuildSystemEvent systemEvent,
	@Schema(description = "안내의 대상 회원. CHAT이면 null") GuildUserResponse subject,
	@Schema(description = "보낸 시각") OffsetDateTime sentAt) {

	public static GuildMessageResponse from(GuildMessageView view) {
		GuildMessageDto message = view.message();
		return new GuildMessageResponse(message.id(), message.channelId(), message.type(),
			GuildUserResponse.from(view.sender()), message.content(), message.systemEvent(),
			GuildUserResponse.from(view.subject()), ApiTimes.of(message.sentAt()));
	}
}
