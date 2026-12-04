package com.moa.api.controller.v1.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.auth.EmailSignupApplication;
import com.moa.api.application.v1.auth.EmailSignupApplication.CodeRequested;
import com.moa.api.controller.v1.auth.request.EmailCodeRequest;
import com.moa.api.controller.v1.auth.request.EmailCodeVerifyRequest;
import com.moa.api.controller.v1.auth.request.EmailSignUpRequest;
import com.moa.api.controller.v1.auth.response.AuthRefreshResponse;
import com.moa.api.controller.v1.auth.response.EmailCodeResponse;
import com.moa.api.controller.v1.auth.response.EmailSignupAvailabilityResponse;
import com.moa.api.controller.v1.auth.response.SignUpEmailVerifiedResponse;
import com.moa.common.response.ErrorResponse;
import com.moa.common.security.email.EmailFlowCookies;
import com.moa.common.security.email.EmailFlowCookies.SignupTicket;
import com.moa.common.security.token.IssuedTokens;
import com.moa.common.security.token.RefreshTokenTransport;

import io.swagger.v3.oas.annotations.Operation;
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
 * 아이디·비밀번호 가입 API (specs/019-basic-signup contracts/auth-api.md "가입"). 모두 로그인 없이 부른다 (@PermitAll).
 * 코드를 맞히면 email_signup 쿠키(30분)를 심고, 계정 만들기는 그 쿠키로 한 번만 된다 (research R4).
 */
@Tag(name = "이메일 가입 API", description = "이메일 인증 코드로 아이디·비밀번호 회원가입")
@PermitAll
@SecurityRequirements
@RestController
@RequestMapping("/api/v1/auth/sign-up")
@RequiredArgsConstructor
public class ApiEmailSignupController {

	private final EmailSignupApplication emailSignupApplication;
	private final EmailFlowCookies emailFlowCookies;
	private final RefreshTokenTransport refreshTokenTransport;

	@Operation(summary = "이메일 가입을 쓸 수 있는지", description = "메일이 꺼진 환경(app.mail.sender = off)이면 false (FR-018)",
		responses = @ApiResponse(responseCode = "200", description = "쓸 수 있는지", useReturnTypeSchema = true))
	@GetMapping("/availability")
	public ResponseEntity<EmailSignupAvailabilityResponse> availability() {
		return ResponseEntity.ok(new EmailSignupAvailabilityResponse(emailSignupApplication.enabled()));
	}

	@Operation(summary = "코드 받기", description = "이메일이 새 것이면 코드 메일, 이미 쓰이면(회원·소셜·탈퇴 유예) 안내 메일을 보낸다. "
		+ "응답은 같다 (FR-005)",
		responses = {
			@ApiResponse(responseCode = "202", description = "요청 받음", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "V001 이메일 형식",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "A504 메일이 꺼진 환경",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "429",
				description = "B504 다시 받기 간격 안(details.retryAfterSeconds), B505 1시간 한도",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@PostMapping("/email-codes")
	public ResponseEntity<EmailCodeResponse> requestCode(@Valid @RequestBody EmailCodeRequest request) {
		CodeRequested requested = emailSignupApplication.requestCode(request.email());
		return ResponseEntity.status(HttpStatus.ACCEPTED)
			.body(new EmailCodeResponse(requested.expiresInSeconds(), requested.resendAfterSeconds()));
	}

	@Operation(summary = "코드 확인", description = "맞으면 email_signup 쿠키(30분)를 심는다",
		responses = {
			@ApiResponse(responseCode = "200", description = "인증됨", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400",
				description = "V001 형식, B501 코드가 맞지 않음(details.remainingAttempts), B502 만료, B503 여러 번 틀림",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "A504 메일이 꺼진 환경",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@PostMapping("/email-codes/verify")
	public ResponseEntity<SignUpEmailVerifiedResponse> verifyCode(@Valid @RequestBody EmailCodeVerifyRequest request,
		HttpServletResponse httpResponse) {
		SignupTicket ticket = emailSignupApplication.verifyCode(request.email(), request.code());
		emailFlowCookies.writeSignup(httpResponse, ticket, emailSignupApplication.verifiedTtl());
		return ResponseEntity.ok(new SignUpEmailVerifiedResponse(ticket.email()));
	}

	@Operation(summary = "계정 만들기", description = "email_signup 쿠키의 이메일로 회원을 만들고 로그인시킨다. 응답은 로그인과 같다. "
		+ "성공하면 email_signup 쿠키를 지운다",
		responses = {
			@ApiResponse(responseCode = "201", description = "가입·로그인 성공", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "V001 칸 오류(fieldErrors), A017 약관 미동의·버전 다름",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "A502 쿠키 없음·인증 시간 지남·이미 씀",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409",
				description = "B508 이미 쓰는 아이디, B506 그사이 이메일이 쓰임, B201 닉네임 태그가 다 참",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@PostMapping
	public ResponseEntity<AuthRefreshResponse> signUp(@Valid @RequestBody EmailSignUpRequest request,
		HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
		IssuedTokens tokens = emailSignupApplication.signUp(emailFlowCookies.readSignup(httpRequest),
			request.toCommand());
		emailFlowCookies.clearSignup(httpResponse);
		String bodyRefreshToken = refreshTokenTransport.write(httpRequest, httpResponse, tokens);
		return ResponseEntity.status(HttpStatus.CREATED).body(AuthRefreshResponse.from(tokens, bodyRefreshToken));
	}
}
