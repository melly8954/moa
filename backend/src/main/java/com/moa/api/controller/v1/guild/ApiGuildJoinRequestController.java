package com.moa.api.controller.v1.guild;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.guild.GuildJoinRequestApplication;
import com.moa.api.controller.v1.guild.request.GuildJoinRequestCreateRequest;
import com.moa.api.controller.v1.guild.response.GuildDetailResponse;
import com.moa.api.controller.v1.guild.response.GuildJoinRequestCreatedResponse;
import com.moa.api.controller.v1.guild.response.GuildJoinRequestResponse;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.CurrentUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * 승인 길드의 가입 신청 (specs/024-guild US2-AC4, US5-AC1·AC2).
 */
@Tag(name = "길드 가입 신청 API")
@RestController
@RequestMapping("/api/v1/guilds/{id}/join-requests")
@RequiredArgsConstructor
public class ApiGuildJoinRequestController {

	private final GuildJoinRequestApplication guildJoinRequestApplication;

	@Operation(summary = "가입 신청",
		description = "승인 길드만. 공개 길드 B606, 초대 전용 R001, 참가 제한 B605, 이미 길드원 B604, 정원 B602, 대기 신청 B607, 거절된 날 B608")
	@PostMapping
	public ResponseEntity<GuildJoinRequestCreatedResponse> apply(@CurrentUser AuthPrincipal user,
		@PathVariable Long id, @Valid @RequestBody GuildJoinRequestCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(new GuildJoinRequestCreatedResponse(
			guildJoinRequestApplication.apply(user.userId(), id, request.message())));
	}

	@Operation(summary = "신청 목록", description = "길드장·운영진만(A602). 대기 신청을 신청순으로")
	@GetMapping
	public ResponseEntity<List<GuildJoinRequestResponse>> list(@CurrentUser AuthPrincipal user,
		@PathVariable Long id) {
		return ResponseEntity.ok(guildJoinRequestApplication.getPending(user.userId(), id).stream()
			.map(GuildJoinRequestResponse::from)
			.toList());
	}

	@Operation(summary = "신청 받기", description = "길드장·운영진만(A602). 대기 신청이 아니면 R001. 정원 B602, 신청자가 길드 5개 B603")
	@PostMapping("/{requestId}/approve")
	public ResponseEntity<GuildDetailResponse> approve(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@PathVariable Long requestId) {
		return ResponseEntity.ok(GuildDetailResponse.from(
			guildJoinRequestApplication.approve(user.userId(), id, requestId)));
	}

	@Operation(summary = "신청 거절", description = "길드장·운영진만(A602). 대기 신청이 아니면 R001. 그 회원은 다음 날부터 다시 신청할 수 있다")
	@PostMapping("/{requestId}/reject")
	public ResponseEntity<Void> reject(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@PathVariable Long requestId) {
		guildJoinRequestApplication.reject(user.userId(), id, requestId);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "내 신청 취소", description = "대기 신청이 없으면 R001")
	@DeleteMapping("/me")
	public ResponseEntity<Void> cancel(@CurrentUser AuthPrincipal user, @PathVariable Long id) {
		guildJoinRequestApplication.cancelMine(user.userId(), id);
		return ResponseEntity.noContent().build();
	}
}
