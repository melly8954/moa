package com.moa.api.entity.auth;

/**
 * 인증 요청에 보낸 메일 (specs/019-basic-signup research R3). 메일을 보내지 않아도 행을 넣어 계정 유무가 드러나지 않게 한다.
 */
public enum MailKind {
	/** 인증 코드 메일 */
	CODE,
	/** 가입 코드 대신 "이미 가입돼 있다" 안내 메일 (FR-005, US5-AC6) */
	ALREADY_REGISTERED,
	/** 보내지 않음 (재설정의 대상 없는 이메일, FR-014) */
	NONE
}
