package com.moa.api.service.auth;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import com.moa.api.entity.auth.EmailVerification;
import com.moa.api.entity.auth.MailKind;
import com.moa.api.entity.auth.VerificationPurpose;
import com.moa.api.entity.auth.VerificationStatus;
import com.moa.api.repository.reader.auth.EmailVerificationReader;
import com.moa.api.repository.writer.auth.EmailVerificationWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.mail.AccountNotice;
import com.moa.common.mail.AuthMail;
import com.moa.common.mail.AuthMailRequested;
import com.moa.common.mail.AuthMailSender;

import lombok.RequiredArgsConstructor;

/**
 * 이메일 인증 코드 (specs/019-basic-signup FR-005~FR-008·FR-014, research R3·R4, data-model "상태").
 * 메일을 보내지 않는 요청(이미 쓰는 이메일의 안내 메일, 재설정의 대상 없는 이메일)도 아무도 모르는 코드의 해시로 행을 넣어
 * 만료·잠김·발송 제한이 계정 유무와 상관없이 똑같이 동작한다. 메일 종류는 Application이 정해 넘긴다(다른 도메인을 보고).
 * 부르는 쪽의 한 트랜잭션에서 부른다.
 */
@Service
@RequiredArgsConstructor
public class EmailVerificationService {

	/** 정리기가 남기는 기간 (FR-021) */
	static final Duration RETENTION = Duration.ofDays(1);

	private final EmailVerificationReader emailVerificationReader;
	private final EmailVerificationWriter emailVerificationWriter;
	private final EmailHasher emailHasher;
	private final EmailVerificationProperties properties;
	private final AuthMailSender authMailSender;
	private final ApplicationEventPublisher eventPublisher;

	/**
	 * 코드 받기 응답 (계정 유무와 상관없이 같다)
	 */
	public record Requested(long expiresInSeconds, long resendAfterSeconds) {
	}

	/** 코드를 맞힌 결과. 가입·재설정 쿠키에 담는다 */
	public record Verified(Long verificationId, @Nullable Long userId) {
	}

	/** 메일이 꺼진 환경이면 이메일 가입·재설정을 쓸 수 없다 (FR-018) */
	public boolean enabled() {
		return authMailSender.enabled();
	}

	/**
	 * 코드를 요청한다. 행을 넣고, 보낼 메일이 있으면 커밋 뒤 보낼 이벤트를 남긴다.
	 *
	 * @param normalizedEmail EmailNormalizer로 정규화한 이메일
	 * @param mailKind 보낼 메일. 가입: CODE·ALREADY_REGISTERED·DELETED_BY_ADMIN, 재설정: CODE·NONE
	 * @param userId 재설정 대상 회원. 아니면 null
	 * @throws ServiceException 메일이 꺼졌으면 A504, 마지막 요청 뒤 간격 안이면 B504(retryAfterSeconds),
	 *     1시간 한도를 넘으면 B505
	 */
	public Requested request(VerificationPurpose purpose, String normalizedEmail, MailKind mailKind,
		@Nullable Long userId) {
		return request(purpose, normalizedEmail, mailKind, userId, null);
	}

