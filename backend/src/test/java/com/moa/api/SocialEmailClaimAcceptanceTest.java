package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.util.UriComponentsBuilder;

import com.moa.api.service.user.EmailNormalizer;
import com.moa.common.mail.FakeAuthMailSender;
import com.moa.common.mail.FakeAuthMailSender.OutboxMail;
import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.DatabaseCleaner;
import com.moa.support.FakeOAuthProviderClient;
import com.moa.support.ForbiddenWordSeed;
import com.moa.support.TestUsers;

import jakarta.servlet.http.Cookie;

/**
 * 이메일 점유 표와 010 소셜 가입 (specs/019-basic-signup US5-AC3, research R2, tasks T053).
 * 연동 흐름 자체(010 US6-AC1~AC9)는 SocialLinkAcceptanceTest가 본다. 여기서는 019 가입으로 생긴 회원 이메일이 점유 표를 거쳐
 * 010 연동 판단에 쓰이는지와, 백필(SQL SHA2)과 앱 해시가 같은지만 본다.
 * US5-AC4(계정 설정에서 연결)는 010 US5(연결·해제)가 아직 없어 그때 더한다.
 */
class SocialEmailClaimAcceptanceTest extends AcceptanceTest {

	private static final String OAUTH = "/api/v1/auth/oauth/google";
	private static final String SIGN_UP = "/api/v1/auth/sign-up";
	private static final String EMAIL = "kim@example.com";
	private static final String PASSWORD = "moa12345";
	private static final long MAIL_WAIT_MILLIS = 5_000;

	@Autowired
	private FakeOAuthProviderClient provider;

	@Autowired
	private FakeAuthMailSender mailSender;

	@Autowired
	private TestUsers testUsers;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private DatabaseCleaner databaseCleaner;

	@Autowired
	private ForbiddenWordSeed forbiddenWordSeed;

	@BeforeEach
	void setUp() {
		databaseCleaner.clean();
		// 금칙어 처음 목록 (025). DatabaseCleaner가 지우므로 되돌린다
		forbiddenWordSeed.restore();
		mailSender.clear();
		testUsers.create(1L, "system", null, Role.USER);
	}

	@AfterEach
	void resetProvider() {
		provider.reset();
	}

	@Test
	@DisplayName("US5-AC3 이메일로 가입한 회원의 회원 이메일과 같은 구글 계정으로 처음 로그인하면 새 가입 대신 연동 화면으로 간다")
	void socialLoginWithMemberEmailGoesToLink() {
		signUpWithEmail("kim_user");

		MvcTestResult callback = callback("code-1", "google-sub-0001", "Kim@Example.com");

		assertThat(callback.getResponse().getHeader(HttpHeaders.LOCATION)).isEqualTo("/sign-in/link");
		assertThat(callback.getResponse().getCookie("oauth_link")).isNotNull();
		assertThat(callback.getResponse().getCookie("oauth_signup")).isNull();
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_user_social_account", Integer.class))
			.isZero();
	}

	@Test
	@DisplayName("R2 백필 해시(SQL SHA2)와 앱 해시(EmailNormalizer.sha256Hex)가 ASCII·한글·악센트 이메일에서 같다")
	void backfillHashMatchesAppHash() {
		for (String email : List.of("kim@example.com", "김모아@예시.한국", "élodie.müller@exämple.com")) {
			String normalized = EmailNormalizer.normalize(email);

			String sqlHash = jdbcTemplate.queryForObject("select sha2(?, 256)", String.class, normalized);

			assertThat(sqlHash).as(email).isEqualTo(EmailNormalizer.sha256Hex(normalized));
		}
	}

	/** 019 가입 흐름 그대로: 코드 받기 → 우편함의 코드 → 코드 확인 → 계정 만들기 */
	private void signUpWithEmail(String loginId) {
		assertThat(mvc.post().uri(SIGN_UP + "/email-codes").contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"" + EMAIL + "\"}").exchange()).hasStatus(202);
		MvcTestResult verified = mvc.post().uri(SIGN_UP + "/email-codes/verify").contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"" + EMAIL + "\",\"code\":\"" + waitForCode() + "\"}").exchange();
		assertThat(verified).hasStatus(200);
		Cookie ticket = verified.getResponse().getCookie("email_signup");
		assertThat(mvc.post().uri(SIGN_UP).cookie(ticket).contentType(MediaType.APPLICATION_JSON)
			.content("{\"loginId\":\"" + loginId + "\",\"password\":\"" + PASSWORD + "\",\"nickname\":\"모아킴\","
				+ "\"agreements\":[{\"type\":\"SERVICE\",\"version\":\"draft\"},"
				+ "{\"type\":\"PRIVACY\",\"version\":\"draft\"}]}")
			.exchange()).hasStatus(201);
	}

	private MvcTestResult callback(String code, String subject, String email) {
		provider.register(code, subject, email, true, "Kim Google");
		MvcTestResult authorize = mvc.get().uri(OAUTH + "/authorize").exchange();
		String state = UriComponentsBuilder.fromUriString(authorize.getResponse().getHeader(HttpHeaders.LOCATION))
			.build().getQueryParams().getFirst("state");
		MvcTestResult callback = mvc.get().uri(OAUTH + "/callback?code={code}&state={state}", code, state)
			.cookie(authorize.getResponse().getCookie("oauth_state")).exchange();
		assertThat(callback).hasStatus(302);
		return callback;
	}

	/** 메일은 커밋 뒤 따로 보낸다(@Async). 우편함에 올 때까지 기다린다 */
	private String waitForCode() {
		long deadline = System.currentTimeMillis() + MAIL_WAIT_MILLIS;
		while (System.currentTimeMillis() < deadline) {
			for (OutboxMail mail : mailSender.mails()) {
				if (mail.to().equals(EMAIL) && mail.code() != null) {
					return mail.code();
				}
			}
			try {
				Thread.sleep(20);
			} catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				throw new IllegalStateException(ex);
			}
		}
		throw new AssertionError("메일이 오지 않았습니다");
	}
}
