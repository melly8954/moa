package com.moa.api.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.moa.api.application.v1.forbiddenword.ForbiddenWordAdminApplication;

import lombok.RequiredArgsConstructor;

/**
 * 모든 서버가 금칙어 묶음을 주기적으로 다시 읽는다 (specs/025-forbidden-words SC-003 1분 안, research R6).
 * 바꾼 서버는 커밋 뒤 바로 읽고(ForbiddenWordReloadListener), 여러 대일 때 다른 서버는 이 주기로 따라온다.
 */
@Component
@RequiredArgsConstructor
public class ForbiddenWordReloader {

	private final ForbiddenWordAdminApplication forbiddenWordAdminApplication;

	@Scheduled(fixedDelayString = "${app.forbidden-word.reload-delay:30s}",
		initialDelayString = "${app.forbidden-word.reload-delay:30s}")
	public void reload() {
		forbiddenWordAdminApplication.reload();
	}
}
