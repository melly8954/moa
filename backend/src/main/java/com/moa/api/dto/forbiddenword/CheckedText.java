package com.moa.api.dto.forbiddenword;

import org.jspecify.annotations.Nullable;

/**
 * 금칙어 검사에 넘기는 칸 하나 (specs/025-forbidden-words FR-002). 글은 개인정보일 수 있어 toString에 넣지 않는다
 *
 * @param field 칸 오류에 쓸 요청 칸 이름
 * @param value 글 (null이면 검사하지 않는다)
 */
public record CheckedText(String field, @Nullable String value) {

	@Override
	public String toString() {
		return "CheckedText[field=" + field + "]";
	}
}
