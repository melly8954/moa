package com.moa.api.application.v1.guild;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.moa.api.dto.user.MemberWithdrawnEvent;
import com.moa.common.audit.SystemActor;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 회원이 탈퇴하면 속한 길드에서 모두 나가고 대기 신청과 받은 초대를 취소한다 (specs/024-guild FR-021).
 * 탈퇴가 커밋된 뒤 새 트랜잭션에서 돈다. 실패해도 탈퇴는 그대로이고 GuildWithdrawalCleaner가 매일 다시 정리한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GuildWithdrawalListener {

	private final GuildApplication guildApplication;

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onWithdrawn(MemberWithdrawnEvent event) {
		try {
			SystemActor.run(() -> guildApplication.leaveByWithdrawal(event.userId()));
		} catch (RuntimeException e) {
			log.error("탈퇴한 회원의 길드 정리에 실패했습니다. 정리기가 다시 합니다: userId={}", event.userId(), e);
		}
	}
}
