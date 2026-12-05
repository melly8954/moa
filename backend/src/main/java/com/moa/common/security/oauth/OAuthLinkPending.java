package com.moa.common.security.oauth;

/**
 * moa 010 FR-016: 연동을 기다리는 신원 (oauth_link 쿠키, research R15). 비밀번호를 맞히기 전이라 아직 연결이 없다.
 *
 * @param email 정규화한(공백 제거·소문자) 인증 이메일. 화면·응답에 싣지 않는다
 * @param userId 연동할 기본 회원 ID
 */
public record OAuthLinkPending(SocialProvider provider, String subject, String email, String name, Long userId,
	String next) {
}