	/**
	 * moa 018: 안내 메일에 넣을 값을 함께 준다 (DELETED_BY_ADMIN, 018 US5-AC14). 행과 발송 제한은 다른 메일과 같다
	 *
	 * @param notice 안내 메일에 넣을 값. 코드 메일이면 쓰지 않는다
	 */
	public Requested request(VerificationPurpose purpose, String normalizedEmail, MailKind mailKind,
		@Nullable Long userId, @Nullable AccountNotice notice) {
		requireEnabled();
		LocalDateTime now = LocalDateTime.now();
		String emailHash = emailHasher.emailHash(normalizedEmail);
		Optional<EmailVerification> latest = emailVerificationReader.findLatestForUpdate(emailHash);
		if (latest.isPresent()) {
			LocalDateTime resendAt = latest.get().getCreatedAt().plus(properties.resendInterval());
			if (resendAt.isAfter(now) && latest.get().getStatus() != VerificationStatus.SEND_FAILED) {
				long seconds = Math.max(1, Duration.between(now, resendAt).toSeconds());
				throw ServiceException.withDetails(ErrorCode.VERIFICATION_RESEND_TOO_SOON,
					Map.of("retryAfterSeconds", seconds));
			}
		}
		if (emailVerificationReader.countSince(emailHash, now.minusHours(1)) >= properties.hourlyLimit()) {
			throw new ServiceException(ErrorCode.VERIFICATION_SEND_LIMIT);
		}
		emailVerificationWriter.revokeActive(emailHash, purpose);

		String code = emailHasher.newCode();
		EmailVerification verification = emailVerificationWriter.save(new EmailVerification(emailHash, purpose,
			mailKind, userId, placeholder(), now, now.plus(properties.codeTtl())));
		verification.assignCodeHash(emailHasher.codeHash(verification.getId(), code));

		// 코드 메일에만 코드를 싣는다. 안내 메일은 코드가 없다
		mailOf(purpose, mailKind).ifPresent(mail -> eventPublisher.publishEvent(new AuthMailRequested(
			verification.getId(), normalizedEmail, mail, mailKind == MailKind.CODE ? code : null,
			mailKind == MailKind.CODE ? null : notice)));
		return new Requested(properties.codeTtl().toSeconds(), properties.resendInterval().toSeconds());
	}

	/**
	 * 코드 확인 결과. 틀린 횟수가 남아야 하므로 예외로 던지지 않고 돌려준다: Application이 이것을 새 트랜잭션에서 커밋한 뒤
	 * {@link #requireVerified}로 오류를 던진다 (예외는 트랜잭션을 되돌려 틀린 횟수가 사라진다).
	 *
	 * @param remainingAttempts MISMATCH일 때 남은 횟수
	 */
	public record VerifyOutcome(Result result, @Nullable Verified verified, int remainingAttempts) {

		public enum Result {
			VERIFIED, MISMATCH, EXPIRED, LOCKED
		}
	}

	/**
	 * 코드를 확인한다. 메일을 받지 않은 이메일도 같은 규칙이다(맞힐 수 없을 뿐). 확인할 행이 없거나 버려졌으면 MISMATCH다.
	 *
	 * @throws ServiceException 메일이 꺼졌으면 A504
	 */
	public VerifyOutcome verify(VerificationPurpose purpose, String normalizedEmail, String code) {
		requireEnabled();
		LocalDateTime now = LocalDateTime.now();
		String emailHash = emailHasher.emailHash(normalizedEmail);
		Optional<EmailVerification> found = emailVerificationReader.findLatestForUpdate(emailHash, purpose);
		if (found.isEmpty()) {
			return outcome(VerifyOutcome.Result.MISMATCH, properties.maxAttempts());
		}
		EmailVerification verification = found.get();
		if (verification.getStatus() == VerificationStatus.LOCKED) {
			return outcome(VerifyOutcome.Result.LOCKED, 0);
		}
		if (verification.isExpired(now)) {
			return outcome(VerifyOutcome.Result.EXPIRED, 0);
		}
		if (!verification.isPending(now)) {
			return outcome(VerifyOutcome.Result.MISMATCH, properties.maxAttempts());
		}
		if (!emailHasher.codeHash(verification.getId(), code).equals(verification.getCodeHash())) {
			if (verification.registerFailure(properties.maxAttempts())) {
				return outcome(VerifyOutcome.Result.LOCKED, 0);
			}
			return outcome(VerifyOutcome.Result.MISMATCH, properties.maxAttempts() - verification.getFailedAttempts());
		}
		verification.verify(now);
		return new VerifyOutcome(VerifyOutcome.Result.VERIFIED,
			new Verified(verification.getId(), verification.getUserId()), 0);
	}

	/**
	 * @throws ServiceException 맞지 않으면 B501(remainingAttempts), 만료면 B502, 정한 횟수만큼 틀렸으면 B503
	 */
	public Verified requireVerified(VerifyOutcome outcome) {
		return switch (outcome.result()) {
			case VERIFIED -> outcome.verified();
			case MISMATCH -> throw ServiceException.withDetails(ErrorCode.VERIFICATION_CODE_MISMATCH,
				Map.of("remainingAttempts", Math.max(0, outcome.remainingAttempts())));
			case EXPIRED -> throw new ServiceException(ErrorCode.VERIFICATION_CODE_EXPIRED);
			case LOCKED -> throw new ServiceException(ErrorCode.VERIFICATION_CODE_LOCKED);
		};
	}

