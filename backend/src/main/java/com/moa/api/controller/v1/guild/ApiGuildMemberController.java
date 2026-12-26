package com.moa.api.controller.v1.guild;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.guild.GuildApplication;
import com.moa.api.controller.v1.guild.request.GuildOwnerRequest;
import com.moa.api.controller.v1.guild.request.GuildRoleRequest;
import com.moa.api.controller.v1.guild.response.GuildDetailResponse;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.CurrentUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * 길드원 (specs/024-guild US2-AC3, US5, US7). 가입, 나가기, 내보내기, 역할 바꾸기, 길드장 넘기기.
 */
@Tag(name = "길드원 API")
@RestController
@RequestMapping("/api/v1/guilds/{id}")
@RequiredArgsConstructor
public class ApiGuildMemberController {

	private final GuildApplication guildApplication;

	@Operation(summary = "가입",
		description = "공개 길드에 바로 가입한다. 승인 길드 B606, 초대 전용 R001, 참가 제한 B605, 이미 길드원 B604, 정원 B602, 길드 5개 B603")
	@PostMapping("/members")
	public ResponseEntity<GuildDetailResponse> join(@CurrentUser AuthPrincipal user, @PathVariable Long id) {
		return ResponseEntity.ok(GuildDetailResponse.from(guildApplication.join(user.userId(), id)));
	}

	@Operation(summary = "나가기", description = "길드원이 아니면 A603. 다른 길드원이 있는 길드장은 B611. 혼자 남은 길드장이 나가면 해산한다")
	@DeleteMapping("/members/me")
	public ResponseEntity<Void> leave(@CurrentUser AuthPrincipal user, @PathVariable Long id) {
		guildApplication.leave(user.userId(), id);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "내보내기", description = "길드장·운영진만(A602). 운영진이 운영진·길드장을 내보내면 A605, 자기 자신 B616")
	@DeleteMapping("/members/{userId}")
	public ResponseEntity<Void> kick(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@PathVariable Long userId) {
		guildApplication.kick(user.userId(), id, userId);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "역할 바꾸기", description = "길드장만(A601). MANAGER 또는 MEMBER. 자기 자신 B616")
	@PutMapping("/members/{userId}/role")
	public ResponseEntity<GuildDetailResponse> changeRole(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@PathVariable Long userId, @Valid @RequestBody GuildRoleRequest request) {
		return ResponseEntity.ok(GuildDetailResponse.from(guildApplication.changeRole(user.userId(), id, userId,
			request.role())));
	}

	@Operation(summary = "길드장 넘기기", description = "길드장만(A601). 넘기면 운영진이 된다. 자기 자신 B616")
	@PostMapping("/owner")
	public ResponseEntity<GuildDetailResponse> transferOwner(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@Valid @RequestBody GuildOwnerRequest request) {
		return ResponseEntity.ok(GuildDetailResponse.from(guildApplication.transferOwner(user.userId(), id,
			request.userId())));
	}
}
