package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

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

import com.jayway.jsonpath.JsonPath;
import com.moa.api.service.user.EmailNormalizer;
import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.DatabaseCleaner;
import com.moa.support.FakeOAuthProviderClient;
import com.moa.support.ForbiddenWordSeed;
import com.moa.support.TestUsers;

import jakarta.servlet.http.Cookie;

/**
 * 마이페이지 계정 관리 탭의 소셜 연결·해제 (specs/010-social-login US5, FR-006, research R6·R12, 결정 D1~D14, tasks T077).
 * 흐름은 로그인한 POST …/link(LINK oauth_state) → authorize?mode=link → callback(가짜 구글, oauth_connect) → 로그인한 POST
 * …/complete다. US5-AC9(재가입 제한)는 정지 기능 뒤(D6), 제공자가 둘인 경우(AC6 뒷부분, 해제 둘 동시)는 디스코드를 더할 때 본다.
 */
class SocialAccountConnectAcceptanceTest extends AcceptanceTest {

	private static final String ACCOUNTS = "/api/v1/users/me/social-accounts";
	private static final String OAUTH = "/api/v1/auth/oauth/google";
	private static final String MANAGE = "/settings";
	private static final long MEMBER_ID = 10L;
	private static final long OTHER_ID = 11L;
	private static final long ADMIN_ACCOUNT_ID = 20L;
	private static final String MEMBER_EMAIL = "kim@example.com";
	private static final String OTHER_EMAIL = "park@example.com";
	private static final String SUBJECT = "google-sub-0001";

