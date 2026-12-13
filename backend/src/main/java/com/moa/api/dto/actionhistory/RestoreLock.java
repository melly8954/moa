package com.moa.api.dto.actionhistory;

/** 복구 때 잠금 처리 (specs/023-admin-action-history FR-005·FR-006) */
public enum RestoreLock {
	/** 잠금 없음 */
	NONE,
	/** 잠금도 함께 풂 */
	UNLOCKED,
	/** 잠금은 그대로 둠 */
	KEPT
}
