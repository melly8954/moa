package com.moa.api.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.moa.api.application.v1.auth.AuthRecordCleanupApplication;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 마지막 시도 뒤 1일 지난 로그인 실패 기록을 매일 지운다 (specs/019-basic-signup FR-021, research R11).
 * 서버 시간대와 상관없이 cleanup-zone(기본 Asia/Seoul)의 04:55에 돈다. 로그에는 건수만 남긴다(아이디 없음).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginFailureCleaner {

	private final AuthRecordCleanupApplication authRecordCleanupApplication;

	@Scheduled(cron = "${app.login-failure.cleanup-cron:0 55 4 * * *}",
		zone = "${app.login-failure.cleanup-zone:Asia/Seoul}")
	public void deleteStale() {
		log.info("오래된 로그인 실패 기록 {}건을 지웠습니다.", authRecordCleanupApplication.deleteStaleLoginFailures());
	}
}
