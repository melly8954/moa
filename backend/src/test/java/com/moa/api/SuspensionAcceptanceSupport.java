package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.UnsupportedEncodingException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.util.UriComponentsBuilder;

import com.jayway.jsonpath.JsonPath;
import com.moa.api.service.user.EmailNormalizer;
import com.moa.common.mail.AuthMailSender;
import com.moa.common.mail.FakeAuthMailSender;
import com.moa.common.mail.FakeAuthMailSender.OutboxMail;
import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.DatabaseCleaner;
import com.moa.support.FakeOAuthProviderClient;
import com.moa.support.TestUsers;

import jakarta.servlet.http.Cookie;

/**
 * 회원 정지 인수 테스트의 공통 준비 (specs/021-member-suspension). 정지는 관리자 API로 건다.
 * 운영 이메일과 메일 발송기 스파이는 018 AdminDeletionNoticeAcceptanceTest와 같게 두어 스프링 컨텍스트를 함께 쓴다.
 * 끝 시각이 지난 정지는 DB의 끝 시각을 지난 시각으로 옮겨 만든다(시각 비교만 하므로 기다리지 않는다)
 */
@TestPropertySource(properties = "app.mail.support-address=help@moa.example")
abstract class SuspensionAcceptanceSupport extends AcceptanceTest {

	protected static final String USERS = "/api/v1/admin/users";
	protected static final String LOGIN = "/api/v1/auth/login";
	protected static final String REFRESH = "/api/v1/auth/token/refresh";
	protected static final String OAUTH = "/api/v1/auth/oauth/google";
	protected static final String MY_SUSPENSION = "/api/v1/users/me/suspension";
	protected static final long SYSTEM_ID = 1L;
	protected static final long MEMBER_ID = 10L;
	protected static final long OTHER_ID = 11L;
	protected static final long ADMIN_ACCOUNT_ID = 20L;
	protected static final String LOGIN_ID = "kim_user";
	protected static final String OTHER_LOGIN_ID = "park_user";
	protected static final String PASSWORD = "moa12345";
	protected static final String EMAIL = "kim@example.com";
	protected static final String OTHER_EMAIL = "park@example.com";
	protected static final String REASON = "욕설 반복";
	protected static final String SUPPORT = "help@moa.example";
	protected static final long MAIL_WAIT_MILLIS = 5_000;
	protected static final long NO_MAIL_WAIT_MILLIS = 500;
	private static final DateTimeFormatter NOTICE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

	@Autowired
	protected TestUsers testUsers;

	@Autowired
	protected JdbcTemplate jdbcTemplate;

	@Autowired
	private DatabaseCleaner databaseCleaner;

	/** test 프로필의 발송기는 FakeAuthMailSender다. 스파이로 감싸 메일 실패를 만든다. 우편함은 outbox()로 읽는다 */
	@MockitoSpyBean
	protected AuthMailSender authMailSender;

	protected String admin;

	@BeforeEach
	void prepareSuspension() {
		databaseCleaner.clean();
		outbox().clear();
		testUsers.create(SYSTEM_ID, "system", null, Role.USER);
		admin = superAdmin();
		basicMember(MEMBER_ID, LOGIN_ID, EMAIL);
		basicMember(OTHER_ID, OTHER_LOGIN_ID, OTHER_EMAIL);
		testUsers.create(ADMIN_ACCOUNT_ID, "ops_admin", "admin1234!", Role.ADMIN);
	}

	@Autowired
	protected FakeOAuthProviderClient provider;

	@AfterEach
	void resetMailSpy() {
		Mockito.reset(authMailSender);
		provider.reset();
	}

	/** 회원 이메일(인증됨)과 이메일 점유가 있는 기본 회원 */
	protected void basicMember(long id, String loginId, String email) {
		testUsers.create(id, loginId, PASSWORD, Role.USER);
		jdbcTemplate.update("insert into tb_user_email (user_id, email, verified_at, created_at, updated_at) "
			+ "values (?, ?, now(6), now(6), now(6))", id, email);
		jdbcTemplate.update("insert into tb_email_claim (email_hash, user_id, created_at) values (?, ?, now(6))",
			EmailNormalizer.sha256Hex(email), id);
	}

	protected String member(long id) {
		return bearer(id, Role.USER.name());
	}

	protected MvcTestResult suspend(long id, String type, String period, String reason) {
		return suspendAs(admin, id, type, period, reason);
	}

