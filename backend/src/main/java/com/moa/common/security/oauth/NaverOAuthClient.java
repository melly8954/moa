package com.moa.common.security.oauth;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * moa 022: 네이버 로그인 OAuth 2.0 인가 코드 → 토큰 → 프로필 조회 (specs/022-naver-login plan P1, research R1).
 * <p>
 * OIDC(id_token)는 쓰지 않는다. 이메일은 어차피 프로필 조회로만 오고, id_token의 sub가 프로필 id와 같은지 문서에 없다.
 * 식별자는 프로필의 {@code response.id}(앱마다 다른 값), 이메일은 {@code response.email}(연락처 이메일, 확인되지 않음)이다.
 * 이름·별명은 받지 않는다(spec FR-002). 이 엔드포인트는 nonce·PKCE를 쓰지 않는다. 요청 위조는 oauth_state 쿠키 대조가 막는다.
 * 접근 토큰은 이 메서드 안에서만 쓰고 버린다(spec FR-013). 실패는 빈 값과 로그(이유·예외 종류·HTTP 상태만)다.
 */
@Component
public class NaverOAuthClient implements OAuthProviderClient {

	static final String AUTHORIZATION_ENDPOINT = "https://nid.naver.com/oauth2.0/authorize";
	static final String TOKEN_ENDPOINT = "https://nid.naver.com/oauth2.0/token";
	static final String PROFILE_ENDPOINT = "https://openapi.naver.com/v1/nid/me";
	private static final Duration TIMEOUT = Duration.ofSeconds(5);
	private static final String SUCCESS = "00";

	private static final Logger log = LoggerFactory.getLogger(NaverOAuthClient.class);

	private final OAuthProperties.Client settings;
	private final RestClient restClient;

	@Autowired
	public NaverOAuthClient(OAuthProperties properties) {
		this(properties, defaultRestClient());
	}

	/** 테스트가 MockRestServiceServer를 묶은 RestClient를 준다 */
	NaverOAuthClient(OAuthProperties properties, RestClient restClient) {
		this.settings = properties.naver();
		this.restClient = restClient;
	}

