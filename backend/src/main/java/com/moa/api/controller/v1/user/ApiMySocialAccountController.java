package com.moa.api.controller.v1.user;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.user.SocialConnectApplication;
import com.moa.api.controller.v1.user.response.SocialAccountsResponse;
import com.moa.api.controller.v1.user.response.SocialConnectStartResponse;
import com.moa.common.response.ErrorResponse;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.CurrentUser;
import com.moa.common.security.oauth.OAuthCookies;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * moa 010 US5: 마이페이지 계정 관리 탭의 소셜 연결·해제 (specs/010-social-login contracts/auth-oauth.md, FR-006).
 * 모두 로그인이 필요하다. 관리자·운영자는 A010
 */
@Tag(name = "내 소셜 연결 API", description = "계정 관리 탭의 소셜 계정 연결·해제")
@RestController
@RequestMapping("/api/v1/users/me/social-accounts")
@RequiredArgsConstructor
public class ApiMySocialAccountController {

	private final SocialConnectApplication socialConnectApplication;
	private final OAuthCookies oauthCookies;

	@Operation(summary = "내 소셜 연결", description = "켜진 제공자 중 연결된 것과 비밀번호 유무. 관리자·운영자 A010",
		responses = {
			@ApiResponse(responseCode = "200", description = "연결 목록", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "403", description = "A010 관리자·운영자",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@GetMapping
	public ResponseEntity<SocialAccountsResponse> list(@CurrentUser AuthPrincipal user) {
		return ResponseEntity.ok(SocialAccountsResponse.from(socialConnectApplication.list(user.userId())));
	}

	@Operation(summary = "연결 시작",
		description = "LINK oauth_state 쿠키를 심고 이동할 주소를 준다. GET으로 시작하지 않는다. "
			+ "관리자·운영자 A010, 이미 연결 B001, 꺼진 제공자 A008 (결정 D9)",
		responses = {
			@ApiResponse(responseCode = "200", description = "이동할 주소", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "403", description = "A010 관리자·운영자",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "B001 그 제공자가 이미 연결됨",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@PostMapping("/{provider}/link")
	public ResponseEntity<SocialConnectStartResponse> start(@CurrentUser AuthPrincipal user,
		@PathVariable String provider, HttpServletResponse httpResponse) {
		return ResponseEntity.ok(new SocialConnectStartResponse(
			socialConnectApplication.start(user.userId(), provider, httpResponse)));
	}

	@Operation(summary = "연결 마치기",
		description = "콜백이 심은 oauth_connect 쿠키의 회원이 지금 로그인한 회원일 때만 연결한다(연결 CSRF 막기). "
			+ "성공하면 쿠키를 지운다. 쿠키 없음·만료·다른 회원 A009, A010, A012 다른 회원에 연결됨, A015 이메일을 다른 회원이 씀",
		responses = {
			@ApiResponse(responseCode = "200", description = "연결 목록", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "A009 연결 대기가 없거나 시작한 회원이 아님",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "A012 다른 회원에 연결됨, A015 이메일을 다른 회원이 씀, B001 이미 연결",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@PostMapping("/{provider}/complete")
	public ResponseEntity<SocialAccountsResponse> complete(@CurrentUser AuthPrincipal user,
		@PathVariable String provider, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
		SocialAccountsResponse accounts = SocialAccountsResponse.from(
			socialConnectApplication.complete(user.userId(), provider, oauthCookies.readConnect(httpRequest)));
		oauthCookies.clearConnect(httpResponse);
		return ResponseEntity.ok(accounts);
	}

	@Operation(summary = "연결 해제",
		description = "비밀번호가 없고 남은 연결이 이것 하나면 A013. 연결이 없으면 그대로 204. 파기 이력·접속 이력은 남기지 않는다",
		responses = {
			@ApiResponse(responseCode = "204", description = "해제됨"),
			@ApiResponse(responseCode = "409", description = "A013 유일한 로그인 수단",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@DeleteMapping("/{provider}")
	public ResponseEntity<Void> disconnect(@CurrentUser AuthPrincipal user, @PathVariable String provider) {
		socialConnectApplication.disconnect(user.userId(), provider);
		return ResponseEntity.noContent().build();
	}
}
