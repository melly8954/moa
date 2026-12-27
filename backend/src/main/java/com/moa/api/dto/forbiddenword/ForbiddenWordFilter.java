package com.moa.api.dto.forbiddenword;

import org.jspecify.annotations.Nullable;

/**
 * 금칙어 목록·내려받기 조건 (specs/025-forbidden-words FR-009·FR-012). 모두 선택이고 함께 주면 AND
 *
 * @param keyword 키워드 글자 포함 (대소문자 구별 없음)
 */
public record ForbiddenWordFilter(@Nullable String keyword, @Nullable ForbiddenWordType type,
	@Nullable ForbiddenWordAction action) {
}
