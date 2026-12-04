package com.moa.api.entity.user;

import java.time.LocalDateTime;

import com.moa.common.entity.BaseTimeEntity;
import com.moa.common.entity.HardDelete;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 회원 이메일 (specs/019-basic-signup data-model, research R1). 회원 하나에 하나, 가입 인증·비밀번호 재설정에만 쓴다(FR-002).
 * 이메일은 EmailNormalizer로 정규화한 값이다. 이번 범위에서는 바꾸지 않는다.
 */
@Getter
@Entity
@Table(name = "tb_user_email")
@HardDelete(reason = "회원 하나에 한 행. 탈퇴 파기(018) 때 행을 지운다")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserEmail extends BaseTimeEntity {

	@Id
	@Column(name = "user_id")
	private Long userId;

	@Column(nullable = false)
	private String email;

	@Column(name = "verified_at", nullable = false)
	private LocalDateTime verifiedAt;

	public UserEmail(Long userId, String email, LocalDateTime verifiedAt) {
		this.userId = userId;
		this.email = email;
		this.verifiedAt = verifiedAt;
	}
}
