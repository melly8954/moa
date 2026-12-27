package com.moa.api.controller.v1.guild;

import org.springframework.data.domain.PageRequest;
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

import com.moa.api.application.v1.guild.GuildApplication;
import com.moa.api.controller.v1.guild.request.GuildRequest;
import com.moa.api.controller.v1.guild.response.GuildDetailResponse;
import com.moa.api.controller.v1.guild.response.GuildSummaryResponse;
import com.moa.api.controller.v1.guild.response.MyGuildsResponse;
import com.moa.common.response.PageResponse;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.CurrentUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/**
 * 길드 찾기와 길드 (specs/024-guild contracts/guild-api.md). 목록과 공개·승인 길드 상세는 로그인 없이 연다 (US2-AC8).
 * 길드장·운영진만 하는 일은 길드마다의 관계라 권한 키가 아니라 A601·A602로 막는다.
 */
@Tag(name = "길드 API")
@RestController
@RequestMapping("/api/v1/guilds")
@RequiredArgsConstructor
public class ApiGuildController {

	private final GuildApplication guildApplication;

	@Operation(summary = "길드 찾기", description = "공개·승인 길드만 길드원 많은 순, 같으면 최근 만든 순. 이름 일부와 게임으로 거른다")
	@PermitAll
	@SecurityRequirements
	@GetMapping
	public ResponseEntity<PageResponse<GuildSummaryResponse>> search(
		@RequestParam(required = false) String name,
		@RequestParam(required = false) String gameCode,
		@RequestParam(defaultValue = "0") @Min(0) int page,
		@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return ResponseEntity.ok(PageResponse.from(guildApplication.search(name, gameCode, PageRequest.of(page, size)),
			GuildSummaryResponse::from));
	}

	@Operation(summary = "길드 만들기",
		description = "만든 회원이 길드장이고 \"일반\" 채널이 생긴다. 칸이 잘못되면 V001, 이름 겹침 B601, 길드 5개 B603, 관리자 계정은 A604")
	@PostMapping
	public ResponseEntity<GuildDetailResponse> create(@CurrentUser AuthPrincipal user,
		@Valid @RequestBody GuildRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(GuildDetailResponse.from(guildApplication.create(user.userId(), request.toForm())));
	}

	@Operation(summary = "내 길드", description = "속한 길드, 대기 신청, 받은 초대. 관리자 계정은 A604")
	@GetMapping("/me")
	public ResponseEntity<MyGuildsResponse> me(@CurrentUser AuthPrincipal user) {
		return ResponseEntity.ok(MyGuildsResponse.from(guildApplication.myGuilds(user.userId())));
	}

	@Operation(summary = "길드 상세", description = "초대 전용 길드는 길드원만. 없거나 해산했거나 볼 수 없으면 R001. 채널은 길드원에게만 싣는다")
	@PermitAll
	@SecurityRequirements
	@GetMapping("/{id}")
	public ResponseEntity<GuildDetailResponse> get(@CurrentUser AuthPrincipal user, @PathVariable Long id) {
		return ResponseEntity.ok(GuildDetailResponse.from(guildApplication.get(id, user == null ? null
			: user.userId())));
	}

	@Operation(summary = "길드 정보 고치기", description = "길드장만(A601). 이름 겹침 B601. 승인에서 다른 방식으로 바꾸면 대기 신청을 취소한다")
	@PutMapping("/{id}")
	public ResponseEntity<GuildDetailResponse> modify(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@Valid @RequestBody GuildRequest request) {
		return ResponseEntity.ok(GuildDetailResponse.from(guildApplication.modify(user.userId(), id,
			request.toForm())));
	}

	@Operation(summary = "길드 해산", description = "길드장만(A601). 길드원과 대기 신청자에게 알린다")
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> disband(@CurrentUser AuthPrincipal user, @PathVariable Long id) {
		guildApplication.disband(user.userId(), id);
		return ResponseEntity.noContent().build();
	}
}
