package com.moa.common.mail;

/**
 * 인증 메일 종류 (specs/019-basic-signup research R5).
 */
public enum AuthMail {
	/** 가입 인증 코드 */
	SIGNUP_CODE,
	/** 가입 코드 대신 "이미 가입돼 있다" 안내 (FR-005, US5-AC6) */
	ALREADY_REGISTERED,
	/** moa 018: 가입 코드 대신 "관리자가 삭제한 계정이고 완전 삭제 전까지 문의하면 복구할 수 있다" 안내 (018 US5-AC14, 2026-12-13) */
	SIGNUP_BLOCKED_DELETED_BY_ADMIN,
	/** 비밀번호 재설정 코드 */
	PASSWORD_RESET_CODE,
	/** moa 022: 네이버로 처음 로그인할 때 이메일 확인 코드 (specs/022-naver-login FR-005) */
	SOCIAL_EMAIL_CODE,
	/** moa 018 US5: 관리자가 계정을 탈퇴 처리했다는 알림 (FR-024) */
	ACCOUNT_DELETED_BY_ADMIN,
	/** moa 018 US5: 관리자가 계정을 복구했다는 알림 (FR-026) */
	ACCOUNT_RESTORED_BY_ADMIN,
	/** moa 018: 복구했지만 관리자 잠금이 남아 아직 로그인할 수 없다는 알림 (018 US5-AC15, 2026-12-13) */
	ACCOUNT_RESTORED_STILL_LOCKED,
	/** moa 018 US6: 관리자가 탈퇴 신청을 취소했다 (specs/018-member-withdrawal FR-032, 2026-12-27) */
	ACCOUNT_WITHDRAWAL_CANCELED_BY_ADMIN,
	/** moa 018 US6: 관리자가 탈퇴 신청을 취소했지만 관리자 잠금이 남았다 (US6-AC5) */
	ACCOUNT_WITHDRAWAL_CANCELED_STILL_LOCKED,
	/** moa 021: 관리자가 계정을 정지했다(바꾸기 포함)는 알림 (specs/021-member-suspension FR-012) */
	ACCOUNT_SUSPENDED,
	/** moa 021: 관리자가 정지를 풀었다는 알림. 기간이 지나 저절로 끝날 때는 보내지 않는다 (spec D7) */
	ACCOUNT_SUSPENSION_RELEASED
}
