package com.moa.api.dto.forbiddenword;

/**
 * 금칙어 수정 결과. 바뀐 것이 없으면 작업 이력을 남기지 않는다 (specs/025-forbidden-words data-model)
 *
 * @param before 바뀌기 전
 * @param after 바뀐 뒤
 */
public record ForbiddenWordUpdate(ForbiddenWordDto before, ForbiddenWordDto after) {

	/** 키워드·종류·처리 방식 중 바뀐 것이 있는가 */
	public boolean changed() {
		return !before.keyword().equals(after.keyword()) || before.type() != after.type()
			|| before.action() != after.action();
	}
}