	/**
	 * 맞힌 코드를 가입·재설정에 한 번 쓴다 (research R4).
	 *
	 * @return 맞힌 뒤 정한 시간 안이고 아직 쓰지 않았으면 true
	 */
	public boolean consume(Long verificationId, VerificationPurpose purpose) {
		LocalDateTime now = LocalDateTime.now();
		return emailVerificationWriter.consume(verificationId, purpose, now, now.minus(properties.verifiedTtl()));
	}

	/**
	 * 쿠키의 인증 코드 행을 한 번 쓴다 (research R4). 가입·재설정 제출의 첫 단계다.
	 *
	 * @param verificationId 쿠키에서 읽은 행 id. 쿠키가 없거나 만료·위조면 null
	 * @return 코드를 맞힌 시각 (회원 이메일의 verified_at)
	 * @throws ServiceException 쿠키가 없거나, 맞힌 뒤 정한 시간이 지났거나, 이미 썼으면 가입 A502·재설정 A503
	 */
	public LocalDateTime requireConsumed(@Nullable Long verificationId, VerificationPurpose purpose) {
		ErrorCode expired = switch (purpose) {
			case SIGNUP -> ErrorCode.EMAIL_SIGNUP_EXPIRED;
			case PASSWORD_RESET -> ErrorCode.PASSWORD_RESET_EXPIRED;
			// moa 022: 네이버 가입·코드 연동은 010 대기 쿠키 오류와 같게 A009 (specs/022-naver-login contracts)
			case SOCIAL_EMAIL -> ErrorCode.OAUTH_FAILED;
		};
		if (verificationId == null || !consume(verificationId, purpose)) {
			throw new ServiceException(expired);
		}
		return emailVerificationReader.find(verificationId, purpose)
			.map(EmailVerification::getVerifiedAt)
			.orElseThrow(() -> new ServiceException(expired));
	}

	/** 맞힌 뒤 가입·재설정을 마칠 수 있는 시간 (쿠키 수명) */
	public Duration verifiedTtl() {
		return properties.verifiedTtl();
	}

	/** 메일을 보내지 못했다. 발송 제한에 세지 않는다 */
	public void markSendFailed(Long verificationId) {
		emailVerificationWriter.markSendFailed(verificationId);
	}

	/** 정리기 (FR-021, research R11): 만료됐거나 쓴 지 1일 지난 인증 코드 행을 지운다. 지운 건수 */
	public int deleteFinished(LocalDateTime now) {
		return emailVerificationWriter.deleteFinishedBefore(now.minus(RETENTION));
	}

	private void requireEnabled() {
		if (!authMailSender.enabled()) {
			throw new ServiceException(ErrorCode.EMAIL_DISABLED);
		}
	}

	private static Optional<AuthMail> mailOf(VerificationPurpose purpose, MailKind mailKind) {
		return switch (mailKind) {
			case NONE -> Optional.empty();
			case ALREADY_REGISTERED -> Optional.of(AuthMail.ALREADY_REGISTERED);
			case DELETED_BY_ADMIN -> Optional.of(AuthMail.SIGNUP_BLOCKED_DELETED_BY_ADMIN);
			case CODE -> Optional.of(switch (purpose) {
				case SIGNUP -> AuthMail.SIGNUP_CODE;
				case PASSWORD_RESET -> AuthMail.PASSWORD_RESET_CODE;
				// moa 022: 네이버 이메일 확인 (specs/022-naver-login FR-005)
				case SOCIAL_EMAIL -> AuthMail.SOCIAL_EMAIL_CODE;
			});
		};
	}

	/** 처음 저장할 때의 임시 해시. 행 id가 생긴 뒤 바로 바꾼다 */
	private String placeholder() {
		return emailHasher.codeHash(0L, emailHasher.newCode());
	}

	private static VerifyOutcome outcome(VerifyOutcome.Result result, int remainingAttempts) {
		return new VerifyOutcome(result, null, remainingAttempts);
	}
}
