package com.moa.api.controller.v1.guild;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.guild.GuildInvitationApplication;
import com.moa.api.controller.v1.guild.request.GuildInvitationCreateRequest;
import com.moa.api.controller.v1.guild.response.GuildDetailResponse;
import com.moa.api.controller.v1.guild.response.GuildInvitationCreatedResponse;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.CurrentUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * 길드 초대와 수락 (specs/024-guild US4). 받은 초대 목록은 내 길드(GET /guilds/me)에 있다.
 */
@Tag(name = "길드 초대 API")
@RestController
@RequestMapping("/api/v1/guilds")
@RequiredArgsConstructor
public class ApiGuildInvitationController {

	private final GuildInvitationApplication guildInvitationApplication;

	@Operation(summary = "회원 초대",
		description = "길드장·운영진만(A602). 없거나 탈퇴했거나 관리자 계정이면 R001, 이미 길드원이거나 대기 초대가 있으면 B610, "
			+ "24시간 안에 거절당함 B618")
	@PostMapping("/{id}/invitations")
	public ResponseEntity<GuildInvitationCreatedResponse> invite(@CurrentUser AuthPrincipal user,
		@PathVariable Long id, @Valid @RequestBody GuildInvitationCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(new GuildInvitationCreatedResponse(
			guildInvitationApplication.invite(user.userId(), id, request.userId())));
	}

	@Operation(summary = "초대 수락",
		description = "참가 방식과 상관없이 바로 길드원이 된다. 없거나 남의 초대 R001, 끝났거나 만료됐거나 해산한 길드 B609, 정원 B602, 길드 5개 B603")
	@PostMapping("/invitations/{invitationId}/accept")
	public ResponseEntity<GuildDetailResponse> accept(@CurrentUser AuthPrincipal user,
		@PathVariable Long invitationId) {
		return ResponseEntity.ok(GuildDetailResponse.from(guildInvitationApplication.accept(user.userId(),
			invitationId)));
	}

	@Operation(summary = "초대 거절", description = "초대한 쪽에 알리지 않는다. 없거나 남의 초대 R001, 끝난 초대 B609")
	@PostMapping("/invitations/{invitationId}/decline")
	public ResponseEntity<Void> decline(@CurrentUser AuthPrincipal user, @PathVariable Long invitationId) {
		guildInvitationApplication.decline(user.userId(), invitationId);
		return ResponseEntity.noContent().build();
	}
}
