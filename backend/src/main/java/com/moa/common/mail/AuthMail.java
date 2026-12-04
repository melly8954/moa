package com.moa.common.mail;

/**
 * 인증 메일 종류 (specs/019-basic-signup research R5).
 */
public enum AuthMail {
	/** 가입 인증 코드 */
	SIGNUP_CODE,
	/** 가입 코드 대신 "이미 가입돼 있다" 안내 (FR-005, US5-AC6) */
	ALREADY_REGISTERED,
	/** 비밀번호 재설정 코드 */
	PASSWORD_RESET_CODE
}
