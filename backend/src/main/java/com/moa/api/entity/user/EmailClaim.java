package com.moa.api.entity.user;

import java.time.LocalDateTime;

import com.moa.common.entity.HardDelete;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 이메일 점유 (specs/019-basic-signup data-model, research R2). 이메일 하나에 한 행이고 그 이메일을 쓰는 회원을 가리킨다.
 * 회원 이메일과 소셜 계정 연결은 만들기 전에 먼저 점유한다. 유일성은 uk_email_claim_email_hash가 지킨다.
 */
@Getter
@Entity
@Table(name = "tb_email_claim")
@HardDelete(reason = "쓰는 동안만 둔다. 파기(018)·소셜 연결 해제(010 US5) 때 지운다")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmailClaim {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** EmailNormalizer.sha256Hex(정규화 이메일). MariaDB SHA2(email, 256)과 같은 값 */
	@Column(name = "email_hash", nullable = false, length = 64)
	private String emailHash;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	public EmailClaim(String emailHash, Long userId, LocalDateTime createdAt) {
		this.emailHash = emailHash;
		this.userId = userId;
		this.createdAt = createdAt;
	}
}
