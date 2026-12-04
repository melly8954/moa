package com.moa.api.entity.auth;

import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.moa.common.entity.HardDelete;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 이메일 인증 코드 (specs/019-basic-signup data-model, research R3). 요청마다 한 행. 이메일 원문은 두지 않는다.
 * 메일을 보내지 않는 요청도 아무도 모르는 코드의 해시로 행을 넣어 만료·잠김·발송 제한이 계정 유무와 상관없이 같게 한다.
 */
@Getter
@Entity
@Table(name = "tb_email_verification")
@HardDelete(reason = "쓰거나 만료된 지 1일 지나면 정리기가 지운다. 이력이 아니다")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmailVerification {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "email_hash", nullable = false, length = 64)
	private String emailHash;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private VerificationPurpose purpose;

	@Enumerated(EnumType.STRING)
	@Column(name = "mail_kind", nullable = false, length = 20)
	private MailKind mailKind;

	@Column(name = "user_id")
	private Long userId;

	/** 행 id가 있어야 만들 수 있으므로 처음 저장 뒤 정한다 (EmailHasher.codeHash) */
	@Column(name = "code_hash", nullable = false, length = 64)
	private String codeHash;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private VerificationStatus status;

	@JdbcTypeCode(SqlTypes.TINYINT)
	@Column(name = "failed_attempts", nullable = false)
	private int failedAttempts;

	@Column(name = "expires_at", nullable = false)
	private LocalDateTime expiresAt;

	@Column(name = "verified_at")
	private LocalDateTime verifiedAt;

	@Column(name = "consumed_at")
	private LocalDateTime consumedAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	/**
	 * @param placeholderHash 처음 저장할 때의 임시 해시. 저장 뒤 {@link #assignCodeHash}로 바꾼다
	 */
	public EmailVerification(String emailHash, VerificationPurpose purpose, MailKind mailKind, Long userId,
		String placeholderHash, LocalDateTime createdAt, LocalDateTime expiresAt) {
		this.emailHash = emailHash;
		this.purpose = purpose;
		this.mailKind = mailKind;
		this.userId = userId;
		this.codeHash = placeholderHash;
		this.status = VerificationStatus.PENDING;
		this.failedAttempts = 0;
		this.createdAt = createdAt;
		this.expiresAt = expiresAt;
	}

	public void assignCodeHash(String codeHash) {
		this.codeHash = codeHash;
	}

	/** 아직 맞혀 볼 수 있는 코드인지 */
	public boolean isPending(LocalDateTime now) {
		return status == VerificationStatus.PENDING && expiresAt.isAfter(now);
	}

	public boolean isExpired(LocalDateTime now) {
		return status == VerificationStatus.PENDING && !expiresAt.isAfter(now);
	}

	/** 같은 이메일·쓰임의 새 요청이 왔다. 맞히기 전이거나 맞혔지만 아직 쓰지 않은 행만 버린다 */
	public void revoke() {
		if (status == VerificationStatus.PENDING || status == VerificationStatus.VERIFIED) {
			status = VerificationStatus.REVOKED;
		}
	}

	public void verify(LocalDateTime now) {
		status = VerificationStatus.VERIFIED;
		verifiedAt = now;
	}

	/**
	 * 틀린 시도를 센다.
	 *
	 * @return 이번으로 잠겼으면 true
	 */
	public boolean registerFailure(int maxAttempts) {
		failedAttempts++;
		if (failedAttempts >= maxAttempts) {
			status = VerificationStatus.LOCKED;
			return true;
		}
		return false;
	}

	public void markSendFailed() {
		status = VerificationStatus.SEND_FAILED;
	}
}
