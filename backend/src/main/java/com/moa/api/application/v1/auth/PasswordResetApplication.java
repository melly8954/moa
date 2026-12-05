package com.moa.api.application.v1.auth;

import java.time.Duration;
import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.moa.api.application.v1.auth.EmailSignupApplication.CodeRequested;
import com.moa.api.entity.auth.MailKind;
import com.moa.api.entity.auth.VerificationPurpose;
import com.moa.api.service.auth.EmailVerificationService;
import com.moa.api.service.auth.EmailVerificationService.Requested;
import com.moa.api.service.auth.EmailVerificationService.Verified;
import com.moa.api.service.auth.EmailVerificationService.VerifyOutcome;
import com.moa.api.service.auth.LoginFailureService;
import com.moa.api.service.user.EmailNormalizer;
import com.moa.api.service.user.PasswordResetService;
import com.moa.common.security.email.EmailFlowCookies.ResetTicket;
import com.moa.common.security.token.AuthTokenService;

import lombok.RequiredArgsConstructor;

/**
 * 비밀번호 재설정 흐름 (specs/019-basic-signup US3, research R10, contracts/auth-api.md "비밀번호 재설정").
 * <p>
 * 클래스에 @Transactional을 두지 않는다 (EmailSignupApplication과 같다). 단계마다 TransactionTemplate으로 묶는다:
 * <ul>
 *   <li>코드 받기: 대상 회원이면 코드 메일, 아니면 보내지 않는 행만 넣는다. 응답·발송 제한은 같다 (FR-014, US3-AC2·AC8)</li>
 *   <li>코드 확인: 틀린 횟수가 남도록 확인 결과를 먼저 커밋하고 그 뒤 오류를 던진다. 맞으면 아이디를 준다 (US3-AC3)</li>
 *   <li>저장: 코드 한 번 쓰기 → 규칙 → 비밀번호 바꾸기 → 로그인 실패 기록 지우기(임시 잠금 풀림)를 한 트랜잭션에서.
 *   커밋 뒤 리프레시 토큰을 모두 끊는다 (US3-AC4·AC5, FR-016)</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class PasswordResetApplication {

	private final EmailVerificationService emailVerificationService;
	private final PasswordResetService passwordResetService;
	private final LoginFailureService loginFailureService;
	private final AuthTokenService authTokenService;
	private final TransactionTemplate transactionTemplate;

	/** 아이디와 재설정 쿠키에 담을 값 */
	public record CodeVerified(String loginId, ResetTicket ticket) {
	}

	/**
	 * 코드를 받는다. 계정 유무와 상관없이 같은 응답이다.
	 *
	 * @param email 요청 이메일 (정규화 전)
	 */
	public CodeRequested requestCode(String email) {
		String normalized = EmailNormalizer.normalize(email);
		Requested requested = transactionTemplate.execute(status -> {
			Optional<Long> target = passwordResetService.mailTarget(normalized);
			return emailVerificationService.request(VerificationPurpose.PASSWORD_RESET, normalized,
				target.isPresent() ? MailKind.CODE : MailKind.NONE, target.orElse(null));
		});
		return new CodeRequested(requested.expiresInSeconds(), requested.resendAfterSeconds());
	}

	/** 재설정 쿠키 수명 (코드를 맞힌 뒤 새 비밀번호를 정할 수 있는 시간) */
	public Duration verifiedTtl() {
		return emailVerificationService.verifiedTtl();
	}

	/**
	 * 코드를 확인한다. 맞으면 아이디와 재설정 쿠키에 담을 값을 준다.
	 *
	 * @param email 요청 이메일 (정규화 전)
	 */
	public CodeVerified verifyCode(String email, String code) {
		String normalized = EmailNormalizer.normalize(email);
		VerifyOutcome outcome = transactionTemplate.execute(
			status -> emailVerificationService.verify(VerificationPurpose.PASSWORD_RESET, normalized, code));
		Verified verified = emailVerificationService.requireVerified(outcome);
		String loginId = transactionTemplate.execute(status -> passwordResetService.loginIdOf(verified.userId()));
		return new CodeVerified(loginId, new ResetTicket(verified.verificationId(), verified.userId()));
	}

	/**
	 * 새 비밀번호로 바꾼다.
	 *
	 * @param ticket password_reset 쿠키에서 읽은 값. 없거나 만료·위조면 A503
	 */
	public void reset(Optional<ResetTicket> ticket, String newPassword) {
		Long verificationId = ticket.map(ResetTicket::verificationId).orElse(null);
		Long userId = ticket.map(ResetTicket::userId).orElse(null);
		transactionTemplate.executeWithoutResult(status -> {
			emailVerificationService.requireConsumed(verificationId, VerificationPurpose.PASSWORD_RESET);
			String loginId = passwordResetService.reset(userId, newPassword);
			loginFailureService.clear(loginId);
		});
		authTokenService.revokeAll(userId);
	}
}
