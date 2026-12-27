package com.moa.api.application.v1.forbiddenword;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.moa.api.dto.forbiddenword.ForbiddenWordsChangedEvent;

import lombok.RequiredArgsConstructor;

/**
 * 검사 묶음을 시작할 때 읽고, 관리 작업이 커밋되면 바로 다시 읽는다 (specs/025-forbidden-words FR-013, research R6).
 * 다른 서버는 ForbiddenWordReloader가 30초마다 다시 읽는다.
 */
@Component
@RequiredArgsConstructor
public class ForbiddenWordReloadListener {

	private final ForbiddenWordAdminApplication forbiddenWordAdminApplication;

	@EventListener(ApplicationReadyEvent.class)
	public void onReady() {
		forbiddenWordAdminApplication.reload();
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onChanged(ForbiddenWordsChangedEvent event) {
		forbiddenWordAdminApplication.reload();
	}
}
