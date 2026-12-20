package com.moa.api.dto.actionhistory;

import java.time.LocalDate;

import org.jspecify.annotations.Nullable;

/**
 * 작업 이력 목록의 거르기 조건 (specs/023-admin-action-history FR-011). 모두 선택이고 함께 주면 AND다.
 * 아이디는 작업 때 값과 정확히 같은 것을 찾는다. 아이디는 개인정보라 toString에 넣지 않는다.
 */
public record AdminActionHistoryFilter(@Nullable LocalDate from, @Nullable LocalDate to,
	@Nullable AdminActionType actionType, @Nullable String actorLoginId, @Nullable String targetLoginId,
	@Nullable Long targetUserId) {

	@Override
	public String toString() {
		return "AdminActionHistoryFilter[from=" + from + ", to=" + to + ", actionType=" + actionType
			+ ", targetUserId=" + targetUserId + "]";
	}
}
