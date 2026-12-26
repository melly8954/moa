package com.moa.api.service.auth;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import com.moa.api.entity.auth.LoginFailure;
import com.moa.api.repository.reader.auth.LoginFailureReader;
import com.moa.api.repository.writer.auth.LoginFailureWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.response.ApiTimes;
import com.moa.common.security.LoginAttemptedEvent;

import lombok.RequiredArgsConstructor;

/**
 * 로그인 실패 임시 잠금 (specs/019-basic-signup FR-015~FR-017, research R6·R7). 같은 아이디로 연속 5번 틀리면 15분 잠근다.
 * 역할을 가리지 않는다: 관리자·운영자 계정도 같다 (FR-015). 없는 아이디도 센다 (회원 행과 잇지 않는다).
 * <p>
 * 트랜잭션은 부르는 Application(AuthTokenApplication, PasswordResetApplication)이 연다 (트랜잭션 경계는 Application,
 * ArchitectureTest). 로그인에서는 단계마다 REQUIRES_NEW 템플릿으로 따로 커밋해, 바깥에 트랜잭션이 생겨도 기록이 롤백되지 않는다.
 * 비밀번호를 보기 전에 시도를 먼저 세고 커밋하고, 앞선 시도가 이미 5번이면 비밀번호를 보지 않고 잠가,
 * 동시에 여러 요청을 보내도 비밀번호 확인이 15분에 5번을 넘지 못한다 (SC-003).
 * 오류는 트랜잭션을 되돌리므로 각 단계는 결과를 돌려주고, 던지는 일은 커밋 뒤 {@link #requireNotLocked}·{@link #failure}가 한다.
 */
@Service
@RequiredArgsConstructor
public class LoginFailureService {

	public static final int MAX_FAILURES = 5;
	public static final Duration LOCK_DURATION = Duration.ofMinutes(15);
	/** 정리기가 남기는 기간 (FR-021) */
	static final Duration RETENTION = Duration.ofDays(1);
	/** tb_login_failure.login_key 길이 */
	private static final int KEY_LENGTH = 50;
	/**
	 * 비밀번호를 맞힌 뒤의 실패 (관리자 잠금, 탈퇴 유예, 파기 대기, moa 018 관리자가 지운 계정, moa 021 접속 차단 정지). 비밀번호
	 * 맞히기가 아니므로 실패 기록을 지운다 (R7 순서 3, specs/018-member-withdrawal research R18, specs/021-member-suspension R5)
	 */
	private static final Set<String> PASSWORD_MATCHED = Set.of(ErrorCode.ACCOUNT_LOCKED.getCode(),
		ErrorCode.ACCOUNT_WITHDRAWN.getCode(), ErrorCode.ACCOUNT_PURGE_PENDING.getCode(),
		ErrorCode.ACCOUNT_DELETED_BY_ADMIN.getCode(), ErrorCode.ACCOUNT_SUSPENDED.getCode());

	private final LoginFailureWriter loginFailureWriter;
	private final ApplicationEventPublisher eventPublisher;
	// 2026-12-27: 관리자 화면의 잠금 상태 (FR-026)
	private final LoginFailureReader loginFailureReader;

	/**
	 * 이 시도를 센 결과.
	 *
	 * @param count 이 시도를 포함해 센 연속 시도 수. 잠금 중이면 세지 않아 0
	 * @param lockedUntil 잠금 중이면 풀리는 시각, 아니면 null
	 */
	public record Attempt(String loginKey, int count, @Nullable LocalDateTime lockedUntil) {
	}

	/** 실패 키: 앞뒤 공백을 지우고 소문자로, 50자까지 (로그인 조회는 대소문자를 가리지 않는다) */
	public static String keyOf(@Nullable String loginId) {
		String key = loginId == null ? "" : loginId.strip().toLowerCase(Locale.ROOT);
		return key.length() > KEY_LENGTH ? key.substring(0, KEY_LENGTH) : key;
	}

	/**
	 * 비밀번호를 보기 전에 이 시도를 센다 (R7 순서 1). 행을 잠그고(같은 아이디의 동시 시도는 차례를 기다린다)
	 * 잠금 중이면 세지 않고, 잠금이 지났으면 0부터 다시 센다. 앞선 시도가 이미 5번(다섯째가 아직 확인 중)이면 지금 15분 잠근다.
	 * 부르는 쪽이 이 트랜잭션을 바로 커밋한다 (행 잠금은 그때 풀린다. 비밀번호 확인 동안에는 잡지 않는다).
	 */
	public Attempt reserve(String loginId) {
		String key = keyOf(loginId);
		LocalDateTime now = LocalDateTime.now();
		LoginFailure failure = loginFailureWriter.lock(key, now);
		LocalDateTime lockedUntil = failure.getLockedUntil();
		if (lockedUntil != null && lockedUntil.isAfter(now)) {
			return new Attempt(key, 0, lockedUntil);
		}
		int previous = lockedUntil == null ? failure.getFailedCount() : 0;
		if (previous >= MAX_FAILURES) {
			// 다섯째 시도가 아직 비밀번호 확인 중이다(잠금을 적기 전). 비밀번호를 보지 않고 지금 잠근다 (SC-003)
			LocalDateTime until = now.plus(LOCK_DURATION);
			loginFailureWriter.write(key, previous, now, until);
			return new Attempt(key, 0, until);
		}
		int count = previous + 1;
		loginFailureWriter.write(key, count, now, null);
		return new Attempt(key, count, null);
	}

