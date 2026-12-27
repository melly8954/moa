package com.moa.api.application.v1.auth;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.moa.api.application.v1.auth.command.EmailCredentialsCommand;
import com.moa.api.application.v1.auth.command.EmailSignUpCommand;
import com.moa.api.dto.user.CredentialTarget;
import com.moa.api.dto.user.UserDto;
import com.moa.api.entity.auth.VerificationPurpose;
import com.moa.api.service.auth.EmailVerificationService;
import com.moa.api.service.auth.EmailVerificationService.Requested;
import com.moa.api.service.auth.EmailVerificationService.Verified;
import com.moa.api.service.auth.EmailVerificationService.VerifyOutcome;
import com.moa.api.service.forbiddenword.ForbiddenWordFilterService;
import com.moa.api.service.user.EmailNormalizer;
import com.moa.api.service.user.EmailSignupService;
import com.moa.api.service.user.EmailSignupService.SignupMail;
import com.moa.api.service.user.NicknamePolicy;
import com.moa.api.service.user.NicknameTags;
import com.moa.api.service.user.ProfileCreationConflictException;
import com.moa.api.service.user.ProfileService;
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
	private final ProfileService profileService;
	private final AuthTokenService authTokenService;
	private final TransactionTemplate transactionTemplate;
	private final ApplicationEventPublisher eventPublisher;
	// moa 025: 가입 닉네임의 금칙어 검사 (specs/025-forbidden-words FR-002). 형식이 맞을 때만 본다(형식 오류는 서비스가 먼저 낸다)
	private final ForbiddenWordFilterService forbiddenWordFilterService;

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
			// moa 2026-12-04: 더할 수 있는 소셜 회원의 이메일도 코드 메일이다 (FR-025, research R2 "메일 종류와 연동")
			// moa 2026-12-13: 관리자가 지운 지 유예 기간 안의 회원이면 관리자 삭제 안내다 (018 US5-AC14). 응답은 같다
			SignupMail mail = emailSignupService.signupMail(normalized);
			return emailVerificationService.request(VerificationPurpose.SIGNUP, normalized, mail.kind(), null,
				mail.notice());
		});
		return new CodeRequested(requested.expiresInSeconds(), requested.resendAfterSeconds());
	}

	/** 가입 쿠키 수명 (코드를 맞힌 뒤 가입을 마칠 수 있는 시간) */
	public Duration verifiedTtl() {
		return emailVerificationService.verifiedTtl();
	}

	/**
	 * 코드 확인 결과.
	 *
	 * @param target 아이디·비밀번호를 더할 소셜 회원. 새 가입이면 null (FR-025)
	 * @param nicknameChangeableAt 그 회원이 다음에 닉네임을 바꿀 수 있는 시각. 지금 바꿀 수 있거나 새 가입이면 null
	 *     (009 FR-004, 2026-12-12 US5-AC12)
	 */
	public record CodeVerified(SignupTicket ticket, @Nullable CredentialTarget target,
		@Nullable LocalDateTime nicknameChangeableAt) {
	}

	/**
	 * 코드를 확인한다. 맞으면 가입 쿠키에 담을 값과 다음 화면을 준다. 다음 화면은 코드를 맞힌 시점의 이메일 점유 주인으로 정한다
	 * (contracts "코드 확인", T040·T064).
	 *
	 * @param email 요청 이메일 (정규화 전)
	 */
	public CodeVerified verifyCode(String email, String code) {
		String normalized = EmailNormalizer.normalize(email);
		VerifyOutcome outcome = transactionTemplate.execute(
			status -> emailVerificationService.verify(VerificationPurpose.SIGNUP, normalized, code));
		Verified verified = emailVerificationService.requireVerified(outcome);
		CodeVerified found = transactionTemplate.execute(status -> {
			CredentialTarget target = emailSignupService.requireSignupTarget(normalized).orElse(null);
			Long userId = target == null ? null : target.userId();
			// moa 2026-12-12: "새로 정하기"를 끌지 정하려고 009 변경 간격을 함께 싣는다 (US5-AC12)
			LocalDateTime changeableAt = userId == null ? null
				: profileService.getMyProfile(userId).nicknameChangeableAt();
			return new CodeVerified(new SignupTicket(verified.verificationId(), normalized, userId), target,
				changeableAt);
		});
		return found;
	}

	/**
	 * 계정을 만들고 토큰을 발급한다 (T022).
	 *
	 * @param ticket email_signup 쿠키에서 읽은 값. 없거나 만료·위조면 A502
	 */
	public IssuedTokens signUp(Optional<SignupTicket> ticket, EmailSignUpCommand command) {
		// moa 2026-12-04: 더하기 쿠키(대상 회원 있음)는 새 가입에 쓰지 않는다. 행 id가 없으면 requireConsumed가 A502다
		Long verificationId = ticket.filter(found -> found.userId() == null).map(SignupTicket::verificationId)
			.orElse(null);
		String email = ticket.map(SignupTicket::email).orElse(null);
		UserDto user = null;
		for (int attempt = 1; user == null; attempt++) {
			boolean lastAttempt = attempt >= NicknameTags.MAX_ATTEMPTS;
			try {
				user = transactionTemplate.execute(status -> {
					LocalDateTime verifiedAt = emailVerificationService.requireConsumed(verificationId,
						VerificationPurpose.SIGNUP);
					checkNickname(command.nickname());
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

	/**
	 * moa 019 FR-025: 소셜 회원에 아이디·비밀번호를 더하고 로그인시킨다 (research R9 "아이디·비밀번호 더하기", US5-AC8).
	 * 코드 한 번 쓰기와 더하기를 한 트랜잭션에서 한다. 실패하면 한 번 쓰기도 되돌아가 같은 쿠키로 다시 할 수 있다(30분 안).
	 * <p>
	 * moa 2026-12-12: 닉네임을 새로 정하면(US5-AC12) 009 닉네임 바꾸기({@link ProfileService#changeNickname})를 같은 트랜잭션에서
	 * 부른다. 규칙·태그·변경 간격(B202, 이번 변경도 한 번으로 센다)이 마이페이지와 같고, 하나라도 실패하면 아이디·비밀번호도
	 * 저장되지 않는다. 태그 충돌이면 가입({@link #signUp})과 같이 새 트랜잭션으로 처음부터 다시 한다.
	 *
	 * @param ticket email_signup 쿠키에서 읽은 값. 대상 회원이 없는 쿠키(새 가입)면 A502
	 */
	public IssuedTokens addCredentials(Optional<SignupTicket> ticket, EmailCredentialsCommand command) {
		Optional<SignupTicket> adding = ticket.filter(found -> found.userId() != null);
		Long verificationId = adding.map(SignupTicket::verificationId).orElse(null);
		UserDto user = null;
		for (int attempt = 1; user == null; attempt++) {
			boolean lastAttempt = attempt >= NicknameTags.MAX_ATTEMPTS;
			try {
				user = transactionTemplate.execute(status -> {
					LocalDateTime verifiedAt = emailVerificationService.requireConsumed(verificationId,
						VerificationPurpose.SIGNUP);
					SignupTicket found = adding.orElseThrow();
					UserDto added = emailSignupService.addCredentials(found.userId(), found.email(), verifiedAt,
						command.loginId(), command.password());
					if (command.nickname() != null) {
						checkNickname(command.nickname());
						profileService.changeNickname(added.id(), command.nickname(), lastAttempt);
					}
					return added;
				});
			} catch (DataIntegrityViolationException ex) {
				if (lastAttempt || !NicknameTags.isTagConflict(ex)) {
					throw ex;
				}
			} catch (ProfileCreationConflictException ex) {
				// 프로필 행이 없는 회원(키트 경로)이면 009와 같이 다시 한다
				if (lastAttempt) {
					throw ex;
				}
			}
		}
		IssuedTokens tokens = authTokenService.issue(user.toPrincipal());
		eventPublisher.publishEvent(LoginAttemptedEvent.succeeded(user.loginId(), user.id()));
		return tokens;
	}

	/** 형식이 맞는 닉네임만 금칙어(예약어·욕설)를 본다. 걸리면 V001 (칸 nickname) */
	private void checkNickname(String nickname) {
		if (NicknamePolicy.isValid(nickname)) {
			forbiddenWordFilterService.checkNickname(NicknamePolicy.FIELD, NicknamePolicy.normalize(nickname));
		}
	}
}
