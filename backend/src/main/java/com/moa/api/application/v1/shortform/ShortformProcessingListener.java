package com.moa.api.application.v1.shortform;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.moa.api.dto.shortform.ShortformUploaded;
import com.moa.api.service.shortform.ShortformService;
import com.moa.common.audit.SystemActor;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 올린 숏폼을 커밋 뒤 비동기로 압축한다 (specs/015-game-shortform research R2). 압축은 트랜잭션 밖에서 하고,
 * 결과 반영만 짧은 트랜잭션으로 한다. 서버가 도중에 꺼지면 정리기가 실패로 바꾼다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ShortformProcessingListener {

	private final ShortformService shortformService;
	private final ShortformApplication shortformApplication;

	@Async(ShortformExecutorConfig.EXECUTOR)
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onUploaded(ShortformUploaded event) {
		Long id = event.shortformId();
		try {
			String key = shortformService.storageKey(id).orElse(null);
			if (key == null) {
				return;
			}
			Boolean hd = shortformService.transcode(id).orElse(null);
			SystemActor.run(() -> shortformApplication.finishProcessing(id, key, hd));
		} catch (RuntimeException ex) {
			log.error("숏폼 처리를 마치지 못했습니다. 정리기가 실패로 바꿉니다: shortformId={}", id, ex);
		}
	}
}
