package com.moa.api.service.user;

import org.springframework.stereotype.Component;

import com.moa.api.dto.user.SuspensionPeriod;

/**
 * 탈퇴 유예가 가장 긴 기간 정지보다 짧으면 서버가 뜨지 않게 한다 (specs/021-member-suspension FR-015, US5-AC5, research R7).
 * 기간 정지 중 탈퇴한 사람의 재가입 제한은 따로 기록하지 않고 유예 중 남는 이메일 점유·소셜 연결로 지킨다(spec D5). 유예가 정지보다 짧으면
 * 정지가 끝나기 전에 파기되어 그 전제가 깨진다.
 */
@Component
public class SuspensionStartupGuard {

	public SuspensionStartupGuard(WithdrawalProperties withdrawalProperties) {
		int longest = SuspensionPeriod.longestTermDays();
		if (withdrawalProperties.graceDays() < longest) {
			throw new IllegalStateException("탈퇴 유예(app.withdrawal.grace-days=" + withdrawalProperties.graceDays()
				+ ")가 가장 긴 기간 정지(" + longest + "일)보다 짧습니다. 유예를 " + longest
				+ "일 이상으로 두세요 (specs/021-member-suspension FR-015)");
		}
	}
}
