package com.moa.api.dto.user;

import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.entity.user.UserSuspensionHistory;

/**
 * 정지 하나 (specs/021-member-suspension contracts/suspension-api.md). 사유는 개인정보라 toString에 넣지 않는다 (FR-018).
 *
 * @param endsAt 끝 시각. 영구면 null
 */
public record SuspensionDto(Long historyId, SuspensionType type, SuspensionPeriod period, LocalDateTime startedAt,
	@Nullable LocalDateTime endsAt, String reason) {

	public static SuspensionDto from(UserSuspensionHistory history) {
		return new SuspensionDto(history.getId(), history.getType(), history.getPeriod(), history.getStartedAt(),
			history.getEndsAt(), history.getReason());
	}

	public boolean isPermanent() {
		return endsAt == null;
	}

	@Override
	public String toString() {
		return "SuspensionDto[historyId=" + historyId + ", type=" + type + ", period=" + period + ", reason=***]";
	}
}
