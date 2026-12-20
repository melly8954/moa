package com.moa.api.scheduler;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.moa.api.application.v1.actionhistory.AdminActionHistoryApplication;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 보관 기간(기본 365일)이 지난 관리자 작업 이력을 매일 지운다 (specs/023-admin-action-history FR-012, research R6).
 * 서버 시간대와 상관없이 cleanup-zone(기본 Asia/Seoul)의 04:55에 돈다. 여러 서버에서 같이 돌아도 결과가 같다. 지운 수만 로그에 남긴다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminActionHistoryCleaner {

	private final AdminActionHistoryApplication adminActionHistoryApplication;

	@Value("${app.admin-action-history.retention-days:365}")
	private int retentionDays;

	@Scheduled(cron = "${app.admin-action-history.cleanup-cron:0 55 4 * * *}",
		zone = "${app.admin-action-history.cleanup-zone:Asia/Seoul}")
	public void deleteExpired() {
		log.info("보관 기간이 지난 관리자 작업 이력 {}개를 지웠습니다.", adminActionHistoryApplication.deleteExpired(retentionDays));
	}
}
