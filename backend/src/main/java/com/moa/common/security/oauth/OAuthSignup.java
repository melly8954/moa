package com.moa.common.security.oauth;

import org.jspecify.annotations.Nullable;

/**
 * 가입 확인을 통과하고 닉네임·약관을 기다리는 신원 (oauth_signup 쿠키, research R5). 회원은 아직 없다.
 *
 * @param email 정규화한(공백 제거·소문자) 인증 이메일
 * @param verificationId moa 022: 이메일을 확인하지 않는 제공자(네이버)가 moa 코드로 확인한 행 (SOCIAL_EMAIL). 가입 저장 때 한 번 쓴다.
 *     구글은 null (specs/022-naver-login plan P3)
 */
public record OAuthSignup(SocialProvider provider, String subject, String email, String name, String next,
	@Nullable Long verificationId) {

	public OAuthSignup(SocialProvider provider, String subject, String email, String name, String next) {
		this(provider, subject, email, name, next, null);
	}

	/** 이메일·식별자가 로그에 찍히지 않게 막는다 */
	@Override
	public String toString() {
		return "OAuthSignup[provider=" + provider + "]";
	}
}