	/**
	 * 잠금 중이면 접속 이력에 A501을 남기고 던진다. {@link #reserve}를 커밋한 뒤 부른다.
	 *
	 * @throws ServiceException 잠금 중이면 A501(details.lockedUntil)
	 */
	public void requireNotLocked(String loginId, Attempt attempt) {
		if (attempt.lockedUntil() != null) {
			eventPublisher.publishEvent(
				LoginAttemptedEvent.failed(loginId, ErrorCode.LOGIN_TEMPORARILY_LOCKED.getCode()));
			throw locked(attempt.lockedUntil());
		}
	}

	/**
	 * 인증이 실패한 뒤의 기록 (R7 순서 2·3). 비밀번호가 틀렸고 센 값이 5 이상이면 15분 잠그고 그 시각을 돌려준다.
	 * 비밀번호를 맞힌 뒤의 실패(관리자 잠금·탈퇴)면 실패 기록을 지운다. 접속 이력은 인증이 이미 남겼다(틀림은 A006).
	 *
	 * @return 이번에 잠갔으면 풀리는 시각, 아니면 null
	 */
	public @Nullable LocalDateTime recordFailure(Attempt attempt, RuntimeException failure) {
		String code = failure instanceof ServiceException ex ? ex.getErrorCode().getCode() : null;
		if (ErrorCode.INVALID_CREDENTIALS.getCode().equals(code) && attempt.count() >= MAX_FAILURES) {
			LocalDateTime now = LocalDateTime.now();
			LocalDateTime lockedUntil = now.plus(LOCK_DURATION);
			loginFailureWriter.write(attempt.loginKey(), attempt.count(), now, lockedUntil);
			return lockedUntil;
		}
		if (code != null && PASSWORD_MATCHED.contains(code)) {
			loginFailureWriter.delete(attempt.loginKey());
		}
		return null;
	}

	/**
	 * 인증 실패 뒤 응답할 오류. 이번에 잠갔으면 A501, 아니면 인증이 던진 오류 그대로다 (복구 쿠키가 붙는 A401 포함).
	 * {@link #recordFailure}를 커밋한 뒤 부른다.
	 */
	public RuntimeException failure(@Nullable LocalDateTime lockedUntil, RuntimeException failure) {
		return lockedUntil == null ? failure : locked(lockedUntil);
	}

	/** 비밀번호를 맞혔거나 재설정으로 비밀번호를 바꿨다. 실패 횟수와 임시 잠금을 푼다 (R7 순서 3, FR-016) */
	public void clear(String loginId) {
		loginFailureWriter.delete(keyOf(loginId));
	}

	/**
	 * 관리자 화면의 잠금 상태 (FR-026, 2026-12-27). 그 아이디가 지금 잠겼으면 풀리는 시각, 아니면 null이다.
	 * 기록이 없거나, 몇 번 틀렸지만 잠기지 않았거나, 풀리는 시각이 지났으면 잠기지 않은 것이다 (US7-AC4·AC5)
	 */
	public @Nullable LocalDateTime lockedUntil(String loginId, LocalDateTime now) {
		return loginFailureReader.findByLoginKey(keyOf(loginId))
			.map(LoginFailure::getLockedUntil)
			.filter(until -> until.isAfter(now))
			.orElse(null);
	}

	/**
	 * 관리자가 로그인 실패 잠금을 푼다 (FR-026, 2026-12-27). 행을 잠가 읽고, 잠겼으면 지운다(실패 횟수 0).
	 * 잠기지 않았으면 아무것도 바꾸지 않는다. 동시에 두 번 풀면 뒤의 것은 행이 없어 B509다
	 *
	 * @throws ServiceException 잠기지 않았으면 B509
	 */
	public void release(String loginId, LocalDateTime now) {
		String key = keyOf(loginId);
		boolean locked = loginFailureWriter.lockExisting(key)
			.map(LoginFailure::getLockedUntil)
			.filter(until -> until.isAfter(now))
			.isPresent();
		if (!locked) {
			throw new ServiceException(ErrorCode.LOGIN_FAILURE_NOT_LOCKED);
		}
		loginFailureWriter.delete(key);
	}

	/** 정리기 (FR-021, research R11): 마지막 시도 뒤 1일 지난 실패 기록을 지운다. 지운 건수 */
	public int deleteStale(LocalDateTime now) {
		return loginFailureWriter.deleteLastFailedBefore(now.minus(RETENTION));
	}

	private static ServiceException locked(LocalDateTime lockedUntil) {
		return ServiceException.withDetails(ErrorCode.LOGIN_TEMPORARILY_LOCKED,
			Map.of("lockedUntil", String.valueOf(ApiTimes.of(lockedUntil))));
	}
}
