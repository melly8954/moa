package com.moa.api.repository.reader.auth;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import com.moa.api.entity.auth.EmailVerification;
import com.moa.api.entity.auth.VerificationPurpose;
import com.moa.api.entity.auth.VerificationStatus;
import com.moa.api.repository.jpa.auth.EmailVerificationRepository;

import lombok.RequiredArgsConstructor;

/**
 * 이메일 인증 코드 조회 (specs/019-basic-signup research R3). 잠그는 조회는 트랜잭션 안에서 부른다.
 */
@Component
@RequiredArgsConstructor
public class EmailVerificationReader {

	private final EmailVerificationRepository repository;

	/** 같은 이메일의 가장 최근 행 (쓰임 상관없이, 발송 간격) */
	public Optional<EmailVerification> findLatestForUpdate(String emailHash) {
		return repository.findLatestForUpdate(emailHash, Limit.of(1)).stream().findFirst();
	}

	/** 같은 이메일·쓰임의 가장 최근 행 (코드 확인) */
	public Optional<EmailVerification> findLatestForUpdate(String emailHash, VerificationPurpose purpose) {
		return repository.findLatestByPurposeForUpdate(emailHash, purpose, Limit.of(1)).stream().findFirst();
	}

	/** since 뒤에 넣은 행 수. 보내지 못한 행은 세지 않는다 */
	public long countSince(String emailHash, LocalDateTime since) {
		return repository.countSince(emailHash, since, VerificationStatus.SEND_FAILED);
	}

	public Optional<EmailVerification> find(Long id, VerificationPurpose purpose) {
		return repository.findFirstByIdAndPurpose(id, purpose);
	}
}
