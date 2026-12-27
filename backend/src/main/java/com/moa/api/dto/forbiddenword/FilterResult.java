package com.moa.api.dto.forbiddenword;

import java.util.Map;

import org.jspecify.annotations.Nullable;

/**
 * 금칙어 검사를 통과한 글. 가리기 욕설은 가린 글이고, 걸리지 않았으면 넘긴 글 그대로다 (specs/025-forbidden-words FR-006)
 */
public record FilterResult(Map<String, @Nullable String> values) {

	/** 그 칸의 저장할 글 */
	public @Nullable String valueOf(String field) {
		return values.get(field);
	}

	@Override
	public String toString() {
		return "FilterResult[fields=" + values.keySet() + "]";
	}
}
