package com.moa.api.controller.v1.guild;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.guild.GuildChannelApplication;
import com.moa.api.controller.v1.guild.request.GuildChannelRequest;
import com.moa.api.controller.v1.guild.request.GuildMessageCreateRequest;
import com.moa.api.controller.v1.guild.response.GuildChannelResponse;
import com.moa.api.controller.v1.guild.response.GuildMessagePageResponse;
import com.moa.api.controller.v1.guild.response.GuildMessageResponse;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.CurrentUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/**
 * 길드 채널과 채팅 (specs/024-guild US3, US6-AC2~AC4). 받기는 STOMP /topic/guilds/{id}다 (contracts/guild-realtime.md).
 */
@Tag(name = "길드 채널 API")
@RestController
@RequestMapping("/api/v1/guilds/{id}/channels")
@RequiredArgsConstructor
public class ApiGuildChannelController {

	private final GuildChannelApplication guildChannelApplication;

	@Operation(summary = "채널 만들기", description = "길드장·운영진만(A602). 20개 B612, 이름 겹침 B613")
	@PostMapping
	public ResponseEntity<GuildChannelResponse> create(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@Valid @RequestBody GuildChannelRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(GuildChannelResponse.from(
			guildChannelApplication.create(user.userId(), id, request.name())));
	}

	@Operation(summary = "채널 이름 바꾸기", description = "길드장·운영진만(A602). 없는 채널 R001, 이름 겹침 B613")
	@PutMapping("/{channelId}")
	public ResponseEntity<GuildChannelResponse> rename(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@PathVariable Long channelId, @Valid @RequestBody GuildChannelRequest request) {
		return ResponseEntity.ok(GuildChannelResponse.from(
			guildChannelApplication.rename(user.userId(), id, channelId, request.name())));
	}

	@Operation(summary = "채널 지우기", description = "길드장·운영진만(A602). 없는 채널 R001, 마지막 채널 B614")
	@DeleteMapping("/{channelId}")
	public ResponseEntity<Void> delete(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@PathVariable Long channelId) {
		guildChannelApplication.delete(user.userId(), id, channelId);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "메시지 목록",
		description = "오래된 것부터. before가 있으면 그 앞, after가 있으면 그 뒤(다시 연결된 뒤), 둘 다 없으면 마지막 size개. "
			+ "길드원이 아니면 A603, 지운 채널 R001")
	@GetMapping("/{channelId}/messages")
	public ResponseEntity<GuildMessagePageResponse> getPage(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@PathVariable Long channelId,
		@RequestParam(required = false) Long before,
		@RequestParam(required = false) Long after,
		@RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
		return ResponseEntity.ok(GuildMessagePageResponse.from(
			guildChannelApplication.getPage(user.userId(), id, channelId, before, after, size)));
	}

	@Operation(summary = "메시지 보내기",
		description = "1~1000자. 커밋 뒤 길드 주소로 보낸다. 길드원이 아니면 A603, 지운 채널 R001, "
			+ "한 길드에 5초에 5개를 넘으면 B617")
	@PostMapping("/{channelId}/messages")
	public ResponseEntity<GuildMessageResponse> send(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@PathVariable Long channelId, @Valid @RequestBody GuildMessageCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(GuildMessageResponse.from(
			guildChannelApplication.send(user.userId(), id, channelId, request.content())));
	}
}
