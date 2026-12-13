package com.moa.api.application.v1.actionhistory.query;

import java.time.LocalDate;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.actionhistory.AdminActionHistoryFilter;
import com.moa.api.dto.actionhistory.AdminActionType;

/**
 * 작업 이력 검색 조건 (specs/023-admin-action-history FR-011). 모두 선택이고 함께 주면 AND다.
 *
 * @param from 시작일 (포함)
 * @param to 종료일 (포함, 그날 끝까지)
 * @param actorLoginId 작업 때 작업자 아이디와 정확히 같음
 * @param targetLoginId 작업 때 대상 아이디와 정확히 같음
 * @param targetUserId 대상 계정 ID (드로어 링크)
 */
public record AdminActionHistoryQuery(@Nullable LocalDate from, @Nullable LocalDate to,
	@Nullable AdminActionType actionType, @Nullable String actorLoginId, @Nullable String targetLoginId,
	@Nullable Long targetUserId) {

	public AdminActionHistoryFilter toFilter() {
		return new AdminActionHistoryFilter(from, to, actionType, actorLoginId, targetLoginId, targetUserId);
	}

	/** 아이디는 개인정보라 toString에 넣지 않는다 */
	@Override
	public String toString() {
		return toFilter().toString();
	}
}
