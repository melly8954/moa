package com.moa.api.application.v1.auth;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.moa.api.application.v1.auth.command.EmailSignUpCommand;
import com.moa.api.dto.user.UserDto;
import com.moa.api.entity.auth.MailKind;
import com.moa.api.entity.auth.VerificationPurpose;
import com.moa.api.service.auth.EmailVerificationService;
import com.moa.api.service.auth.EmailVerificationService.Requested;
import com.moa.api.service.auth.EmailVerificationService.Verified;
import com.moa.api.service.auth.EmailVerificationService.VerifyOutcome;
import com.moa.api.service.user.EmailNormalizer;
import com.moa.api.service.user.EmailSignupService;
import com.moa.api.service.user.NicknameTags;
import com.moa.common.security.LoginAttemptedEvent;
import com.moa.common.security.email.EmailFlowCookies.SignupTicket;
import com.moa.common.security.token.AuthTokenService;
import com.moa.common.security.token.IssuedTokens;

import lombok.RequiredArgsConstructor;

/**
 * 아이디·비밀번호 가입 흐름 (specs/019-basic-signup US1, research R3·R4·R9, contracts/auth-api.md "가입").
 * <p>
 * 클래스에 @Transactional을 두지 않는다 (SocialLoginApplication과 같은 이유. 토큰 발급은 AuthTokenService가 트랜잭션을 가진다).
 * 단계마다 TransactionTemplate으로 묶는다:
 * <ul>
 *   <li>코드 받기: 이미 쓰는 이메일이면 안내 메일, 아니면 코드 메일. 응답은 같다 (FR-005, US5-AC1·AC2·AC6)</li>
 *   <li>코드 확인: 틀린 횟수가 남도록 확인 결과를 먼저 커밋하고 그 뒤 오류를 던진다</li>
 *   <li>계정 만들기: 코드 한 번 쓰기 → 회원 만들기를 한 트랜잭션에서. 태그 충돌이면 새 트랜잭션으로 다시 한다(코드 쓰기도 되돌아간다)</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class EmailSignupApplication {

	private final EmailVerificationService emailVerificationService;
	private final EmailSignupService emailSignupService;
	private final AuthTokenService authTokenService;
	private final TransactionTemplate transactionTemplate;
	private final ApplicationEventPublisher eventPublisher;

	/** 코드 받기 응답. 계정 유무와 상관없이 같다 */
	public record CodeRequested(long expiresInSeconds, long resendAfterSeconds) {
	}

	/** 이 환경에서 이메일 가입을 쓸 수 있는지 (FR-018) */
	public boolean enabled() {
		return emailVerificationService.enabled();
	}

	/**
	 * 코드를 받는다. 계정 유무와 상관없이 같은 응답이다.
	 *
	 * @param email 요청 이메일 (정규화 전)
	 */
	public CodeRequested requestCode(String email) {
		String normalized = EmailNormalizer.normalize(email);
		Requested requested = transactionTemplate.execute(status -> {
			MailKind mailKind = emailSignupService.isEmailInUse(normalized) ? MailKind.ALREADY_REGISTERED
				: MailKind.CODE;
			return emailVerificationService.request(VerificationPurpose.SIGNUP, normalized, mailKind, null);
		});
		return new CodeRequested(requested.expiresInSeconds(), requested.resendAfterSeconds());
	}

	/** 가입 쿠키 수명 (코드를 맞힌 뒤 가입을 마칠 수 있는 시간) */
	public Duration verifiedTtl() {
		return emailVerificationService.verifiedTtl();
	}

	/**
	 * 코드를 확인한다. 맞으면 가입 쿠키에 담을 값을 준다.
	 *
	 * @param email 요청 이메일 (정규화 전)
	 */
	public SignupTicket verifyCode(String email, String code) {
		String normalized = EmailNormalizer.normalize(email);
		VerifyOutcome outcome = transactionTemplate.execute(
			status -> emailVerificationService.verify(VerificationPurpose.SIGNUP, normalized, code));
		Verified verified = emailVerificationService.requireVerified(outcome);
		return new SignupTicket(verified.verificationId(), normalized);
	}

	/**
	 * 계정을 만들고 토큰을 발급한다 (T022).
	 *
	 * @param ticket email_signup 쿠키에서 읽은 값. 없거나 만료·위조면 A502
	 */
	public IssuedTokens signUp(Optional<SignupTicket> ticket, EmailSignUpCommand command) {
		Long verificationId = ticket.map(SignupTicket::verificationId).orElse(null);
		String email = ticket.map(SignupTicket::email).orElse(null);
		UserDto user = null;
		for (int attempt = 1; user == null; attempt++) {
			boolean lastAttempt = attempt >= NicknameTags.MAX_ATTEMPTS;
			try {
				user = transactionTemplate.execute(status -> {
					LocalDateTime verifiedAt = emailVerificationService.requireConsumed(verificationId,
						VerificationPurpose.SIGNUP);
					return emailSignupService.signUp(email, verifiedAt, command.loginId(), command.password(),
						command.nickname(), command.agreements(), lastAttempt);
				});
			} catch (DataIntegrityViolationException ex) {
				if (lastAttempt || !NicknameTags.isTagConflict(ex)) {
					throw ex;
				}
			}
		}
		IssuedTokens tokens = authTokenService.issue(user.toPrincipal());
		eventPublisher.publishEvent(LoginAttemptedEvent.succeeded(user.loginId(), user.id()));
		return tokens;
	}
}
