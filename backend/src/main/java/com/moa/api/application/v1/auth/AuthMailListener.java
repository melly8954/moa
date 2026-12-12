package com.moa.api.application.v1.auth;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.moa.api.service.auth.EmailVerificationService;
import com.moa.common.mail.AuthMailRequested;
import com.moa.common.mail.AuthMailSender;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 인증 코드 행이 커밋된 뒤 메일을 따로 보낸다 (specs/019-basic-signup research R5).
 * 요청은 메일을 기다리지 않으므로 응답 시간으로 계정 유무가 드러나지 않는다 (FR-014, SC-004).
 * 보내지 못하면 그 행을 SEND_FAILED로 바꿔 발송 제한에 세지 않는다. 로그에는 종류와 예외 종류만 쓴다:
 * SMTP 예외 문장에는 받는 주소가 들어 있을 수 있다 (FR-020).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthMailListener {

	private final AuthMailSender authMailSender;
	private final EmailVerificationService emailVerificationService;

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void onRequested(AuthMailRequested event) {
		try {
			// moa 018: 관리자 삭제 안내는 계정 알림 모양으로 보낸다 (018 US5-AC14)
			if (event.notice() != null) {
				authMailSender.sendNotice(event.to(), event.mail(), event.notice());
			} else {
				authMailSender.send(event.to(), event.mail(), event.code());
			}
			log.info("인증 메일을 보냈습니다. mail={}", event.mail());
		} catch (RuntimeException ex) {
			emailVerificationService.markSendFailed(event.verificationId());
			log.warn("인증 메일을 보내지 못했습니다. mail={} error={}", event.mail(), ex.getClass().getSimpleName());
		}
	}
}
