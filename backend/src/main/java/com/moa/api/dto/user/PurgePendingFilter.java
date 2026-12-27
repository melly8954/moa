package com.moa.api.dto.user;

/**
 * moa 018 US6: "파기 예정 계정" 상태 거르기 (specs/018-member-withdrawal FR-031, 2026-12-27).
 */
public enum PurgePendingFilter {
	/** 스스로 탈퇴한 회원만 */
	WITHDRAWAL,
	/** 관리자가 지운 계정만 (지운 관리자 계정 포함) */
	DELETION
}
