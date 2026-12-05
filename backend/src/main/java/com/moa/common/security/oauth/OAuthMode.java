package com.moa.common.security.oauth;

/**
 * 인가를 시작한 목적. moa 010 US5: 연결(LINK)은 마이페이지 계정 관리 탭에서 로그인한 회원이 시작한다 (FR-006, 결정 D9)
 */
public enum OAuthMode {
	LOGIN,
	LINK
}
