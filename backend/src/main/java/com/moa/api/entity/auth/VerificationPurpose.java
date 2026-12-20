package com.moa.api.entity.auth;

/**
 * 이메일 인증 코드의 쓰임 (specs/019-basic-signup data-model). 다른 쓰임의 코드는 통하지 않는다 (FR-007).
 */
public enum VerificationPurpose {
	/** 가입 인증 */
	SIGNUP,
	/** 비밀번호 재설정 */
	PASSWORD_RESET,
	/** moa 022: 이메일을 확인하지 않는 제공자(네이버)로 처음 로그인할 때 이메일 확인 (specs/022-naver-login FR-005) */
	SOCIAL_EMAIL
}
