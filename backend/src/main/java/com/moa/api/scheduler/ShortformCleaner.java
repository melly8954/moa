package com.moa.api.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.moa.api.application.v1.shortform.ShortformApplication;
import com.moa.common.audit.SystemActor;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 숏폼 정리 (specs/015-game-shortform FR-003, FR-015). 멈춘 처리를 실패로 바꾸고(5분마다), 지난 조회·한도 기록과
 * 파기된 회원의 숏폼을 지운다(매일).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ShortformCleaner {

	private final ShortformApplication shortformApplication;

	@Scheduled(fixedDelayString = "${app.shortform.stuck-check-delay:5m}", initialDelayString = "1m")
	public void failStuck() {
		int failed = SystemActor.call(shortformApplication::failStuck);
		if (failed > 0) {
			log.warn("처리가 멈춘 숏폼을 실패로 바꿨습니다: {}개", failed);
		}
	}

	@Scheduled(cron = "${app.shortform.cleanup-cron:0 20 4 * * *}", zone = "${app.shortform.zone:Asia/Seoul}")
	public void cleanUp() {
		int records = SystemActor.call(shortformApplication::purgeRecords);
		int purged = SystemActor.call(shortformApplication::deleteOfPurgedUsers);
		log.info("숏폼 정리: 기록 {}건, 파기 회원 숏폼 {}개", records, purged);
	}
}
