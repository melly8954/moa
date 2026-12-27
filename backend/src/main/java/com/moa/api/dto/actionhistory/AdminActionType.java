package com.moa.api.dto.actionhistory;

/** 관리자 작업 종류 (specs/023-admin-action-history FR-001) */
public enum AdminActionType {
	/** 정지되지 않은 계정을 정지 */
	SUSPEND,
	/** 정지된 계정의 정지를 바꿈 */
	SUSPENSION_CHANGE,
	/** 관리자가 정지를 풂 */
	SUSPENSION_RELEASE,
	/** 관리자 삭제 (하나씩, 한꺼번에) */
	ADMIN_DELETE,
	/** 관리자가 지운 계정을 복구 */
	RESTORE,
	/** 잠기지 않은 계정을 잠금 */
	LOCK,
	/** 잠긴 계정의 잠금을 풂 */
	UNLOCK,
	/** 로그인 실패로 잠긴 계정의 잠금을 관리자가 풂 (specs/019-basic-signup FR-026, 2026-12-27) */
	LOGIN_FAILURE_UNLOCK,
	/** 회원이 스스로 탈퇴 신청. 작업자 = 회원 본인 (specs/018-member-withdrawal FR-033, 2026-12-27) */
	WITHDRAWAL_REQUEST,
	/** 탈퇴 취소. 회원이 다시 로그인해 복구(작업자 = 본인)하거나 관리자가 복구 (018 FR-032·FR-033, 2026-12-27) */
	WITHDRAWAL_CANCEL,
	/** 금칙어 추가. 대상 계정 없음 (specs/025-forbidden-words FR-014, 2026-12-27) */
	FORBIDDEN_WORD_CREATE,
	/** 금칙어 수정. 대상 계정 없음 (025 FR-014) */
	FORBIDDEN_WORD_UPDATE,
	/** 금칙어 삭제. 대상 계정 없음 (025 FR-014) */
	FORBIDDEN_WORD_DELETE,
	/** 금칙어 일괄 등록. 대상 계정 없음 (025 FR-014) */
	FORBIDDEN_WORD_BULK_CREATE,
	/** 이력 내려받기 (엑셀·PDF). 대상 계정 없음 (specs/026-history-export FR-009, 2026-12-27) */
	HISTORY_EXPORT
}
