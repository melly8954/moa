package com.moa.api.service.user;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 탈퇴 유예가 가장 긴 기간 정지보다 짧으면 서버가 뜨지 않는다 (specs/021-member-suspension US5-AC5, FR-015) */
class SuspensionStartupGuardTest {

	@Test
	@DisplayName("US5-AC5 탈퇴 유예가 30일보다 짧으면 시작하지 않고 이유(유예가 가장 긴 기간 정지보다 짧다)를 남긴다")
	void shortGraceStopsStartup() {
		assertThatThrownBy(() -> new SuspensionStartupGuard(new WithdrawalProperties(29)))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("grace-days=29")
			.hasMessageContaining("가장 긴 기간 정지(30일)보다 짧습니다");
		assertThatCode(() -> new SuspensionStartupGuard(new WithdrawalProperties(30))).doesNotThrowAnyException();
	}
}
