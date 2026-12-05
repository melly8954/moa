package com.moa.api.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.moa.api.application.v1.auth.AuthRecordCleanupApplication;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 만료됐거나 쓴 지 1일 지난 이메일 인증 코드를 매일 지운다 (specs/019-basic-signup FR-021, research R11).
 * 서버 시간대와 상관없이 cleanup-zone(기본 Asia/Seoul)의 04:50에 돈다. 로그에는 건수만 남긴다(이메일·코드·해시 없음).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailVerificationCleaner {

	private final AuthRecordCleanupApplication authRecordCleanupApplication;

	@Scheduled(cron = "${app.email-verification.cleanup-cron:0 50 4 * * *}",
		zone = "${app.email-verification.cleanup-zone:Asia/Seoul}")
	public void deleteFinished() {
		log.info("만료됐거나 쓴 이메일 인증 코드 {}건을 지웠습니다.", authRecordCleanupApplication.deleteFinishedVerifications());
	}
}
