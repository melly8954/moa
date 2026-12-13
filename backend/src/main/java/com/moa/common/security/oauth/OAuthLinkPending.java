package com.moa.common.security.oauth;

import org.jspecify.annotations.Nullable;

/**
 * moa 010 FR-016: 연동을 기다리는 신원 (oauth_link 쿠키, research R15). 비밀번호를 맞히기 전이라 아직 연결이 없다.
 *
 * @param email 정규화한(공백 제거·소문자) 인증 이메일. 화면·응답에 싣지 않는다
 * @param userId 연동할 회원 ID
 * @param verificationId moa 022: 코드 연동(method CODE)의 확인 행 (SOCIAL_EMAIL). 연동 저장 때 한 번 쓴다. 비밀번호 연동은 null
 * @param method moa 022: 본인 확인 방법. 비밀번호(010 US6) 또는 이메일 코드(022 US3)
 */
public record OAuthLinkPending(SocialProvider provider, String subject, String email, String name, Long userId,
	String next, @Nullable Long verificationId, Method method) {

	/** moa 022: 연동 본인 확인 방법 (specs/022-naver-login plan P4) */
	public enum Method {
		PASSWORD,
		CODE
	}

	public OAuthLinkPending(SocialProvider provider, String subject, String email, String name, Long userId,
		String next) {
		this(provider, subject, email, name, userId, next, null, Method.PASSWORD);
	}

	/** 이메일·식별자가 로그에 찍히지 않게 막는다 */
	@Override
	public String toString() {
		return "OAuthLinkPending[provider=" + provider + ", method=" + method + "]";
	}
}