	protected MvcTestResult suspendAs(String authorization, long id, String type, String period, String reason) {
		return mvc.post().uri(USERS + "/" + id + "/suspension").header(HttpHeaders.AUTHORIZATION, authorization)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"type\":" + json(type) + ",\"period\":" + json(period) + ",\"reason\":" + json(reason) + "}")
			.exchange();
	}

	protected MvcTestResult release(long id) {
		return mvc.delete().uri(USERS + "/" + id + "/suspension").header(HttpHeaders.AUTHORIZATION, admin).exchange();
	}

	protected MvcTestResult history(long id, int page) {
		return mvc.get().uri(USERS + "/" + id + "/suspensions?page={page}&size=5", page)
			.header(HttpHeaders.AUTHORIZATION, admin).exchange();
	}

	protected MvcTestResult adminGet(long id) {
		return mvc.get().uri(USERS + "/" + id).header(HttpHeaders.AUTHORIZATION, admin).exchange();
	}

	protected MvcTestResult adminList(String query) {
		return mvc.get().uri(USERS + "?" + query).header(HttpHeaders.AUTHORIZATION, admin).exchange();
	}

	protected MvcTestResult adminDelete(long id, String reason) {
		return mvc.delete().uri(USERS + "/" + id).header(HttpHeaders.AUTHORIZATION, admin)
			.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":" + json(reason) + "}").exchange();
	}

	protected MvcTestResult adminBulkDelete(String ids, String reason) {
		return mvc.post().uri(USERS + "/bulk-delete").header(HttpHeaders.AUTHORIZATION, admin)
			.contentType(MediaType.APPLICATION_JSON).content("{\"ids\":" + ids + ",\"reason\":" + json(reason) + "}")
			.exchange();
	}

	protected MvcTestResult login(String loginId, String password) {
		return mvc.post().uri(LOGIN).contentType(MediaType.APPLICATION_JSON)
			.content("{\"loginId\":\"" + loginId + "\",\"password\":\"" + password + "\"}").exchange();
	}

	/** 로그인해 받은 액세스 토큰의 Authorization 값 */
	protected String loggedIn(String loginId) {
		return "Bearer " + JsonPath.read(body(login(loginId, PASSWORD)), "$.accessToken");
	}

	/** 지금 정지의 끝 시각을 지난 시각으로 옮긴다 (기간이 끝난 정지) */
	protected void expire(long userId) {
		LocalDateTime past = LocalDateTime.now().minusMinutes(1);
		jdbcTemplate.update("update tb_user_suspension set ends_at = ? where user_id = ?", past, userId);
		jdbcTemplate.update("update tb_user_suspension_history h join tb_user_suspension s on s.history_id = h.id "
			+ "set h.ends_at = ? where s.user_id = ?", past, userId);
	}

	/** 구글로 처음 가입한 소셜 회원(회원 이메일 없음). 회원 ID */
	protected long socialMember(String subject, String email) {
		Cookie signup = callback("code-" + subject, subject, email).getResponse().getCookie("oauth_signup");
		MvcTestResult signedUp = mvc.post().uri("/api/v1/auth/oauth/sign-up").cookie(signup)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"nickname\":\"소셜회원\",\"agreements\":[{\"type\":\"SERVICE\",\"version\":\"draft\"},"
				+ "{\"type\":\"PRIVACY\",\"version\":\"draft\"}]}")
			.exchange();
		assertThat(signedUp).hasStatus(200);
		Number id = JsonPath.read(body(mvc.get().uri("/api/v1/users/me")
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + JsonPath.read(body(signedUp), "$.accessToken")).exchange()),
			"$.id");
		return id.longValue();
	}

	/** 구글 콜백까지 마친 응답(302) */
	protected MvcTestResult callback(String code, String subject, String email) {
		provider.register(code, subject, email, true, "Provider Name");
		MvcTestResult authorize = mvc.get().uri(OAUTH + "/authorize").exchange();
		String state = UriComponentsBuilder.fromUriString(location(authorize)).build().getQueryParams()
			.getFirst("state");
		MvcTestResult callback = mvc.get().uri(OAUTH + "/callback?code={code}&state={state}", code, state)
			.cookie(authorize.getResponse().getCookie("oauth_state")).exchange();
		assertThat(callback).hasStatus(302);
		return callback;
	}

	/** system(1)을 뺀 회원 수 */
	protected Integer memberCount() {
		return count("select count(*) from tb_user where id <> 1");
	}

	protected static String location(MvcTestResult result) {
		return result.getResponse().getHeader(HttpHeaders.LOCATION);
	}

	protected Integer count(String sql, Object... args) {
		return jdbcTemplate.queryForObject(sql, Integer.class, args);
	}

	protected LocalDateTime suspensionEndsAt(long userId) {
		return jdbcTemplate.queryForObject("select ends_at from tb_user_suspension where user_id = ?",
			LocalDateTime.class, userId);
	}

	protected FakeAuthMailSender outbox() {
		return (FakeAuthMailSender)authMailSender;
	}

	/** 메일은 커밋 뒤 따로 보낸다(@Async). 우편함에 올 때까지 기다린다 */
	protected OutboxMail waitForMail(String to) {
		long deadline = System.currentTimeMillis() + MAIL_WAIT_MILLIS;
		while (System.currentTimeMillis() < deadline) {
			for (OutboxMail mail : outbox().mails()) {
				if (mail.to().equals(to)) {
					return mail;
				}
			}
			pauseMillis(20);
		}
		throw new AssertionError("메일이 오지 않았습니다");
	}

	protected List<MvcTestResult> runTogether(Callable<MvcTestResult> first, Callable<MvcTestResult> second)
		throws Exception {
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			List<Future<MvcTestResult>> futures = new ArrayList<>();
			for (Callable<MvcTestResult> task : List.of(first, second)) {
				futures.add(executor.submit(() -> {
					start.await();
					return task.call();
				}));
			}
			start.countDown();
			List<MvcTestResult> results = new ArrayList<>();
			for (Future<MvcTestResult> future : futures) {
				results.add(future.get());
			}
			return results;
		} finally {
			executor.shutdownNow();
		}
	}

	/** 오류 응답의 코드. 성공이면 null */
	protected static String code(MvcTestResult result) {
		String body = body(result);
		return body.contains("\"code\"") ? JsonPath.read(body, "$.code") : null;
	}

	protected static String seoul(LocalDateTime time) {
		return time.atZone(ZoneId.systemDefault()).withZoneSameInstant(ZoneId.of("Asia/Seoul")).format(NOTICE_TIME);
	}

	protected static void pauseMillis(long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(ex);
		}
	}

	protected static String json(String value) {
		return value == null ? "null" : "\"" + value + "\"";
	}

	protected static String body(MvcTestResult result) {
		try {
			return result.getResponse().getContentAsString();
		} catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
