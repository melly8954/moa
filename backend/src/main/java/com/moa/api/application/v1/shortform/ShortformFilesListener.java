package com.moa.api.application.v1.shortform;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.moa.api.dto.shortform.ShortformFilesDeleted;

import lombok.RequiredArgsConstructor;

/**
 * 숏폼 행을 지운 트랜잭션이 커밋된 뒤 파일을 지운다 (specs/015-game-shortform FR-015). 되돌려진 지우기에서
 * 파일만 사라지지 않게 한다.
 */
@Component
@RequiredArgsConstructor
public class ShortformFilesListener {

	private final ShortformApplication shortformApplication;

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onDeleted(ShortformFilesDeleted event) {
		shortformApplication.deleteFiles(event.storageKeys());
	}
}
