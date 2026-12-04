package com.moa.api.controller.v1.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.auth.EmailSignupApplication.CodeRequested;
import com.moa.api.application.v1.auth.PasswordResetApplication;
import com.moa.api.application.v1.auth.PasswordResetApplication.CodeVerified;
import com.moa.api.controller.v1.auth.request.EmailCodeRequest;
import com.moa.api.controller.v1.auth.request.EmailCodeVerifyRequest;
import com.moa.api.controller.v1.auth.request.PasswordResetRequest;
import com.moa.api.controller.v1.auth.response.EmailCodeResponse;
import com.moa.api.controller.v1.auth.response.PasswordResetVerifiedResponse;
import com.moa.common.response.ErrorResponse;
import com.moa.common.security.email.EmailFlowCookies;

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
 * 비밀번호 재설정 API (specs/019-basic-signup contracts/auth-api.md "비밀번호 재설정"). 모두 로그인 없이 부른다 (@PermitAll).
 * 코드를 맞히면 아이디를 보이고 password_reset 쿠키(30분)를 심는다. 새 비밀번호 저장은 그 쿠키로 한 번만 된다 (research R4·R10).
 * 코드 받기는 계정이 있든 없든 같은 응답이다 (FR-014).
 */
@Tag(name = "비밀번호 재설정 API", description = "이메일 인증 코드로 아이디 찾기·비밀번호 재설정")
@PermitAll
@SecurityRequirements
@RestController
@RequestMapping("/api/v1/auth/password-reset")
@RequiredArgsConstructor
public class ApiPasswordResetController {

	private final PasswordResetApplication passwordResetApplication;
	private final EmailFlowCookies emailFlowCookies;

	@Operation(summary = "코드 받기", description = "재설정할 수 있는 회원이면 코드 메일을 보낸다. 응답은 계정 유무와 같다 (FR-014)",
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
		CodeRequested requested = passwordResetApplication.requestCode(request.email());
		return ResponseEntity.status(HttpStatus.ACCEPTED)
			.body(new EmailCodeResponse(requested.expiresInSeconds(), requested.resendAfterSeconds()));
	}

	@Operation(summary = "코드 확인", description = "맞으면 아이디를 주고 password_reset 쿠키(30분)를 심는다",
		responses = {
			@ApiResponse(responseCode = "200", description = "인증됨", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400",
				description = "V001 형식, B501 코드가 맞지 않음(details.remainingAttempts), B502 만료, B503 여러 번 틀림",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "A503 그사이 재설정할 수 없는 계정이 됨",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "A504 메일이 꺼진 환경",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@PostMapping("/email-codes/verify")
	public ResponseEntity<PasswordResetVerifiedResponse> verifyCode(@Valid @RequestBody EmailCodeVerifyRequest request,
		HttpServletResponse httpResponse) {
		CodeVerified verified = passwordResetApplication.verifyCode(request.email(), request.code());
		emailFlowCookies.writeReset(httpResponse, verified.ticket(), passwordResetApplication.verifiedTtl());
		return ResponseEntity.ok(new PasswordResetVerifiedResponse(verified.loginId()));
	}

	@Operation(summary = "새 비밀번호 저장", description = "password_reset 쿠키의 회원 비밀번호를 바꾸고, 다른 기기 로그인을 모두 끊고, "
		+ "비밀번호 변경 요구를 푼다. 성공하면 쿠키를 지운다",
		responses = {
			@ApiResponse(responseCode = "204", description = "바꿈"),
			@ApiResponse(responseCode = "400", description = "V001 규칙(fieldErrors newPassword)",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "A503 쿠키 없음·인증 시간 지남·이미 씀",
				content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
		})
	@PostMapping
	public ResponseEntity<Void> reset(@Valid @RequestBody PasswordResetRequest request, HttpServletRequest httpRequest,
		HttpServletResponse httpResponse) {
		passwordResetApplication.reset(emailFlowCookies.readReset(httpRequest), request.newPassword());
		emailFlowCookies.clearReset(httpResponse);
		return ResponseEntity.noContent().build();
	}
}
