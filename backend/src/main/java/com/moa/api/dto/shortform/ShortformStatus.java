package com.moa.api.dto.shortform;

/** 숏폼 상태 (specs/015-game-shortform FR-003). 처리 중·실패는 올린 사람에게만 보인다 */
public enum ShortformStatus {
	PROCESSING,
	READY,
	FAILED
}
