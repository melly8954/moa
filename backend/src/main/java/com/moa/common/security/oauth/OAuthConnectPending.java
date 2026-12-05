package com.moa.common.security.oauth;

/**
 * moa 010 US5: 연결 대기 (oauth_connect 쿠키, specs/010-social-login data-model, research R6, 결정 D9).
 * LINK 콜백이 제공자 신원과 연결을 시작한 회원을 담고, 계정 관리 탭의 로그인한 complete가 회원을 맞춰 본 뒤 연결한다.
 * 이메일·subject가 들어 있으므로 로그에 찍히지 않게 toString을 막는다
 *
 * @param email 정규화한 제공자 이메일 (제공자가 인증한 것)
 * @param userId 연결을 시작한 회원
 */
public record OAuthConnectPending(SocialProvider provider, String subject, String email, String name, Long userId) {

	@Override
	public String toString() {
		return "OAuthConnectPending[provider=" + provider + "]";
	}
}
