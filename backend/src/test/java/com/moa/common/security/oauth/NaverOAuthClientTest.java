package com.moa.common.security.oauth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * 네이버 OAuth 클라이언트 단위 테스트 (specs/022-naver-login tasks T039). 실제 네이버를 부르지 않는다(MockRestServiceServer).
 */
@ExtendWith(OutputCaptureExtension.class)
class NaverOAuthClientTest {

	private static final String CLIENT_ID = "naver-client-id";
	private static final String CLIENT_SECRET = "naver-client-secret";
	private static final String REDIRECT_URI = "http://localhost:3000/api/v1/auth/oauth/naver/callback";
	private static final String ACCESS_TOKEN = "naver-access-token-xyz";
	private static final String SUBJECT = "naver-subject-1234567890";
	private static final String EMAIL = "kim@naver.test";

	private MockRestServiceServer server;
	private NaverOAuthClient client;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();
		OAuthProperties properties = new OAuthProperties(null,
			new OAuthProperties.Client(CLIENT_ID, CLIENT_SECRET, REDIRECT_URI));
		client = new NaverOAuthClient(properties, builder.build());
	}

	@Test
	@DisplayName("US4-AC2 재동의면 인가 주소에 auth_type=reprompt가 붙고, 아니면 붙지 않는다")
	void repromptAddsAuthType() {
		String reprompt = client.authorizationUrl("state-1", "nonce", "challenge", true);
		String normal = client.authorizationUrl("state-1", "nonce", "challenge");

		assertThat(reprompt).startsWith(NaverOAuthClient.AUTHORIZATION_ENDPOINT)
			.contains("response_type=code", "client_id=" + CLIENT_ID, "state=state-1", "auth_type=reprompt");
		assertThat(normal).contains("state=state-1").doesNotContain("auth_type");
	}

	@Test
	@DisplayName("코드를 토큰으로 바꾸고 프로필의 id·이메일을 확인되지 않은 신원으로 준다")
	void exchangeReadsProfile() {
		expectToken();
		expectProfile("""
			{"resultcode":"00","message":"success","response":{"id":"%s","email":"%s","name":"김모아"}}
			""".formatted(SUBJECT, EMAIL));

		Optional<OAuthIdentity> identity = client.exchange("code-1", "state-1", null, null);

		server.verify();
		assertThat(identity).hasValueSatisfying(it -> {
			assertThat(it.provider()).isEqualTo(SocialProvider.NAVER);
			assertThat(it.subject()).isEqualTo(SUBJECT);
			assertThat(it.email()).isEqualTo(EMAIL);
			assertThat(it.emailVerified()).isFalse();
			assertThat(it.name()).isNull();
		});
	}

	@Test
	@DisplayName("이메일 제공에 동의하지 않으면 이메일 없는 신원을 준다")
	void exchangeWithoutEmail() {
		expectToken();
		expectProfile("""
			{"resultcode":"00","message":"success","response":{"id":"%s"}}
			""".formatted(SUBJECT));

		Optional<OAuthIdentity> identity = client.exchange("code-1", "state-1", null, null);

		assertThat(identity).hasValueSatisfying(it -> {
			assertThat(it.subject()).isEqualTo(SUBJECT);
			assertThat(it.email()).isNull();
		});
	}

	@Test
	@DisplayName("토큰 교환이 실패하면 빈 값이고, 로그에 코드·토큰·비밀이 없다")
	void tokenFailureIsEmpty(CapturedOutput output) {
		server.expect(requestTo(NaverOAuthClient.TOKEN_ENDPOINT))
			.andRespond(withSuccess("""
				{"error":"invalid_request","error_description":"no valid data in session"}
				""", MediaType.APPLICATION_JSON));

		assertThat(client.exchange("code-secret-1", "state-1", null, null)).isEmpty();
		assertThat(output.getAll()).contains("네이버 로그인 확인 실패")
			.doesNotContain("code-secret-1").doesNotContain(CLIENT_SECRET).doesNotContain("no valid data");
	}

	@Test
	@DisplayName("프로필 조회가 실패하면 빈 값이고, 로그에 접근 토큰이 없다")
	void profileFailureIsEmpty(CapturedOutput output) {
		expectToken();
		server.expect(requestTo(NaverOAuthClient.PROFILE_ENDPOINT)).andRespond(withServerError());

		assertThat(client.exchange("code-1", "state-1", null, null)).isEmpty();
		assertThat(output.getAll()).contains("네이버 로그인 확인 실패").contains("500").doesNotContain(ACCESS_TOKEN);
	}

	@Test
	@DisplayName("프로필 결과 코드가 성공이 아니거나 id가 없으면 빈 값이고, 로그에 이메일이 없다")
	void profileWithoutIdIsEmpty(CapturedOutput output) {
		expectToken();
		expectProfile("""
			{"resultcode":"00","message":"success","response":{"email":"%s"}}
			""".formatted(EMAIL));
		assertThat(client.exchange("code-1", "state-1", null, null)).isEmpty();

		server.reset();
		expectToken();
		expectProfile("""
			{"resultcode":"024","message":"Authentication failed"}
			""");
		assertThat(client.exchange("code-2", "state-1", null, null)).isEmpty();
		assertThat(output.getAll()).doesNotContain(EMAIL).doesNotContain(ACCESS_TOKEN);
	}

	private void expectToken() {
		server.expect(requestTo(NaverOAuthClient.TOKEN_ENDPOINT))
			.andExpect(method(HttpMethod.POST))
			.andExpect(content().formDataContains(Map.of(
				"grant_type", "authorization_code", "client_id", CLIENT_ID, "client_secret", CLIENT_SECRET,
				"state", "state-1")))
			.andRespond(withSuccess("""
				{"access_token":"%s","refresh_token":"r","token_type":"bearer","expires_in":"3600"}
				""".formatted(ACCESS_TOKEN), MediaType.APPLICATION_JSON));
	}

	private void expectProfile(String body) {
		server.expect(requestTo(NaverOAuthClient.PROFILE_ENDPOINT))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + ACCESS_TOKEN))
			.andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
	}
}
