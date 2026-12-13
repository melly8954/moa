package com.moa.common.security.oauth;

/**
 * moa 022: 이메일을 확인하지 않는 제공자(네이버)로 처음 들어와 코드 확인을 기다리는 신원 (oauth_email 쿠키,
 * specs/022-naver-login plan P3, data-model). 회원·연결·점유는 아직 없다.
 *
 * @param email 정규화한(공백 제거·소문자) 제공자 이메일. 확인되지 않았다
 * @param next 로그인 뒤 돌아갈 주소. {@link OAuthNextPath}로 거른 값이거나 null
 */
public record OAuthEmailPending(SocialProvider provider, String subject, String email, String next) {

	/** 이메일·식별자가 로그에 찍히지 않게 막는다 */
	@Override
	public String toString() {
		return "OAuthEmailPending[provider=" + provider + "]";
	}
}