	@Autowired
	private FakeOAuthProviderClient provider;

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
		testUsers.create(1L, "system", null, Role.USER);
		basicMember(MEMBER_ID, "kim_user", MEMBER_EMAIL);
		basicMember(OTHER_ID, "park_user", OTHER_EMAIL);
		testUsers.create(ADMIN_ACCOUNT_ID, "ops_admin", "admin1234!", Role.ADMIN);
	}

	@AfterEach
	void resetProvider() {
		provider.reset();
	}

	@Test
	@DisplayName("US5-AC1 계정 관리 탭에서 연결하면 그 제공자가 연결됨으로 보이고, 주인 없는 이메일은 이 회원이 점유한다")
	void connectShowsLinked() {
		MvcTestResult callback = connectCallback(MEMBER_ID, "code-1", SUBJECT, "lee@example.com");

		assertThat(location(callback)).isEqualTo(MANAGE + "?socialLink=confirm&provider=google");
		MvcTestResult completed = complete(MEMBER_ID, connectCookie(callback));

		assertThat(completed).hasStatus(200);
		assertThat(completed).bodyJson().extractingPath("$.accounts[0].provider").isEqualTo("GOOGLE");
		assertThat(completed).bodyJson().extractingPath("$.accounts[0].email").isEqualTo("lee@example.com");
		assertThat(completed.getResponse().getCookie("oauth_connect").getMaxAge()).isZero();
		assertThat(list(MEMBER_ID)).bodyJson().extractingPath("$.accounts[*].provider").asArray()
			.containsExactly("GOOGLE");
		assertThat(claimOwner("lee@example.com")).isEqualTo(MEMBER_ID);
	}

	@Test
	@DisplayName("US5-AC2 연결한 뒤 그 소셜 계정으로 로그인하면 새 회원 없이 이 계정으로 로그인한다")
	void connectedAccountLogsIn() {
		connect(MEMBER_ID, "code-1", SUBJECT, "lee@example.com");
		Integer members = memberCount();

		MvcTestResult login = loginCallback("code-2", SUBJECT, "lee@example.com");

		assertThat(location(login)).isEqualTo("/auth/oauth/done");
		MvcTestResult refreshed = mvc.post().uri("/api/v1/auth/token/refresh")
			.cookie(login.getResponse().getCookie("refresh_token")).exchange();
		assertThat(mvc.get().uri("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION,
			"Bearer " + JsonPath.read(body(refreshed), "$.accessToken")).exchange())
			.bodyJson().extractingPath("$.id").isEqualTo((int)MEMBER_ID);
		assertThat(memberCount()).isEqualTo(members);
	}

	@Test
	@DisplayName("US5-AC3 다른 회원에 연결된 소셜 계정은 연결되지 않고 socialLink=inUse다")
	void accountOfOtherMemberIsRejected() {
		connect(OTHER_ID, "code-1", SUBJECT, "lee@example.com");

		MvcTestResult callback = connectCallback(MEMBER_ID, "code-2", SUBJECT, "lee@example.com");

		assertThat(location(callback)).isEqualTo(MANAGE + "?socialLink=inUse&provider=google");
		assertThat(callback.getResponse().getCookie("oauth_connect")).isNull();
		assertThat(linkCount(MEMBER_ID)).isZero();
	}

	@Test
	@DisplayName("US5-AC4 연결하지 않은 채 주인 없는 이메일의 소셜 계정으로 로그인하면 기존 계정에 잇지 않고 새 가입으로 간다")
	void unconnectedLoginDoesNotAttach() {
		MvcTestResult login = loginCallback("code-1", SUBJECT, "new@example.com");

		assertThat(location(login)).isEqualTo("/sign-up/nickname");
		assertThat(linkCount(MEMBER_ID)).isZero();
	}

	@Test
	@DisplayName("US5-AC5 비밀번호 회원이 연결을 해제하면 연결이 없어지고, 회원 이메일과 같은 소셜 계정의 로그인은 연동 화면으로 간다")
	void disconnectRemovesLink() {
		connect(MEMBER_ID, "code-1", SUBJECT, MEMBER_EMAIL);

		MvcTestResult removed = disconnect(MEMBER_ID);

		assertThat(removed).hasStatus(204);
		assertThat(list(MEMBER_ID)).bodyJson().extractingPath("$.accounts").asArray().isEmpty();
		assertThat(location(loginCallback("code-2", SUBJECT, MEMBER_EMAIL))).isEqualTo("/sign-in/link");
	}

	@Test
	@DisplayName("US5-AC6 비밀번호 없는 회원의 하나뿐인 연결은 해제되지 않고 A013이다")
	void lastMethodCannotBeRemoved() {
		long socialId = socialMember("google-sub-0009", "solo@example.com");

		MvcTestResult removed = disconnect(socialId);

		assertThat(removed).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("A013");
		assertThat(linkCount(socialId)).isOne();
		assertThat(list(socialId)).bodyJson().extractingPath("$.hasPassword").isEqualTo(false);
	}

	@Test
	@DisplayName("US5-AC7 관리자·운영자 계정은 목록·연결 시작·해제가 A010으로 막힌다")
	void managerAccountIsBlocked() {
		assertThat(list(ADMIN_ACCOUNT_ID)).hasStatus(403).bodyJson().extractingPath("$.code").isEqualTo("A010");
		assertThat(start(ADMIN_ACCOUNT_ID)).hasStatus(403).bodyJson().extractingPath("$.code").isEqualTo("A010");
		assertThat(disconnect(ADMIN_ACCOUNT_ID)).hasStatus(403).bodyJson().extractingPath("$.code")
			.isEqualTo("A010");
	}

	@Test
	@DisplayName("US5-AC8 이메일을 다른 회원이 쓰면 socialLink=emailInUse이고, 그 이메일이 로그인한 본인의 것이면 연결된다")
	void emailOwnedByOtherIsRejected() {
		MvcTestResult other = connectCallback(MEMBER_ID, "code-1", SUBJECT, OTHER_EMAIL);
		connect(MEMBER_ID, "code-2", "google-sub-0002", MEMBER_EMAIL);

		assertThat(location(other)).isEqualTo(MANAGE + "?socialLink=emailInUse&provider=google");
		assertThat(list(MEMBER_ID)).bodyJson().extractingPath("$.accounts[0].email").isEqualTo(MEMBER_EMAIL);
		assertThat(claimOwner(MEMBER_EMAIL)).isEqualTo(MEMBER_ID);
	}

	@Test
	@DisplayName("US5-AC10 제공자가 이메일을 주지 않거나 인증하지 않았으면 socialLink=emailUnverified다")
	void unverifiedEmailIsRejected() {
		Cookie state = startCookie(MEMBER_ID);
		provider.register("code-1", SUBJECT, "lee@example.com", false, "Lee");

		MvcTestResult callback = callbackWith(state, "code-1");

		assertThat(location(callback)).isEqualTo(MANAGE + "?socialLink=emailUnverified&provider=google");
		assertThat(linkCount(MEMBER_ID)).isZero();
	}

	@Test
	@DisplayName("US5-AC11 마치는 요청에 연결 대기가 없거나 다른 회원의 로그인이면 A009, 로그인하지 않았으면 401이고 연결되지 않는다")
	void completeRequiresSameMember() {
		Cookie pending = connectCookie(connectCallback(MEMBER_ID, "code-1", SUBJECT, "lee@example.com"));

		MvcTestResult noCookie = mvc.post().uri(ACCOUNTS + "/google/complete")
			.header(HttpHeaders.AUTHORIZATION, bearer(MEMBER_ID, "USER")).exchange();
		MvcTestResult otherMember = complete(OTHER_ID, pending);
		MvcTestResult anonymous = mvc.post().uri(ACCOUNTS + "/google/complete").cookie(pending).exchange();

		assertThat(noCookie).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("A009");
		assertThat(otherMember).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("A009");
		assertThat(anonymous).hasStatus(401);
		assertThat(linkCount(MEMBER_ID)).isZero();
		assertThat(linkCount(OTHER_ID)).isZero();
	}

	@Test
	@DisplayName("US5-AC12 해제하면 회원 이메일이 아닌 소셜 이메일의 점유가 풀리고, 회원 이메일과 같으면 점유가 남는다")
	void disconnectReleasesClaim() {
		connect(MEMBER_ID, "code-1", SUBJECT, "lee@example.com");
		connect(OTHER_ID, "code-2", "google-sub-0002", OTHER_EMAIL);

		disconnect(MEMBER_ID);
		disconnect(OTHER_ID);

		assertThat(claimOwner("lee@example.com")).isNull();
		assertThat(claimOwner(OTHER_EMAIL)).isEqualTo(OTHER_ID);
	}

	@Test
	@DisplayName("Edge 두 회원이 같은 소셜 계정을 함께 연결하면 하나만 되고 다른 쪽은 A012다")
	void concurrentConnectOnce() throws Exception {
		Cookie first = connectCookie(connectCallback(MEMBER_ID, "code-1", SUBJECT, "lee@example.com"));
		Cookie second = connectCookie(connectCallback(OTHER_ID, "code-2", SUBJECT, "lee@example.com"));
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			List<Future<MvcTestResult>> futures = new ArrayList<>();
			futures.add(executor.submit(() -> {
				start.await();
				return complete(MEMBER_ID, first);
			}));
			futures.add(executor.submit(() -> {
				start.await();
				return complete(OTHER_ID, second);
			}));
			start.countDown();
			List<Integer> statuses = new ArrayList<>();
			for (Future<MvcTestResult> future : futures) {
				statuses.add(future.get().getResponse().getStatus());
			}
			assertThat(statuses).containsExactlyInAnyOrder(200, 409);
		} finally {
			executor.shutdownNow();
		}
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_user_social_account where subject = ?",
			Integer.class, SUBJECT)).isOne();
	}

	@Test
	@DisplayName("D5·D10 연결·해제는 접속 이력과 파기 이력을 남기지 않는다")
	void noHistoryForConnect() {
		connect(MEMBER_ID, "code-1", SUBJECT, "lee@example.com");
		disconnect(MEMBER_ID);

		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_login_history", Integer.class)).isZero();
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_purge_log", Integer.class)).isZero();
	}

	// ---------- 도우미 ----------

	/** 019 가입을 마친 회원과 같은 행: 비밀번호, 회원 이메일, 이메일 점유 */
	private void basicMember(long id, String loginId, String email) {
		testUsers.create(id, loginId, "moa12345", Role.USER);
		jdbcTemplate.update("insert into tb_user_email (user_id, email, verified_at, created_at, updated_at) "
			+ "values (?, ?, now(6), now(6), now(6))", id, email);
		jdbcTemplate.update("insert into tb_email_claim (email_hash, user_id, created_at) values (?, ?, now(6))",
			EmailNormalizer.sha256Hex(email), id);
	}

	private MvcTestResult list(long userId) {
		return mvc.get().uri(ACCOUNTS).header(HttpHeaders.AUTHORIZATION, bearer(userId, "USER")).exchange();
	}

	private MvcTestResult start(long userId) {
		return mvc.post().uri(ACCOUNTS + "/google/link").header(HttpHeaders.AUTHORIZATION, bearer(userId, "USER"))
			.exchange();
	}

	private MvcTestResult complete(long userId, Cookie pending) {
		return mvc.post().uri(ACCOUNTS + "/google/complete").header(HttpHeaders.AUTHORIZATION, bearer(userId, "USER"))
			.cookie(pending).exchange();
	}

	private MvcTestResult disconnect(long userId) {
		return mvc.delete().uri(ACCOUNTS + "/google").header(HttpHeaders.AUTHORIZATION, bearer(userId, "USER"))
			.exchange();
	}

	/** 로그인한 회원이 연결을 시작해 받은 LINK oauth_state 쿠키 */
	private Cookie startCookie(long userId) {
		MvcTestResult started = start(userId);
		assertThat(started).hasStatus(200);
		assertThat(started).bodyJson().extractingPath("$.authorizeUrl")
			.isEqualTo("/api/v1/auth/oauth/google/authorize?mode=link");
		Cookie state = started.getResponse().getCookie("oauth_state");
		assertThat(state).isNotNull();
		return state;
	}

	/** authorize?mode=link → 제공자 → 콜백. 콜백 응답 */
	private MvcTestResult callbackWith(Cookie stateCookie, String code) {
		MvcTestResult authorize = mvc.get().uri(OAUTH + "/authorize?mode=link").cookie(stateCookie).exchange();
		assertThat(authorize).hasStatus(302);
		assertThat(location(authorize)).startsWith(FakeOAuthProviderClient.AUTHORIZATION_ENDPOINT);
		String state = UriComponentsBuilder.fromUriString(location(authorize)).build().getQueryParams()
			.getFirst("state");
		MvcTestResult callback = mvc.get().uri(OAUTH + "/callback?code={code}&state={state}", code, state)
			.cookie(stateCookie).exchange();
		assertThat(callback).hasStatus(302);
		return callback;
	}

	private MvcTestResult connectCallback(long userId, String code, String subject, String email) {
		Cookie state = startCookie(userId);
		provider.register(code, subject, email, true, "Provider Name");
		return callbackWith(state, code);
	}

	private void connect(long userId, String code, String subject, String email) {
		assertThat(complete(userId, connectCookie(connectCallback(userId, code, subject, email)))).hasStatus(200);
	}

	private static Cookie connectCookie(MvcTestResult callback) {
		Cookie cookie = callback.getResponse().getCookie("oauth_connect");
		assertThat(cookie).isNotNull();
		return cookie;
	}

	/** 로그인 화면에서 시작한 소셜 로그인(LOGIN)의 콜백 */
	private MvcTestResult loginCallback(String code, String subject, String email) {
		provider.register(code, subject, email, true, "Provider Name");
		MvcTestResult authorize = mvc.get().uri(OAUTH + "/authorize").exchange();
		String state = UriComponentsBuilder.fromUriString(location(authorize)).build().getQueryParams()
			.getFirst("state");
		MvcTestResult callback = mvc.get().uri(OAUTH + "/callback?code={code}&state={state}", code, state)
			.cookie(authorize.getResponse().getCookie("oauth_state")).exchange();
		assertThat(callback).hasStatus(302);
		return callback;
	}

	/** 구글로 처음 가입한 소셜 회원(비밀번호 없음). 회원 ID */
	private long socialMember(String subject, String email) {
		Cookie signup = loginCallback("code-" + subject, subject, email).getResponse().getCookie("oauth_signup");
		MvcTestResult signedUp = mvc.post().uri("/api/v1/auth/oauth/sign-up").cookie(signup)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"nickname\":\"소셜회원\",\"agreements\":[{\"type\":\"SERVICE\",\"version\":\"draft\"},"
				+ "{\"type\":\"PRIVACY\",\"version\":\"draft\"}]}")
			.exchange();
		assertThat(signedUp).hasStatus(200);
		return jdbcTemplate.queryForObject("select user_id from tb_user_social_account where subject = ?", Long.class,
			subject);
	}

	private Long claimOwner(String email) {
		List<Long> owners = jdbcTemplate.queryForList("select user_id from tb_email_claim where email_hash = ?",
			Long.class, EmailNormalizer.sha256Hex(email));
		return owners.isEmpty() ? null : owners.getFirst();
	}

	private Integer linkCount(long userId) {
		return jdbcTemplate.queryForObject("select count(*) from tb_user_social_account where user_id = ?",
			Integer.class, userId);
	}

	/** system(1)을 뺀 회원 수 */
	private Integer memberCount() {
		return jdbcTemplate.queryForObject("select count(*) from tb_user where id <> 1", Integer.class);
	}

	private static String location(MvcTestResult result) {
		return result.getResponse().getHeader(HttpHeaders.LOCATION);
	}

	private static String body(MvcTestResult result) {
		try {
			return result.getResponse().getContentAsString();
		} catch (java.io.UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
