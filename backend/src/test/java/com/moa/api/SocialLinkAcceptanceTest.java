package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.UnsupportedEncodingException;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.util.UriComponentsBuilder;

import com.jayway.jsonpath.JsonPath;
import com.moa.api.service.user.EmailNormalizer;
import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.DatabaseCleaner;
import com.moa.support.FakeOAuthProviderClient;
import com.moa.support.TestUsers;

import jakarta.servlet.http.Cookie;

/**
 * 로그인 연동 (specs/010-social-login US6, FR-016, research R15). 기본 회원(비밀번호·회원 이메일이 있는 USER)의 회원 이메일과 같은
 * 소셜 계정으로 처음 로그인하면 연동 화면으로 가고, 그 회원의 비밀번호를 한 번 맞히면 소셜 계정을 잇고 로그인한다.
 * 제공자는 FakeOAuthProviderClient로 바꾼다. 브라우저 흐름은 authorize → callback(oauth_link 쿠키) → GET·POST /link 순서다.
 * 화면 문구는 프론트 테스트(T075)가 본다.
 */
class SocialLinkAcceptanceTest extends AcceptanceTest {

	private static final String OAUTH = "/api/v1/auth/oauth";
	private static final String LINK = OAUTH + "/link";
	private static final String LOGIN = "/api/v1/auth/login";
	private static final String ME = "/api/v1/users/me";
	private static final Long MEMBER_ID = 10L;
	private static final String LOGIN_ID = "kim_user";
	private static final String PASSWORD = "moa12345";
	private static final String WRONG = "wrong1234";
	private static final String EMAIL = "kim@example.com";
	private static final String SUBJECT = "google-sub-0001";

	@Autowired
	private FakeOAuthProviderClient provider;

	@Autowired
	private TestUsers testUsers;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private DatabaseCleaner databaseCleaner;

	@BeforeEach
	void setUp() {
		databaseCleaner.clean();
		testUsers.create(1L, "system", null, Role.USER);
		basicMember(MEMBER_ID, LOGIN_ID, PASSWORD, Role.USER, EMAIL);
	}

	@AfterEach
	void resetProvider() {
		provider.reset();
	}

	@Test
	@DisplayName("US6-AC1 기본 회원의 회원 이메일과 같은 소셜 계정으로 처음 로그인하면 연동 화면으로 가고 그 계정의 아이디가 보인다. "
		+ "연결도 회원도 없다")
	void firstSocialLoginGoesToLinkScreen() {
		MvcTestResult callback = callback("code-1", SUBJECT, " Kim@Example.com ", "/notices");

		assertThat(location(callback)).isEqualTo("/sign-in/link?next=/notices");
		assertThat(callback.getResponse().getCookie("oauth_link")).isNotNull();
		assertThat(callback.getResponse().getCookie("oauth_signup")).isNull();
		assertThat(callback.getResponse().getCookie("refresh_token")).isNull();
		MvcTestResult pending = mvc.get().uri(LINK).cookie(linkCookie(callback)).exchange();
		assertThat(pending).hasStatus(200);
		assertThat(pending).bodyJson().extractingPath("$.provider").isEqualTo("GOOGLE");
		assertThat(pending).bodyJson().extractingPath("$.loginId").isEqualTo(LOGIN_ID);
		assertThat(body(pending)).doesNotContain(EMAIL);
		assertThat(socialAccountCount()).isZero();
		assertThat(memberCount()).isEqualTo(1);
	}

	@Test
	@DisplayName("US6-AC2 맞는 비밀번호를 넣으면 소셜 계정이 그 계정에 연결되고 그 계정으로 로그인한다. 새 회원은 없다")
	void correctPasswordLinksAndLogsIn() {
		Cookie link = linkCookie(callback("code-1", SUBJECT, EMAIL, null));

		MvcTestResult result = link(link, PASSWORD);

		assertThat(result).hasStatus(200);
		assertThat(result.getResponse().getCookie("refresh_token")).isNotNull();
		assertThat(result.getResponse().getCookie("oauth_link").getMaxAge()).isZero();
		assertThat(me(accessToken(result))).bodyJson().extractingPath("$.id").isEqualTo(MEMBER_ID.intValue());
		assertThat(jdbcTemplate.queryForObject("select user_id from tb_user_social_account where provider = 'GOOGLE' "
			+ "and subject = ?", Long.class, SUBJECT)).isEqualTo(MEMBER_ID);
		assertThat(memberCount()).isEqualTo(1);
	}

