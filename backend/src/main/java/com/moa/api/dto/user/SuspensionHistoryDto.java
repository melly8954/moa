package com.moa.api.dto.user;

import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;

/**
 * 정지 이력 한 줄 (specs/021-member-suspension contracts/suspension-api.md "정지 이력"). 사유는 toString에 넣지 않는다.
 *
 * @param suspendedByName 정지한 관리자 이름. 그 계정을 읽을 수 없으면 null
 * @param endType 끝난 방법. 지금 걸린 정지면 null. EXPIRED는 읽을 때 정한다
 * @param endedByName 풀거나 바꾼 관리자 이름. 저절로 끝났거나 읽을 수 없으면 null
 */
public record SuspensionHistoryDto(Long id, SuspensionType type, SuspensionPeriod period, LocalDateTime startedAt,
	@Nullable LocalDateTime endsAt, String reason, Long suspendedById, @Nullable String suspendedByName,
	@Nullable SuspensionEndType endType, @Nullable LocalDateTime endedAt, @Nullable Long endedById,
	@Nullable String endedByName) {

	@Override
	public String toString() {
		return "SuspensionHistoryDto[id=" + id + ", type=" + type + ", period=" + period + ", endType=" + endType
			+ ", reason=***]";
	}
}
