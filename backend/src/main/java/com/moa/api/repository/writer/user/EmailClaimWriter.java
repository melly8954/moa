package com.moa.api.repository.writer.user;

import org.springframework.stereotype.Component;

import com.moa.api.entity.user.EmailClaim;
import com.moa.api.repository.jpa.user.EmailClaimRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class EmailClaimWriter {

	private final EmailClaimRepository repository;

	/** 유일 제약(uk_email_claim_email_hash) 위반을 바로 알도록 flush한다 */
	public EmailClaim save(EmailClaim claim) {
		return repository.saveAndFlush(claim);
	}

	public int delete(Long userId, String emailHash) {
		return repository.deleteByUserIdAndEmailHash(userId, emailHash);
	}
}