	@Test
	@DisplayName("US6-AC3 연동한 뒤 그 소셜 계정으로 다시 로그인하면 연동 화면 없이 그 계정으로 로그인하고, 아이디·비밀번호 로그인도 된다")
	void linkedAccountLogsInDirectly() {
		assertThat(link(linkCookie(callback("code-1", SUBJECT, EMAIL, null)), PASSWORD)).hasStatus(200);

		MvcTestResult again = callback("code-2", SUBJECT, EMAIL, null);

		assertThat(location(again)).isEqualTo("/auth/oauth/done");
		MvcTestResult refreshed = mvc.post().uri("/api/v1/auth/token/refresh")
			.cookie(again.getResponse().getCookie("refresh_token")).exchange();
		assertThat(me(accessToken(refreshed))).bodyJson().extractingPath("$.id").isEqualTo(MEMBER_ID.intValue());
		assertThat(login(LOGIN_ID, PASSWORD)).hasStatus(200);
	}

	@Test
	@DisplayName("US6-AC4 틀린 비밀번호면 연결되지 않고 A006이며 그 아이디의 실패로 센다. 다섯째는 A501, 잠금 중에는 맞는 비밀번호도 막힌다")
	void wrongPasswordCountsAsLoginFailure() {
		Cookie link = linkCookie(callback("code-1", SUBJECT, EMAIL, null));

		MvcTestResult first = link(link, WRONG);
		Integer countAfterFirst = failedCount();
		for (int attempt = 2; attempt <= 4; attempt++) {
			assertThat(link(link, WRONG)).bodyJson().extractingPath("$.code").isEqualTo("A006");
		}
		MvcTestResult fifth = link(link, WRONG);
		MvcTestResult correctWhileLocked = link(link, PASSWORD);

		assertThat(first).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A006");
		assertThat(countAfterFirst).isEqualTo(1);
		assertThat(fifth).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A501");
		assertThat(fifth).bodyJson().extractingPath("$.details.lockedUntil").asString().isNotBlank();
		assertThat(correctWhileLocked).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A501");
		assertThat(socialAccountCount()).isZero();
	}

	@Test
	@DisplayName("US6-AC5 그 아이디로 로그인 폼에서 4번 틀린 뒤 연동 화면에서 한 번 더 틀리면 임시 잠금(A501)이다")
	void failuresAreCountedWithLoginForm() {
		for (int attempt = 1; attempt <= 4; attempt++) {
			assertThat(login(LOGIN_ID, WRONG)).bodyJson().extractingPath("$.code").isEqualTo("A006");
		}
		Cookie link = linkCookie(callback("code-1", SUBJECT, EMAIL, null));

		MvcTestResult fifth = link(link, WRONG);

		assertThat(fifth).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A501");
		assertThat(login(LOGIN_ID, PASSWORD)).bodyJson().extractingPath("$.code").isEqualTo("A501");
	}

	@Test
	@DisplayName("US6-AC6 그 이메일의 계정이 관리자 계정·관리자 잠금·탈퇴 유예면 연동 화면 없이 같은 emailInUse 안내이고 연결·회원이 없다")
	void ineligibleAccountsAreBlockedAlike() {
		basicMember(20L, "ops_admin", "admin1234!", Role.ADMIN, "admin@example.com");
		basicMember(21L, "locked_user", PASSWORD, Role.USER, "locked@example.com");
		jdbcTemplate.update("update tb_user set locked_at = now(6) where id = 21");
		basicMember(22L, "gone_user", PASSWORD, Role.USER, "gone@example.com");
		jdbcTemplate.update("update tb_user set withdrawn_at = now(6) where id = 22");

		List<MvcTestResult> callbacks = List.of(callback("code-1", "google-sub-0020", "admin@example.com", null),
			callback("code-2", "google-sub-0021", "locked@example.com", null),
			callback("code-3", "google-sub-0022", "gone@example.com", null));

		assertThat(callbacks).allSatisfy(callback -> {
			assertThat(location(callback)).isEqualTo("/sign-in?oauthError=emailInUse");
			assertThat(callback.getResponse().getCookie("oauth_link")).isNull();
			assertThat(callback.getResponse().getCookie("oauth_signup")).isNull();
		});
		assertThat(socialAccountCount()).isZero();
		assertThat(memberCount()).isEqualTo(4);
	}

