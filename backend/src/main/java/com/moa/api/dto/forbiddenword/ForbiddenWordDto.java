package com.moa.api.dto.forbiddenword;

import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.entity.forbiddenword.ForbiddenWord;

/** 금칙어 한 줄 (specs/025-forbidden-words FR-009) */
public record ForbiddenWordDto(Long id, String keyword, String compareKey, ForbiddenWordType type,
	@Nullable ForbiddenWordAction action, LocalDateTime updatedAt) {

	public static ForbiddenWordDto from(ForbiddenWord word) {
		return new ForbiddenWordDto(word.getId(), word.getKeyword(), word.getCompareKey(), word.getType(),
			word.getAction(), word.getUpdatedAt());
	}
}
