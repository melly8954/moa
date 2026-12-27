package com.moa.api.controller.v1.admin.forbiddenword.request;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordFilter;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;

import io.swagger.v3.oas.annotations.media.Schema;

/** 금칙어 목록·내려받기 조건 (specs/025-forbidden-words FR-009·FR-012). 모두 선택 */
public record ForbiddenWordSearchRequest(
	@Schema(description = "키워드 글자 포함 (대소문자 구별 없음)") @Nullable String keyword,
	@Schema(description = "종류") @Nullable ForbiddenWordType type,
	@Schema(description = "처리 방식") @Nullable ForbiddenWordAction action) {

	public ForbiddenWordFilter toFilter() {
		return new ForbiddenWordFilter(keyword, type, action);
	}
}
