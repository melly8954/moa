package com.moa.api.repository.jpa.auth;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.moa.api.entity.auth.EmailVerification;
import com.moa.api.entity.auth.VerificationPurpose;
import com.moa.api.entity.auth.VerificationStatus;

import jakarta.persistence.LockModeType;

public interface EmailVerificationRepository extends JpaRepository<EmailVerification, Long> {

	/** 같은 이메일(쓰임 상관없이)의 가장 최근 행을 잠근다. 발송 간격을 본다 (research R3) */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select v from EmailVerification v where v.emailHash = :emailHash order by v.id desc")
	List<EmailVerification> findLatestForUpdate(@Param("emailHash") String emailHash, Limit limit);

	/** 같은 이메일·쓰임의 가장 최근 행 (코드 확인) */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select v from EmailVerification v where v.emailHash = :emailHash and v.purpose = :purpose "
		+ "order by v.id desc")
	List<EmailVerification> findLatestByPurposeForUpdate(@Param("emailHash") String emailHash,
		@Param("purpose") VerificationPurpose purpose, Limit limit);

	/** 발송 제한에 세는 행 수. 보내지 못한 행은 세지 않는다 (US2-AC3, Edge Cases) */
	@Query("select count(v) from EmailVerification v where v.emailHash = :emailHash and v.createdAt > :since "
		+ "and v.status <> :excluded")
	long countSince(@Param("emailHash") String emailHash, @Param("since") LocalDateTime since,
		@Param("excluded") VerificationStatus excluded);

	/** 같은 이메일·쓰임의 아직 쓸 수 있는 행을 버린다 (US2-AC4) */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update EmailVerification v set v.status = com.moa.api.entity.auth.VerificationStatus.REVOKED "
		+ "where v.emailHash = :emailHash and v.purpose = :purpose and v.status in "
		+ "(com.moa.api.entity.auth.VerificationStatus.PENDING, com.moa.api.entity.auth.VerificationStatus.VERIFIED)")
	int revokeActive(@Param("emailHash") String emailHash, @Param("purpose") VerificationPurpose purpose);

	/**
	 * 맞힌 코드를 가입·재설정에 한 번 쓴다 (research R4). 맞힌 뒤 정한 시간이 지났거나 이미 썼으면 0행이다.
	 */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update EmailVerification v set v.status = com.moa.api.entity.auth.VerificationStatus.CONSUMED, "
		+ "v.consumedAt = :now where v.id = :id and v.purpose = :purpose "
		+ "and v.status = com.moa.api.entity.auth.VerificationStatus.VERIFIED and v.verifiedAt > :verifiedAfter")
	int consume(@Param("id") Long id, @Param("purpose") VerificationPurpose purpose, @Param("now") LocalDateTime now,
		@Param("verifiedAfter") LocalDateTime verifiedAfter);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update EmailVerification v set v.status = com.moa.api.entity.auth.VerificationStatus.SEND_FAILED "
		+ "where v.id = :id")
	int markSendFailed(@Param("id") Long id);

	/** 정리기 (FR-021): 코드가 만료됐거나 쓴 뒤 이 시각이 지난 행. 맞힌 뒤 쓸 수 있는 시간(30분)도 그 전에 끝난다 */
	@Modifying
	@Query("delete from EmailVerification v where v.expiresAt < :before or v.consumedAt < :before")
	int deleteFinishedBefore(@Param("before") LocalDateTime before);

	Optional<EmailVerification> findFirstByIdAndPurpose(Long id, VerificationPurpose purpose);
}
