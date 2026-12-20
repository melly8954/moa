package com.moa.api.controller.v1.auth;

import java.net.URI;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.auth.SocialEmailApplication;
import com.moa.api.application.v1.auth.SocialLinkApplication;
import com.moa.api.application.v1.auth.SocialLinkApplication.PendingLink;
import com.moa.api.application.v1.auth.SocialLoginApplication;
import com.moa.api.controller.v1.auth.request.OAuthSignUpRequest;
import com.moa.api.controller.v1.auth.request.SocialEmailCodeVerifyRequest;
import com.moa.api.controller.v1.auth.request.SocialLinkRequest;
import com.moa.api.controller.v1.auth.response.AuthRefreshResponse;
import com.moa.api.controller.v1.auth.response.EmailCodeResponse;
import com.moa.api.controller.v1.auth.response.OAuthProvidersResponse;
import com.moa.api.controller.v1.auth.response.SocialEmailPendingResponse;
import com.moa.api.controller.v1.auth.response.SocialEmailVerifiedResponse;
import com.moa.api.controller.v1.auth.response.SocialLinkPendingResponse;
import com.moa.common.response.ErrorResponse;
import com.moa.common.security.oauth.OAuthCookies;
import com.moa.common.security.oauth.OAuthProviderRegistry;
import com.moa.common.security.oauth.SocialProvider;
import com.moa.common.security.token.IssuedTokens;
import com.moa.common.security.token.RefreshTokenTransport;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.PermitAll;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * 소셜 로그인 API (specs/010-social-login contracts/auth-oauth.md). 모두 로그인 없이 부른다 (@PermitAll, research R1).
 * 인가 시작과 콜백은 브라우저 이동(302)이고, 가입은 기존 로그인과 같은 토큰 응답이다.
 */
@Tag(name = "소셜 로그인 API", description = "제공자 목록, 인가 시작, 콜백, 가입")
@PermitAll
@SecurityRequirements
@RestController
@RequestMapping("/api/v1/auth/oauth")
@RequiredArgsConstructor
public class ApiOAuthController {

	private final OAuthProviderRegistry providerRegistry;
	private final SocialLoginApplication socialLoginApplication;
	// moa 010 FR-016: 로그인 연동 (research R15)
	private final SocialLinkApplication socialLinkApplication;
	// moa 022: 네이버 처음 로그인의 이메일 확인 (specs/022-naver-login contracts "email-code")
	private final SocialEmailApplication socialEmailApplication;
	private final OAuthCookies oauthCookies;
	private final RefreshTokenTransport refreshTokenTransport;

	@Operation(summary = "제공자 목록", description = "설정이 있는 제공자만 준다. 로그인 화면은 이 목록의 단추만 보인다 (US3-AC3)",
		responses = @ApiResponse(responseCode = "200", description = "제공자 목록", useReturnTypeSchema = true))
	@GetMapping("/providers")
	public ResponseEntity<OAuthProvidersResponse> providers() {
		return ResponseEntity.ok(new OAuthProvidersResponse(
			providerRegistry.enabledProviders().stream().map(SocialProvider::pathValue).toList()));
	}

	@Operation(summary = "인가 시작", description = "브라우저가 이 주소로 이동한다. oauth_state 쿠키를 심고 제공자 인가 화면으로 보낸다. "
		+ "제공자 설정이 없으면 /sign-in?oauthError=disabled로 보낸다",
		responses = @ApiResponse(responseCode = "302", description = "제공자 인가 화면 또는 로그인 화면"))
	@GetMapping("/{provider}/authorize")
	public ResponseEntity<Void> authorize(
		@Parameter(description = "제공자", example = "google") @PathVariable String provider,
		@Parameter(description = "login(기본) 또는 link(계정 관리 탭의 연결 시작 POST 뒤, moa 010 US5)") @RequestParam(
			required = false) String mode,
		@Parameter(description = "로그인 뒤 돌아갈 같은 사이트 경로") @RequestParam(required = false) String next,
		@Parameter(
			description = "moa 022: true면 제공자에 이메일 제공 재동의를 요청한다(네이버 auth_type=reprompt). 다른 제공자는 무시") @RequestParam(
				defaultValue = "false") boolean reprompt,
		HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
		return redirect(socialLoginApplication.authorize(provider, mode, next, reprompt, httpRequest, httpResponse));
	}

