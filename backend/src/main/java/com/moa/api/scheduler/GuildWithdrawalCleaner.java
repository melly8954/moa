package com.moa.api.scheduler;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.moa.api.application.v1.guild.GuildApplication;
import com.moa.common.audit.SystemActor;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 탈퇴했는데 길드원 행, 대기 신청, 대기 초대가 남은 회원을 매일 다시 정리한다 (specs/024-guild FR-021).
 * 탈퇴 리스너(GuildWithdrawalListener)가 실패한 경우를 치운다. 파티 정리(05:15) 다음, 파기(05:20) 앞인 05:17에 돈다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GuildWithdrawalCleaner {

	private final GuildApplication guildApplication;

	@Scheduled(cron = "${app.guild.withdrawal-cleanup-cron:0 17 5 * * *}",
		zone = "${app.withdrawal.cleanup-zone:Asia/Seoul}")
	public void cleanUp() {
		List<Long> userIds = guildApplication.findWithdrawalLeftovers();
		int cleaned = 0;
		for (Long userId : userIds) {
			try {
				SystemActor.run(() -> guildApplication.leaveByWithdrawal(userId));
				cleaned++;
			} catch (RuntimeException e) {
				log.error("탈퇴한 회원의 길드 정리에 실패했습니다: userId={}", userId, e);
			}
		}
		log.info("탈퇴한 회원 {}명의 남은 길드원·신청·초대를 정리했습니다.", cleaned);
	}
}
