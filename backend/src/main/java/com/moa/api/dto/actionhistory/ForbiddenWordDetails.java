package com.moa.api.dto.actionhistory;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordDto;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;

/**
 * 작업 이력의 금칙어 칸 (specs/025-forbidden-words FR-014, data-model "작업 종류별로 채우는 칸"). 금칙어 작업이 아니면 모두 null이다.
 * 키워드는 개인정보가 아니다.
 */
public record ForbiddenWordDetails(@Nullable String keyword, @Nullable ForbiddenWordType type,
	@Nullable ForbiddenWordAction action, @Nullable String previousKeyword, @Nullable ForbiddenWordType previousType,
	@Nullable ForbiddenWordAction previousAction, @Nullable Integer bulkCreatedCount,
	@Nullable Integer bulkSkippedCount) {

	public static final ForbiddenWordDetails NONE = new ForbiddenWordDetails(null, null, null, null, null, null, null,
		null);

	/** 추가·삭제: 그 키워드·종류·처리 방식 */
	public static ForbiddenWordDetails of(ForbiddenWordDto word) {
		return new ForbiddenWordDetails(word.keyword(), word.type(), word.action(), null, null, null, null, null);
	}

	/** 수정: 바뀐 뒤와 바뀌기 전 */
	public static ForbiddenWordDetails changed(ForbiddenWordDto after, ForbiddenWordDto before) {
		return new ForbiddenWordDetails(after.keyword(), after.type(), after.action(), before.keyword(), before.type(),
			before.action(), null, null);
	}

	/** 일괄 등록: 고른 종류·처리 방식과 등록 수·건너뛴 수 (키워드는 비운다) */
	public static ForbiddenWordDetails bulk(ForbiddenWordType type, @Nullable ForbiddenWordAction action, int created,
		int skipped) {
		return new ForbiddenWordDetails(null, type, action, null, null, null, created, skipped);
	}
}