	@Test
	@DisplayName("US6-AC7 연동 화면에서 떠나면 연결도 회원도 없고, 다시 그 소셜 계정으로 로그인하면 연동 화면부터 다시 한다")
	void leavingLinkScreenCreatesNothing() {
		MvcTestResult first = callback("code-1", SUBJECT, EMAIL, null);

		MvcTestResult again = callback("code-2", SUBJECT, EMAIL, null);

		assertThat(location(first)).isEqualTo("/sign-in/link");
		assertThat(location(again)).isEqualTo("/sign-in/link");
		assertThat(again.getResponse().getCookie("oauth_signup")).isNull();
		assertThat(socialAccountCount()).isZero();
		assertThat(memberCount()).isEqualTo(1);
	}

	@Test
	@DisplayName("US6-AC7 연동 화면에서 취소하면(DELETE /link) 연동 대기 쿠키가 바로 지워지고 연결도 회원도 없다")
	void cancelDiscardsLinkCookie() {
		Cookie link = linkCookie(callback("code-1", SUBJECT, EMAIL, null));

		MvcTestResult cancel = mvc.delete().uri(LINK).cookie(link).exchange();

		assertThat(cancel).hasStatus(204);
		assertThat(cancel.getResponse().getCookie("oauth_link").getMaxAge()).isZero();
		assertThat(socialAccountCount()).isZero();
		assertThat(memberCount()).isEqualTo(1);
	}

