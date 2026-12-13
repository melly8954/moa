package com.moa.support;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import com.moa.common.security.oauth.OAuthIdentity;
import com.moa.common.security.oauth.OAuthProviderClient;
import com.moa.common.security.oauth.SocialProvider;

/**
 * 테스트용 네이버 제공자 (specs/022-naver-login tasks T037). 실제 네이버를 부르지 않는다. 구글 {@link FakeOAuthProviderClient}와 같은 방식이다.
 * 정해 둔 인가 코드 → 정해 둔 신원(이메일 없을 수 있음, 확인되지 않음). 등록하지 않은 코드는 교환 실패(빈 값)다.
 * <p>
 * 기본은 꺼져 있다: 켜 두면 다른 테스트의 제공자 목록(구글만)이 바뀐다. 네이버 테스트가 {@link #setEnabled}로 켜고 {@link #reset}으로 끈다.
 * 테스트 설정에는 app.oauth.naver.*이 없어 실제 NaverOAuthClient는 꺼져 있다.
 */
@Component
public class FakeNaverOAuthProviderClient implements OAuthProviderClient {

	public static final String AUTHORIZATION_ENDPOINT = "https://naver.test/authorize";

	private final Map<String, OAuthIdentity> identities = new ConcurrentHashMap<>();
	private volatile boolean enabled;
	private volatile boolean lastReprompt;

	/** 이 인가 코드로 교환하면 이 신원을 준다. 이메일은 null일 수 있다(제공 미동의) */
	public void register(String code, String subject, String email) {
		identities.put(code, new OAuthIdentity(SocialProvider.NAVER, subject, email, false, null));
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	/** 마지막 인가 주소가 재동의를 요청했는지 */
	public boolean lastReprompt() {
		return lastReprompt;
	}

	public void reset() {
		identities.clear();
		enabled = false;
		lastReprompt = false;
	}

	@Override
	public SocialProvider provider() {
		return SocialProvider.NAVER;
	}

	@Override
	public boolean enabled() {
		return enabled;
	}

	@Override
	public String authorizationUrl(String state, String nonce, String codeChallenge) {
		return authorizationUrl(state, nonce, codeChallenge, false);
	}

	@Override
	public String authorizationUrl(String state, String nonce, String codeChallenge, boolean reprompt) {
		lastReprompt = reprompt;
		return AUTHORIZATION_ENDPOINT + "?state=" + state + (reprompt ? "&auth_type=reprompt" : "");
	}

	@Override
	public Optional<OAuthIdentity> exchange(String code, String codeVerifier, String nonce) {
		return Optional.ofNullable(identities.get(code));
	}
}
