package com.moa.api.controller.v1.admin.actionhistory.request;

import java.time.LocalDate;

import org.jspecify.annotations.Nullable;
import org.springframework.format.annotation.DateTimeFormat;

import com.moa.api.application.v1.actionhistory.query.AdminActionHistoryQuery;
import com.moa.api.dto.actionhistory.AdminActionType;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 작업 이력 검색 조건 (쿼리 파라미터). 모두 선택이고 함께 주면 AND. 아이디는 작업 때 값과 정확히 같은 것을 찾는다.
 * 아이디는 개인정보라 toString에 넣지 않는다.
 */
@Schema(description = "작업 이력 검색 조건")
public record AdminActionHistorySearchRequest(
	@Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "시작일 (포함)",
		example = "2026-12-01") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @Nullable LocalDate from,
	@Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "종료일 (포함, 그날 끝까지). from보다 이르면 V001",
		example = "2026-12-31") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @Nullable LocalDate to,
	@Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED,
		description = "작업 종류. 없으면 전체") @Nullable AdminActionType actionType,
	@Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED,
		description = "작업 때 작업자 아이디 (정확히 같음)") @Nullable String actorLoginId,
	@Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED,
		description = "작업 때 대상 아이디 (정확히 같음)") @Nullable String targetLoginId,
	@Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED,
		description = "대상 계정 ID (사용자 관리 드로어 링크)") @Nullable Long targetUserId) {

	/** 빈 아이디 칸은 조건이 없는 것으로 본다 */
	public AdminActionHistoryQuery toQuery() {
		return new AdminActionHistoryQuery(from, to, actionType, blankToNull(actorLoginId), blankToNull(targetLoginId),
			targetUserId);
	}

	private static @Nullable String blankToNull(@Nullable String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}

	@Override
	public String toString() {
		return "AdminActionHistorySearchRequest[from=" + from + ", to=" + to + ", actionType=" + actionType
			+ ", targetUserId=" + targetUserId + "]";
	}
}
