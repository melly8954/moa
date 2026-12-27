package com.moa.api.dto.historyexport;

import java.time.LocalDate;

import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moa.api.dto.actionhistory.AdminActionType;
import com.moa.common.purgelog.PurgeTarget;

import tools.jackson.databind.json.JsonMapper;

/**
 * 내려받을 때의 검색 조건 (specs/026-history-export data-model "export_conditions 모양"). 키는 목록 API의 쿼리 이름과 같고,
 * 이력마다 쓰는 키만 채운다. 작업 이력에는 JSON 글로 남긴다(값이 없는 키는 넣지 않는다, 날짜는 yyyy-MM-dd).
 * 아이디는 개인정보라 toString에 넣지 않는다.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ExportConditions(@Nullable LocalDate from, @Nullable LocalDate to,
	@Nullable AdminActionType actionType, @Nullable String actorLoginId, @Nullable String targetLoginId,
	@Nullable Long targetUserId, @Nullable Boolean success, @Nullable String loginId, @Nullable Long userId,
	@Nullable PurgeTarget target) {

	/** 계정 파기 때 조건 속 아이디를 이 값으로 바꾼다 (023 FR-013, research R10) */
	public static final String PURGED_LOGIN_ID = "(파기된 계정)";

	private static final JsonMapper JSON = JsonMapper.builder().build();

	public static ExportConditions actionHistory(@Nullable LocalDate from, @Nullable LocalDate to,
		@Nullable AdminActionType actionType, @Nullable String actorLoginId, @Nullable String targetLoginId,
		@Nullable Long targetUserId) {
		return new ExportConditions(from, to, actionType, actorLoginId, targetLoginId, targetUserId, null, null, null,
			null);
	}

	public static ExportConditions loginHistory(@Nullable LocalDate from, @Nullable LocalDate to,
		@Nullable Boolean success, @Nullable String loginId, @Nullable Long userId) {
		return new ExportConditions(from, to, null, null, null, null, success, blankToNull(loginId), userId, null);
	}

	public static ExportConditions purgeLog(@Nullable LocalDate from, @Nullable LocalDate to,
		@Nullable PurgeTarget target) {
		return new ExportConditions(from, to, null, null, null, null, null, null, null, target);
	}

	/** 작업 이력에 남길 JSON 글. 조건이 없으면 {} */
	public String toJson() {
		return JSON.writeValueAsString(this);
	}

	/** 작업 이력의 JSON 글을 다시 읽는다. 모르는 키는 무시한다 */
	public static ExportConditions fromJson(String json) {
		return JSON.readerFor(ExportConditions.class)
			.without(tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
			.readValue(json);
	}

	private static @Nullable String blankToNull(@Nullable String value) {
		return value == null || value.isBlank() ? null : value;
	}

	@Override
	public String toString() {
		return "ExportConditions[from=" + from + ", to=" + to + ", actionType=" + actionType + ", targetUserId="
			+ targetUserId + ", success=" + success + ", userId=" + userId + ", target=" + target + "]";
	}
}