	private static RestClient defaultRestClient() {
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
			HttpClient.newBuilder().connectTimeout(TIMEOUT).build());
		requestFactory.setReadTimeout(TIMEOUT);
		return RestClient.builder().requestFactory(requestFactory).build();
	}

	@Override
	public SocialProvider provider() {
		return SocialProvider.NAVER;
	}

	@Override
	public boolean enabled() {
		return settings.enabled();
	}

	@Override
	public String authorizationUrl(String state, String nonce, String codeChallenge) {
		return authorizationUrl(state, nonce, codeChallenge, false);
	}

	/** 재동의면 auth_type=reprompt (research R1 devguide 4.1.5) */
	@Override
	public String authorizationUrl(String state, String nonce, String codeChallenge, boolean reprompt) {
		UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(AUTHORIZATION_ENDPOINT)
			.queryParam("response_type", "code")
			.queryParam("client_id", settings.clientId())
			.queryParam("redirect_uri", settings.redirectUri())
			.queryParam("state", state);
		if (reprompt) {
			builder.queryParam("auth_type", "reprompt");
		}
		return builder.encode().toUriString();
	}

	/** state 없이 부르면 토큰 요청에 state를 넣지 않는다. 콜백은 아래 4인자로 부른다 */
	@Override
	public Optional<OAuthIdentity> exchange(String code, String codeVerifier, String nonce) {
		return exchange(code, null, codeVerifier, nonce);
	}

	/**
	 * @param state 콜백이 받은 state. 네이버 토큰 요청은 state를 함께 받는다. 이미 oauth_state 쿠키와 대조한 값이다
	 */
	@Override
	public Optional<OAuthIdentity> exchange(String code, String state, String codeVerifier, String nonce) {
		try {
			String accessToken = requestAccessToken(code, state);
			Profile profile = requestProfile(accessToken);
			String email = profile.email() == null || profile.email().isBlank() ? null : profile.email();
			return Optional.of(new OAuthIdentity(SocialProvider.NAVER, profile.id(), email, false, null));
		} catch (Failed ex) {
			// 예외 메시지에는 제공자 응답 본문이 섞일 수 있어 남기지 않는다 (docs/privacy.md "파기 방법": 로그)
			log.warn("네이버 로그인 확인 실패: 이유={}, 예외={}, HTTP 상태={}", ex.reason, ex.exceptionType, ex.httpStatus);
			return Optional.empty();
		}
	}

	private String requestAccessToken(String code, String state) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "authorization_code");
		form.add("client_id", settings.clientId());
		form.add("client_secret", settings.clientSecret());
		form.add("code", code);
		if (state != null) {
			form.add("state", state);
		}
		try {
			TokenResponse response = restClient.post()
				.uri(TOKEN_ENDPOINT)
				.contentType(MediaType.APPLICATION_FORM_URLENCODED)
				.body(form)
				.retrieve()
				.body(TokenResponse.class);
			if (response == null || response.error() != null) {
				throw failed("토큰 응답이 오류입니다");
			}
			if (response.accessToken() == null || response.accessToken().isBlank()) {
				throw failed("토큰 응답에 access_token이 없습니다");
			}
			return response.accessToken();
		} catch (RestClientException ex) {
			throw failed("토큰 교환 실패", ex);
		}
	}

	private Profile requestProfile(String accessToken) {
		try {
			ProfileResponse response = restClient.get()
				.uri(PROFILE_ENDPOINT)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
				.retrieve()
				.body(ProfileResponse.class);
			if (response == null || !SUCCESS.equals(response.resultCode()) || response.response() == null) {
				throw failed("프로필 응답이 오류입니다");
			}
			Profile profile = response.response();
			if (profile.id() == null || profile.id().isBlank()) {
				throw failed("프로필에 id가 없습니다");
			}
			return profile;
		} catch (RestClientException ex) {
			throw failed("프로필 조회 실패", ex);
		}
	}

	private Failed failed(String reason) {
		return new Failed(reason, null, null);
	}

	/** 원인 예외는 종류와 (있으면) HTTP 상태만 남긴다. 메시지·응답 본문은 버린다 */
	private Failed failed(String reason, Exception cause) {
		Integer status = cause instanceof RestClientResponseException response
			? response.getStatusCode().value() : null;
		return new Failed(reason, cause.getClass().getSimpleName(), status);
	}

	/**
	 * 교환·조회 실패. exchange 안에서만 쓰고 밖으로 내보내지 않는다. reason은 이 클래스가 정한 고정 문구다
	 */
	private static final class Failed extends RuntimeException {

		private final String reason;
		private final String exceptionType;
		private final Integer httpStatus;

		Failed(String reason, String exceptionType, Integer httpStatus) {
			super(null, null, false, false);
			this.reason = reason;
			this.exceptionType = exceptionType;
			this.httpStatus = httpStatus;
		}
	}

	/** 접근 토큰이 로그에 찍히지 않게 toString을 막는다 */
	@JsonIgnoreProperties(ignoreUnknown = true)
	record TokenResponse(@JsonProperty("access_token") String accessToken, String error) {

		@Override
		public String toString() {
			return "TokenResponse[error=" + error + "]";
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record ProfileResponse(@JsonProperty("resultcode") String resultCode, Profile response) {

		@Override
		public String toString() {
			return "ProfileResponse[resultcode=" + resultCode + "]";
		}
	}

	/** 이메일·식별자가 로그에 찍히지 않게 toString을 막는다 */
	@JsonIgnoreProperties(ignoreUnknown = true)
	record Profile(String id, String email) {

		@Override
		public String toString() {
			return "Profile[]";
		}
	}
}
