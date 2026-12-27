package com.moa.api.dto.forbiddenword;

/** 금칙어 종류 (specs/025-forbidden-words FR-001). 컨트롤러가 쓰므로 dto에 둔다 */
public enum ForbiddenWordType {
	/** 욕설: 다섯 칸에서 막거나 가린다 (FR-004) */
	PROFANITY,
	/** 예약어: 닉네임 전체가 같으면 막는다 */
	RESERVED,
	/** 예외 단어: 그 안에서 걸린 욕설은 통과한다 (FR-005). 처리 방식이 없다 */
	EXCEPTION
}