	@Operation(summary = "콜백", description = "제공자가 돌려보내는 주소. 결과에 따라 /auth/oauth/done, /sign-up/nickname, "
		+ "/sign-in?oauthError=… 로 보낸다",
		responses = @ApiResponse(responseCode = "302", description = "결과 화면"))
	@GetMapping("/{provider}/callback")
	public ResponseEntity<Void> callback(@PathVariable String provider, @RequestParam(required = false) String code,
		@RequestParam(required = false) String state, @RequestParam(required = false) String error,
		HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
		return redirect(socialLoginApplication.callback(provider, code, state, error, httpRequest, httpResponse));
	}

	@Operation(summary = "가입", description = "oauth_signup 쿠키의 소셜 계정으로 닉네임·약관 동의를 받아 회원을 만들고 로그인시킨다. "
		+ "응답은 로그인과 같다. 성공하면 oauth_signup 쿠키를 지운다",
		responses = {
			@ApiResponse(responseCode = "200", description = "가입·로그인 성공", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400",
				description = "V001 닉네임 규칙, A017 약관 미동의·버전 다름, A009 가입 대기 쿠키 없음·만료",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "A012 이미 가입된 소셜 계정, A015 이메일 중복, B201 닉네임 태그가 다 참",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@PostMapping("/sign-up")
	public ResponseEntity<AuthRefreshResponse> signUp(@Valid @RequestBody OAuthSignUpRequest request,
		HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
		IssuedTokens tokens = socialLoginApplication.signUp(oauthCookies.readSignup(httpRequest), request.toCommand());
		oauthCookies.clearSignup(httpResponse);
		String bodyRefreshToken = refreshTokenTransport.write(httpRequest, httpResponse, tokens);
		return ResponseEntity.ok(AuthRefreshResponse.from(tokens, bodyRefreshToken));
	}

	@Operation(summary = "연동 대기", description = "oauth_link 쿠키가 가리키는 계정의 아이디와 제공자. 연동 화면이 보인다. "
		+ "이메일은 싣지 않는다 (010 FR-016)",
		responses = {
			@ApiResponse(responseCode = "200", description = "연동 대기", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "A009 연동 대기 쿠키 없음·만료",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "A015 그사이 연동할 수 없게 됨",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@GetMapping("/link")
	public ResponseEntity<SocialLinkPendingResponse> linkPending(HttpServletRequest httpRequest) {
		PendingLink pending = socialLinkApplication.pending(oauthCookies.readLink(httpRequest));
		return ResponseEntity.ok(new SocialLinkPendingResponse(pending.provider(), pending.loginId(),
			pending.method(), pending.nickname(), pending.nicknameTag()));
	}

	@Operation(summary = "코드로 연동", description = "moa 022: oauth_link 쿠키(method CODE)의 계정에 이메일 코드로 확인한 소셜 계정을 잇고 "
		+ "로그인시킨다. 응답은 로그인과 같다. 성공하면 oauth_link 쿠키를 지운다 (022 US3-AC3)",
		responses = {
			@ApiResponse(responseCode = "200", description = "연동·로그인 성공", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "A009 연동 대기 쿠키 없음·만료·비밀번호 연동 쿠키·확인을 이미 씀",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "A405 접속 차단 정지, A406 읽기 전용 정지(details.until)",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "A015 그사이 연동할 수 없게 됨, A012 그사이 다른 회원에 연결됨",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@PostMapping("/link/verified")
	public ResponseEntity<AuthRefreshResponse> linkVerified(HttpServletRequest httpRequest,
		HttpServletResponse httpResponse) {
		IssuedTokens tokens = socialLinkApplication.linkVerified(oauthCookies.readLink(httpRequest));
		oauthCookies.clearLink(httpResponse);
		String bodyRefreshToken = refreshTokenTransport.write(httpRequest, httpResponse, tokens);
		return ResponseEntity.ok(AuthRefreshResponse.from(tokens, bodyRefreshToken));
	}

	@Operation(summary = "이메일 확인 대기", description = "moa 022: oauth_email 쿠키의 이메일과 제공자. 이메일 확인 화면이 보인다. "
		+ "같은 소셜 계정으로 코드를 이미 맞힌 가입 대기가 있으면 next=SIGN_UP (022 US1-AC8)",
		responses = {
			@ApiResponse(responseCode = "200", description = "이메일 확인 대기", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "A009 이메일 확인 대기 쿠키 없음·만료",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@GetMapping("/email-code")
	public ResponseEntity<SocialEmailPendingResponse> emailPending(HttpServletRequest httpRequest) {
		SocialEmailApplication.Pending pending = socialEmailApplication.pending(httpRequest);
		return ResponseEntity.ok(new SocialEmailPendingResponse(pending.email(), pending.provider(), pending.next()));
	}

	@Operation(summary = "이메일 확인 코드 받기", description = "moa 022: oauth_email 쿠키의 이메일로 확인 코드를 보낸다(다시 받기도 같다). "
		+ "그 이메일을 쓰는 회원이 있든 없든 응답이 같다 (022 FR-003·FR-005)",
		responses = {
			@ApiResponse(responseCode = "202", description = "요청 받음", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "A009 이메일 확인 대기 쿠키 없음·만료",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "A504 메일이 꺼진 환경",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "429", description = "B504 다시 받기 간격(details.retryAfterSeconds), B505 1시간 한도",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@PostMapping("/email-code")
	public ResponseEntity<EmailCodeResponse> requestEmailCode(HttpServletRequest httpRequest) {
		SocialEmailApplication.CodeRequested requested = socialEmailApplication.requestCode(httpRequest);
		return ResponseEntity.accepted()
			.body(new EmailCodeResponse(requested.expiresInSeconds(), requested.resendAfterSeconds()));
	}

	@Operation(summary = "이메일 확인 코드 확인", description = "moa 022: 맞으면 oauth_email 쿠키를 지우고, 그 이메일을 쓰는 회원이 없으면 "
		+ "oauth_signup(30분)을, 코드로 연동할 수 있는 회원이면 oauth_link(method CODE, 10분)를 심는다 (022 US1-AC3, US3-AC1)",
		responses = {
			@ApiResponse(responseCode = "200", description = "다음 화면", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400",
				description = "V001 코드 모양, B501 코드 틀림(details.remainingAttempts), B502 만료, B503 시도를 다 씀, "
					+ "A009 이메일 확인 대기 쿠키 없음·만료",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "A405 그 이메일의 회원이 접속 차단 정지, A406 읽기 전용 정지",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "A504 메일이 꺼진 환경",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "A015 그 이메일의 회원에 연동할 수 없음",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@PostMapping("/email-code/verify")
	public ResponseEntity<SocialEmailVerifiedResponse> verifyEmailCode(
		@Valid @RequestBody SocialEmailCodeVerifyRequest request, HttpServletRequest httpRequest,
		HttpServletResponse httpResponse) {
		SocialEmailApplication.Next next = socialEmailApplication.verifyCode(request.code(), httpRequest,
			httpResponse);
		return ResponseEntity.ok(new SocialEmailVerifiedResponse(next));
	}

	@Operation(summary = "연동", description = "oauth_link 쿠키의 계정 비밀번호를 한 번 맞히면 소셜 계정을 그 계정에 잇고 로그인시킨다. "
		+ "비밀번호 실패는 아이디·비밀번호 로그인과 합쳐 센다(019 임시 잠금). 성공하면 oauth_link 쿠키를 지운다 (010 FR-016)",
		responses = {
			@ApiResponse(responseCode = "200", description = "연동·로그인 성공", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "V001 비밀번호 비어 있음, A009 연동 대기 쿠키 없음·만료",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "A006 비밀번호가 틀림, A501 임시 잠금(details.lockedUntil)",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "A015 그사이 연동할 수 없게 됨, A012 그사이 다른 회원에 연결됨",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@PostMapping("/link")
	public ResponseEntity<AuthRefreshResponse> link(@Valid @RequestBody SocialLinkRequest request,
		HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
		IssuedTokens tokens = socialLinkApplication.link(oauthCookies.readLink(httpRequest), request.password());
		oauthCookies.clearLink(httpResponse);
		String bodyRefreshToken = refreshTokenTransport.write(httpRequest, httpResponse, tokens);
		return ResponseEntity.ok(AuthRefreshResponse.from(tokens, bodyRefreshToken));
	}

	@Operation(summary = "연동 버리기",
		description = "oauth_link 쿠키를 지운다. 연동 화면의 취소가 부른다. 연결도 회원도 만들지 않는다 (010 FR-016, US6-AC7). "
			+ "moa 022: 코드 연동의 \"내 계정이 아니에요\"도 이것이다 (022 US3-AC5)",
		responses = @ApiResponse(responseCode = "204", description = "지움(쿠키가 없어도 같다)"))
	@DeleteMapping("/link")
	public ResponseEntity<Void> discardLink(HttpServletResponse httpResponse) {
		oauthCookies.clearLink(httpResponse);
		return ResponseEntity.noContent().build();
	}

	private static ResponseEntity<Void> redirect(String location) {
		return ResponseEntity.status(HttpStatus.FOUND)
			.location(URI.create(location))
			.cacheControl(CacheControl.noStore())
			.build();
	}
}
