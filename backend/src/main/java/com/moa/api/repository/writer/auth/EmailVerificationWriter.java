package com.moa.api.repository.writer.auth;

import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import com.moa.api.entity.auth.EmailVerification;
import com.moa.api.entity.auth.VerificationPurpose;
import com.moa.api.repository.jpa.auth.EmailVerificationRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class EmailVerificationWriter {

	private final EmailVerificationRepository repository;

	/** id가 바로 필요하다(코드 해시). flush한다 */
	public EmailVerification save(EmailVerification verification) {
		return repository.saveAndFlush(verification);
	}

	public int revokeActive(String emailHash, VerificationPurpose purpose) {
		return repository.revokeActive(emailHash, purpose);
	}

	/** @return 한 번 쓰기에 성공했으면 true (research R4) */
	public boolean consume(Long id, VerificationPurpose purpose, LocalDateTime now, LocalDateTime verifiedAfter) {
		return repository.consume(id, purpose, now, verifiedAfter) == 1;
	}

	public void markSendFailed(Long id) {
		repository.markSendFailed(id);
	}

	public int deleteFinishedBefore(LocalDateTime before) {
		return repository.deleteFinishedBefore(before);
	}
}
