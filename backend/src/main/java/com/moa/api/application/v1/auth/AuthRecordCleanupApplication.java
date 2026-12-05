package com.moa.api.application.v1.auth;

import java.time.LocalDateTime;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.moa.api.service.auth.EmailVerificationService;
import com.moa.api.service.auth.LoginFailureService;
import com.moa.common.purgelog.PersonalDataPurgedEvent;
import com.moa.common.purgelog.PurgeTarget;

import lombok.RequiredArgsConstructor;

/**
 * moa 019 FR-021: 인증 코드와 로그인 실패 기록 정리 (specs/019-basic-signup research R11, tasks T043).
 * 정리기가 부른다. 지운 건수를 같은 트랜잭션에서 파기 이력으로 남긴다 (specs/013-purge-log). 여러 서버에서 같이 돌아도 결과가 같다.
 */
@Component
@RequiredArgsConstructor
public class AuthRecordCleanupApplication {

	private final EmailVerificationService emailVerificationService;
	private final LoginFailureService loginFailureService;
	private final ApplicationEventPublisher eventPublisher;

	/** 만료됐거나 쓴 지 1일 지난 인증 코드를 지운다. 지운 건수 */
	@Transactional
	public int deleteFinishedVerifications() {
		int deleted = emailVerificationService.deleteFinished(LocalDateTime.now());
		eventPublisher.publishEvent(PersonalDataPurgedEvent.byScheduler(PurgeTarget.EMAIL_VERIFICATION, deleted));
		return deleted;
	}

	/** 마지막 시도 뒤 1일 지난 로그인 실패 기록을 지운다. 지운 건수 */
	@Transactional
	public int deleteStaleLoginFailures() {
		int deleted = loginFailureService.deleteStale(LocalDateTime.now());
		eventPublisher.publishEvent(PersonalDataPurgedEvent.byScheduler(PurgeTarget.LOGIN_FAILURE, deleted));
		return deleted;
	}
}
