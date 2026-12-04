package com.moa.api.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import com.moa.api.entity.auth.LoginFailure;
import com.moa.api.repository.writer.auth.LoginFailureWriter;
import com.moa.api.service.auth.LoginFailureService.Attempt;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;

/**
 * 로그인 실패 임시 잠금의 셈 (specs/019-basic-signup research R6·R7, tasks T035). DB 동작(행 잠금·REQUIRES_NEW)은
 * LoginLockAcceptanceTest가 본다.
 */
class LoginFailureServiceTest {

	private static final String KEY = "kim_user";

	private final LoginFailureWriter writer = mock(LoginFailureWriter.class);
	private final LoginFailureService service = new LoginFailureService(writer, mock(ApplicationEventPublisher.class));

	@Test
	@DisplayName("R6 실패 키는 앞뒤 공백을 지우고 소문자로, 50자까지다")
	void keyIsNormalized() {
		assertThat(LoginFailureService.keyOf("  Kim_User ")).isEqualTo(KEY);
		assertThat(LoginFailureService.keyOf("A".repeat(60))).isEqualTo("a".repeat(50));
		assertThat(LoginFailureService.keyOf(null)).isEmpty();
	}

	@Test
	@DisplayName("SC-003 앞선 시도가 이미 5번이면(다섯째가 아직 확인 중) 세지 않고 지금 15분 잠근다")
	void sixthConcurrentAttemptLocksWithoutCounting() {
		givenRow(5, null);

		Attempt attempt = service.reserve(KEY);

		assertThat(attempt.lockedUntil()).isAfter(LocalDateTime.now().plusMinutes(14));
		verify(writer).write(eq(KEY), eq(5), any(), eq(attempt.lockedUntil()));
		assertThatThrownBy(() -> service.requireNotLocked(KEY, attempt)).isInstanceOfSatisfying(
			ServiceException.class,
			ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.LOGIN_TEMPORARILY_LOCKED));
	}

	@Test
	@DisplayName("US4-AC4 잠금이 지났으면 0부터 다시 센다")
	void expiredLockStartsOver() {
		givenRow(5, LocalDateTime.now().minusSeconds(1));

		Attempt attempt = service.reserve(KEY);

		assertThat(attempt.count()).isEqualTo(1);
		assertThat(attempt.lockedUntil()).isNull();
		verify(writer).write(eq(KEY), eq(1), any(), isNull());
	}

	@Test
	@DisplayName("US4-AC2 다섯째로 틀리면 15분 잠그고 A501로 바꾼다. 넷째까지는 원래 오류(A006) 그대로다")
	void fifthWrongPasswordLocks() {
		ServiceException wrong = new ServiceException(ErrorCode.INVALID_CREDENTIALS);

		LocalDateTime fourth = service.recordFailure(new Attempt(KEY, 4, null), wrong);
		LocalDateTime fifth = service.recordFailure(new Attempt(KEY, 5, null), wrong);

		assertThat(fourth).isNull();
		assertThat(service.failure(fourth, wrong)).isSameAs(wrong);
		assertThat(fifth).isAfter(LocalDateTime.now().plusMinutes(14));
		assertThat(service.failure(fifth, wrong)).isInstanceOfSatisfying(ServiceException.class,
			ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.LOGIN_TEMPORARILY_LOCKED));
	}

	@Test
	@DisplayName("R7 비밀번호를 맞힌 뒤의 실패(관리자 잠금 A007)는 비밀번호 맞히기가 아니라 실패 기록을 지운다")
	void passwordMatchedFailureClears() {
		LocalDateTime lockedUntil = service.recordFailure(new Attempt(KEY, 5, null),
			new ServiceException(ErrorCode.ACCOUNT_LOCKED));

		assertThat(lockedUntil).isNull();
		verify(writer).delete(KEY);
		verify(writer, never()).write(any(), anyInt(), any(), any());
	}

	private void givenRow(int failedCount, LocalDateTime lockedUntil) {
		LoginFailure row = mock(LoginFailure.class);
		when(row.getFailedCount()).thenReturn(failedCount);
		when(row.getLockedUntil()).thenReturn(lockedUntil);
		when(writer.lock(eq(KEY), any())).thenReturn(row);
	}
}
