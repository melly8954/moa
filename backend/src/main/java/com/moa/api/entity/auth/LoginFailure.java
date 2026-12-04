package com.moa.api.entity.auth;

import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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
 * 로그인 실패 기록 (specs/019-basic-signup data-model, research R6). 입력한 아이디마다 한 행이고 회원과 잇지 않는다.
 * 쓰기는 원자적 native 쿼리(LoginFailureRepository)로 한다. 이 엔터티는 읽기와 ddl validate용이다.
 */
@Getter
@Entity
@Table(name = "tb_login_failure")
@HardDelete(reason = "로그인에 성공하면 지우고, 마지막 실패 뒤 1일 지나면 정리기가 지운다")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoginFailure {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "login_key", nullable = false, length = 50)
	private String loginKey;

	@JdbcTypeCode(SqlTypes.TINYINT)
	@Column(name = "failed_count", nullable = false)
	private int failedCount;

	@Column(name = "last_failed_at", nullable = false)
	private LocalDateTime lastFailedAt;

	@Column(name = "locked_until")
	private LocalDateTime lockedUntil;
}