	@Test
	@DisplayName("US6-AC8 연동 대기가 없거나(만료로 쿠키가 사라짐·위조) 그사이 계정이 잠기거나 탈퇴했거나 소셜 계정이 다른 회원에 "
		+ "연결되었으면 맞는 비밀번호여도 연결되지 않는다")
	void staleLinkIsRejected() {
		Cookie link = linkCookie(callback("code-1", SUBJECT, EMAIL, null));

		MvcTestResult noCookie = link(null, PASSWORD);
		MvcTestResult forged = link(new Cookie("oauth_link", "forged"), PASSWORD);
		jdbcTemplate.update("update tb_user set locked_at = now(6) where id = ?", MEMBER_ID);
		MvcTestResult locked = link(link, PASSWORD);
		MvcTestResult lockedPending = mvc.get().uri(LINK).cookie(link).exchange();
		jdbcTemplate.update("update tb_user set locked_at = null, withdrawn_at = now(6) where id = ?", MEMBER_ID);
		MvcTestResult withdrawn = link(link, PASSWORD);
		jdbcTemplate.update("update tb_user set withdrawn_at = null where id = ?", MEMBER_ID);
		testUsers.create(30L, "other_user", PASSWORD, Role.USER);
		jdbcTemplate.update("insert into tb_user_social_account (user_id, provider, subject, email, display_name, "
			+ "created_at) values (30, 'GOOGLE', ?, 'other@example.com', 'Other', now(6))", SUBJECT);
		MvcTestResult linkedElsewhere = link(link, PASSWORD);

		assertThat(noCookie).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("A009");
		assertThat(forged).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("A009");
		assertThat(locked).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("A015");
		assertThat(lockedPending).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("A015");
		assertThat(withdrawn).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("A015");
		assertThat(linkedElsewhere).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("A012");
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_user_social_account where user_id = ?",
			Integer.class, MEMBER_ID)).isZero();
		assertThat(List.of(locked, withdrawn, linkedElsewhere))
			.allSatisfy(result -> assertThat(result.getResponse().getCookie("refresh_token")).isNull());
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	@DisplayName("US6-AC9 틀린 뒤 맞혀 연동하면 접속 이력에 그 아이디의 A006 실패와 그 회원의 로그인 성공이 남는다. "
		+ "연동 화면으로 보낼 때는 남지 않는다. 로그에 이메일·비밀번호가 없다")
	void loginHistoryRecordsLinkAttempts(CapturedOutput output) {
		Cookie link = linkCookie(callback("code-1", SUBJECT, EMAIL, null));
		Integer afterCallback = loginHistoryCount();

		link(link, WRONG);
		link(link, PASSWORD);

		assertThat(afterCallback).isZero();
		assertThat(jdbcTemplate.queryForList("select concat(login_id, ':', success, ':', coalesce(failure_code, ''), "
			+ "':', coalesce(user_id, '')) from tb_login_history order by id", String.class))
			.containsExactly(LOGIN_ID + ":0:A006:", LOGIN_ID + ":1::" + MEMBER_ID);
		assertThat(output.getAll()).doesNotContain(EMAIL).doesNotContain(EmailNormalizer.sha256Hex(EMAIL))
			.doesNotContain(WRONG).doesNotContain(PASSWORD);
	}

	@Test
	@DisplayName("Edge 같은 연동 대기 쿠키로 두 번 연동하면 둘째는 A012이고 연결은 하나다 (한 번 쓰기)")
	void sameCookieLinksOnce() {
		Cookie link = linkCookie(callback("code-1", SUBJECT, EMAIL, null));

		MvcTestResult first = link(link, PASSWORD);
		MvcTestResult second = link(link, PASSWORD);

		assertThat(first).hasStatus(200);
		assertThat(second).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("A012");
		assertThat(socialAccountCount()).isOne();
		// 비밀번호를 맞혔으니 실패 기록은 남지 않는다
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_login_failure where login_key = ?",
			Integer.class, LOGIN_ID)).isZero();
	}

	// ---------- 도우미 ----------

	/** 019 가입을 마친 기본 회원: 비밀번호, 회원 이메일, 이메일 점유 */
	private void basicMember(Long id, String loginId, String password, Role role, String email) {
		testUsers.create(id, loginId, password, role);
		jdbcTemplate.update("insert into tb_user_email (user_id, email, verified_at, created_at, updated_at) "
			+ "values (?, ?, now(6), now(6), now(6))", id, email);
		jdbcTemplate.update("insert into tb_email_claim (email_hash, user_id, created_at) values (?, ?, now(6))",
			EmailNormalizer.sha256Hex(email), id);
	}

	private MvcTestResult callback(String code, String subject, String email, String next) {
		provider.register(code, subject, email, true, "Kim Google");
		MvcTestResult authorize = next == null ? mvc.get().uri(OAUTH + "/google/authorize").exchange()
			: mvc.get().uri(OAUTH + "/google/authorize?next={next}", next).exchange();
		String state = UriComponentsBuilder.fromUriString(location(authorize)).build().getQueryParams()
			.getFirst("state");
		MvcTestResult callback = mvc.get().uri(OAUTH + "/google/callback?code={code}&state={state}", code, state)
			.cookie(authorize.getResponse().getCookie("oauth_state")).exchange();
		assertThat(callback).hasStatus(302);
		return callback;
	}

	private static Cookie linkCookie(MvcTestResult callback) {
		Cookie cookie = callback.getResponse().getCookie("oauth_link");
		assertThat(cookie).isNotNull();
		return cookie;
	}

	private MvcTestResult link(Cookie cookie, String password) {
		var request = mvc.post().uri(LINK).contentType(MediaType.APPLICATION_JSON)
			.content("{\"password\":\"" + password + "\"}");
		return cookie == null ? request.exchange() : request.cookie(cookie).exchange();
	}

	private MvcTestResult login(String loginId, String password) {
		return mvc.post().uri(LOGIN).contentType(MediaType.APPLICATION_JSON)
			.content("{\"loginId\":\"" + loginId + "\",\"password\":\"" + password + "\"}").exchange();
	}

	private MvcTestResult me(String accessToken) {
		return mvc.get().uri(ME).header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken).exchange();
	}

	private static String accessToken(MvcTestResult result) {
		return JsonPath.read(body(result), "$.accessToken");
	}

	private static String location(MvcTestResult result) {
		return result.getResponse().getHeader(HttpHeaders.LOCATION);
	}

	private static String body(MvcTestResult result) {
		try {
			return result.getResponse().getContentAsString();
		} catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private Integer failedCount() {
		return jdbcTemplate.queryForObject("select failed_count from tb_login_failure where login_key = ?",
			Integer.class, LOGIN_ID);
	}

	private Integer socialAccountCount() {
		return jdbcTemplate.queryForObject("select count(*) from tb_user_social_account", Integer.class);
	}

	/** system(1)을 뺀 회원 수 */
	private Integer memberCount() {
		return jdbcTemplate.queryForObject("select count(*) from tb_user where id <> 1", Integer.class);
	}

	private Integer loginHistoryCount() {
		return jdbcTemplate.queryForObject("select count(*) from tb_login_history", Integer.class);
	}
}
