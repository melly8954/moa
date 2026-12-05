package com.moa.api.service.user;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Component;

import com.moa.api.entity.user.EmailClaim;
import com.moa.api.repository.reader.user.EmailClaimReader;
import com.moa.api.repository.reader.user.UserEmailReader;
import com.moa.api.repository.writer.user.EmailClaimWriter;

import lombok.RequiredArgsConstructor;

/**
 * 이메일 점유 (specs/019-basic-signup research R2, data-model "이메일 점유"). 회원 이메일(019)과 소셜 계정 연결(010)을
 * 통틀어 한 이메일은 한 회원만 쓴다. 두 가입이 함께 쓰므로 Service가 아닌 부품으로 둔다(Service는 다른 Service를 부르지 않는다).
 * 부르는 쪽의 트랜잭션에서 부른다. 점유에 실패하면 그 트랜잭션은 되돌려야 한다.
 */
@Component
@RequiredArgsConstructor
public class EmailClaims {

	private static final String CONSTRAINT = "uk_email_claim_email_hash";

	private final EmailClaimReader emailClaimReader;
	private final EmailClaimWriter emailClaimWriter;
	private final UserEmailReader userEmailReader;

	/**
	 * 그 이메일을 쓰는 회원.
	 *
	 * @param memberEmail 그 회원의 회원 이메일(019)이 이 이메일이면 true, 소셜 연결로만 쓰면 false (B506·B507 가르기)
	 */
	public record Owner(Long userId, boolean memberEmail) {
	}

	/** @param normalizedEmail EmailNormalizer로 정규화한 이메일 */
	public Optional<Owner> ownerOf(String normalizedEmail) {
		return emailClaimReader.findByEmailHash(EmailNormalizer.sha256Hex(normalizedEmail))
			.map(claim -> new Owner(claim.getUserId(), userEmailReader.findByUserId(claim.getUserId())
				.map(email -> email.getEmail().equals(normalizedEmail))
				.orElse(false)));
	}

	/**
	 * 이 회원이 이메일을 점유한다. 이미 이 회원 것이면 아무것도 하지 않는다.
	 *
	 * @return 다른 회원이 이미 점유했으면 false (부르는 쪽이 트랜잭션을 되돌리고 오류를 고른다)
	 */
	public boolean claim(Long userId, String normalizedEmail) {
		String hash = EmailNormalizer.sha256Hex(normalizedEmail);
		Optional<EmailClaim> existing = emailClaimReader.findByEmailHash(hash);
		if (existing.isPresent()) {
			return existing.get().getUserId().equals(userId);
		}
		try {
			emailClaimWriter.save(new EmailClaim(hash, userId, LocalDateTime.now()));
			return true;
		} catch (DataIntegrityViolationException ex) {
			if (mentions(ex)) {
				return false;
			}
			throw ex;
		} catch (PessimisticLockingFailureException ex) {
			// 같은 이메일을 다른 가입(이메일 가입·소셜 가입)이 함께 점유하다 교착·잠금 대기로 이 트랜잭션이 밀려났다.
			// 상대가 점유하므로 유일 위반과 같게 본다. 부르는 쪽이 B506·A015(409)로 알리고 트랜잭션을 되돌린다 (SC-002)
			return false;
		}
	}

	/**
	 * 이 회원의 점유를 푼다. 그 회원이 그 이메일을 더 쓰지 않을 때 부른다 (010 US5 연결 해제).
	 */
	public void release(Long userId, String normalizedEmail) {
		emailClaimWriter.delete(userId, EmailNormalizer.sha256Hex(normalizedEmail));
	}

	private static boolean mentions(Throwable ex) {
		for (Throwable cause = ex; cause != null && cause.getCause() != cause; cause = cause.getCause()) {
			if (cause.getMessage() != null && cause.getMessage().contains(CONSTRAINT)) {
				return true;
			}
		}
		return false;
	}
}
