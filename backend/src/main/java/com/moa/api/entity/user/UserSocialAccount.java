package com.moa.api.entity.user;

import java.time.LocalDateTime;

import com.moa.common.entity.HardDelete;
import com.moa.common.security.oauth.SocialProvider;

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
 * 외부(소셜) 계정 연결 (specs/010-social-login data-model). 회원 하나에 제공자마다 하나.
 * 이메일·제공자 이름은 연결 때 값 그대로 두고 바꾸지 않는다 (Edge Cases).
 */
@Getter
@Entity
@Table(name = "tb_user_social_account")
@HardDelete(reason = "연결 해제(FR-006)는 행을 지운다. 이력이 아니다")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserSocialAccount {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private SocialProvider provider;

	@Column(nullable = false)
	private String subject;

	/** moa 022: 제공자가 이메일을 주지 않으면 NULL (네이버 계정 관리 탭 연결, specs/022-naver-login US5-AC5) */
	private String email;

	/**
	 * moa 022: 이메일이 확인된 것인지. 구글은 제공자 인증, 네이버는 moa 코드 확인이거나 이 회원의 점유 이메일과 같을 때 참.
	 * 거짓이면 이메일 점유·019 주인 판단·018/021 알림 주소에 쓰지 않는다 (specs/022-naver-login FR-010, data-model)
	 */
	@Column(name = "email_verified", nullable = false)
	private boolean emailVerified;

	@Column(name = "display_name", length = 100)
	private String displayName;

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	/** 제공자가 인증한 이메일(구글)의 연결 */
	public UserSocialAccount(Long userId, SocialProvider provider, String subject, String email, String displayName,
		LocalDateTime createdAt) {
		this(userId, provider, subject, email, true, displayName, createdAt);
	}

	/** moa 022: 이메일 확인 여부를 정해 만든다 */
	public UserSocialAccount(Long userId, SocialProvider provider, String subject, String email,
		boolean emailVerified, String displayName, LocalDateTime createdAt) {
		this.emailVerified = emailVerified;
		this.userId = userId;
		this.provider = provider;
		this.subject = subject;
		this.email = email;
		this.displayName = displayName;
		this.createdAt = createdAt;
	}
}
