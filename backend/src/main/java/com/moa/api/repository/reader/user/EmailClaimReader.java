package com.moa.api.repository.reader.user;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.moa.api.entity.user.EmailClaim;
import com.moa.api.repository.jpa.user.EmailClaimRepository;

import lombok.RequiredArgsConstructor;

/**
 * 이메일 점유 조회 (specs/019-basic-signup research R2).
 */
@Component
@RequiredArgsConstructor
public class EmailClaimReader {

	private final EmailClaimRepository repository;

	/** @param emailHash EmailNormalizer.sha256Hex */
	public Optional<EmailClaim> findByEmailHash(String emailHash) {
		return repository.findByEmailHash(emailHash);
	}
}
