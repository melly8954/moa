package com.moa.api.dto.user;

import java.time.LocalDateTime;
import java.util.Arrays;

import org.jspecify.annotations.Nullable;

/**
 * 회원 정지 기간 (specs/021-member-suspension FR-003). 끝 시각 = 시작 + 일수 × 24시간 (spec 가정).
 * 가장 긴 기간 정지는 탈퇴 유예보다 길 수 없다 (FR-015, {@code SuspensionStartupGuard}).
 */
public enum SuspensionPeriod {
	DAYS_1(1),
	DAYS_3(3),
	DAYS_7(7),
	DAYS_30(30),
	/** 관리자가 풀 때까지 */
	PERMANENT(null);

	private final @Nullable Integer days;

	SuspensionPeriod(@Nullable Integer days) {
		this.days = days;
	}

	public boolean isPermanent() {
		return days == null;
	}

	/** @return 끝 시각. 영구면 null */
	public @Nullable LocalDateTime endsAt(LocalDateTime startedAt) {
		return days == null ? null : startedAt.plusDays(days);
	}

	/** 가장 긴 기간 정지의 일수 (영구 빼고). 탈퇴 유예 기간이 이보다 짧으면 서버가 뜨지 않는다 (FR-015) */
	public static int longestTermDays() {
		return Arrays.stream(values()).filter(period -> period.days != null).mapToInt(period -> period.days).max()
			.orElseThrow();
	}
}
