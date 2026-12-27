package com.moa.api.dto.user;

/**
 * moa 018 US6: "파기 예정 계정"의 상태 (specs/018-member-withdrawal FR-031, 2026-12-27).
 */
public enum PurgePendingStatus {
	/** 탈퇴 예정: 스스로 탈퇴, 30일 뒤 파기 */
	WITHDRAWAL,
	/** 삭제 예정: 관리자가 지운 회원, 30일 뒤 파기 */
	DELETION,
	/** 삭제됨 · 파기 안 함: 관리자가 지운 관리자 계정 (FR-019) */
	DELETED_NOT_PURGED
}
