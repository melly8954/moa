package com.moa.api.application.v1.user;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.moa.common.mail.AccountNoticeRequested;
import com.moa.common.mail.AuthMailSender;
import com.moa.common.mail.SuspensionNoticeRequested;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * moa 018 US5: 관리자 지우기·복구가 커밋된 뒤 알림 메일을 따로 보낸다 (specs/018-member-withdrawal FR-024·FR-026, research R15).
 * 019 AuthMailListener와 같은 방식이다. 보내지 못해도 지우기·복구는 이미 커밋돼 되돌리지 않고, 다시 보내지 않는다.
 * 로그에는 메일 종류와 예외 종류만 쓴다: 받는 주소·사유를 남기지 않고, SMTP 예외 문장에는 주소가 들어 있을 수 있다 (FR-028)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccountNoticeMailListener {

	private final AuthMailSender authMailSender;

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onRequested(AccountNoticeRequested event) {
		try {
			authMailSender.sendNotice(event.to(), event.mail(), event.notice());
			log.info("계정 알림 메일을 보냈습니다. mail={}", event.mail());
		} catch (RuntimeException ex) {
			log.warn("계정 알림 메일을 보내지 못했습니다. mail={} error={}", event.mail(), ex.getClass().getSimpleName());
		}
	}

	/**
	 * moa 021: 정지·해제가 커밋된 뒤 알림 메일 (specs/021-member-suspension FR-012, research R9). 보내지 못해도 정지·해제를 되돌리지 않는다.
	 * 로그에는 메일 종류와 예외 종류만 쓴다 (FR-018)
	 */
	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onSuspensionRequested(SuspensionNoticeRequested event) {
		try {
			authMailSender.sendSuspension(event.to(), event.mail(), event.notice());
			log.info("정지 알림 메일을 보냈습니다. mail={}", event.mail());
		} catch (RuntimeException ex) {
			log.warn("정지 알림 메일을 보내지 못했습니다. mail={} error={}", event.mail(), ex.getClass().getSimpleName());
		}
	}
}
