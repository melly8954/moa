package com.moa.api.dto.forbiddenword;

/** 금칙어 처리 방식 (specs/025-forbidden-words FR-001). 예외 단어는 없다 */
public enum ForbiddenWordAction {
	/** 막기: 저장하지 않고 V001 */
	BLOCK,
	/** 가리기: 걸린 부분을 *로 바꿔 저장 (닉네임은 막는다) */
	MASK
}
