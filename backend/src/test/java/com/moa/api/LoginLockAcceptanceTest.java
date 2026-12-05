package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.moa.api.application.v1.auth.AuthTokenApplication;
import com.moa.api.application.v1.auth.command.LoginCommand;
import com.moa.common.exception.ServiceException;
import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.DatabaseCleaner;
import com.moa.support.FakeOAuthProviderClient;
import com.moa.support.TestUsers;

import jakarta.servlet.http.Cookie;

/**
 * 로그인 실패 임시 잠금 (specs/019-basic-signup US4, research R6·R7). 같은 아이디로 연속 5번 틀리면 15분 잠긴다.
 * 관리자 계정도 같다(FR-015). 잠금은 아이디·비밀번호 로그인만 막고 관리자 잠금(locked_at)과 따로다(FR-016).
 * 로그인 화면의 안내 문구는 프론트 테스트(T038)가 본다.
 */
class LoginLockAcceptanceTest extends AcceptanceTest {

	private static final String LOGIN = "/api/v1/auth/login";
	private static final String OAUTH = "/api/v1/auth/oauth/google";
	private static final Long MEMBER_ID = 10L;
	private static final String LOGIN_ID = "kim_user";
	private static final String PASSWORD = "moa12345";
	private static final String WRONG = "wrong1234";

	@Autowired
	private AuthTokenApplication authTokenApplication;

	@Autowired
	private TransactionTemplate transactionTemplate;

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
		testUsers.create(MEMBER_ID, LOGIN_ID, PASSWORD, Role.USER);
	}

	@AfterEach
	void resetProvider() {
		provider.reset();
	}

	@Test
	@DisplayName("US4-AC1 비밀번호를 연속 4번 틀리면 매번 지금과 같은 실패(A006)다")
	void fourMissesAreOrdinaryFailures() {
		for (int attempt = 1; attempt <= 4; attempt++) {
			assertThat(login(LOGIN_ID, WRONG)).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A006");
		}
	}

	@Test
	@DisplayName("US4-AC2 연속 4번 틀린 뒤 다섯째도 틀리면 임시 잠금(A501)과 풀리는 시각(lockedUntil)을 준다")
	void fifthMissLocks() {
		missTimes(LOGIN_ID, 4);

		MvcTestResult fifth = login(LOGIN_ID, WRONG);

		assertThat(fifth).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A501");
		assertThat(fifth).bodyJson().extractingPath("$.details.lockedUntil").asString().isNotBlank();
		assertThat(jdbcTemplate.queryForObject("select timestampdiff(minute, now(6), locked_until) "
			+ "from tb_login_failure where login_key = ?", Integer.class, LOGIN_ID)).isBetween(14, 15);
	}

	@Test
	@DisplayName("US4-AC3 임시 잠금 중에는 맞는 비밀번호로도 로그인되지 않고 A501과 풀리는 시각을 준다")
	void lockedRejectsCorrectPassword() {
		missTimes(LOGIN_ID, 5);

		MvcTestResult result = login(LOGIN_ID, PASSWORD);

		assertThat(result).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A501");
		assertThat(result).bodyJson().extractingPath("$.details.lockedUntil").asString().isNotBlank();
		assertThat(result.getResponse().getCookie("refresh_token")).isNull();
	}

	@Test
	@DisplayName("US4-AC4 잠금이 걸린 지 15분이 지나면 맞는 비밀번호로 로그인되고, 실패 횟수는 0부터 다시 센다")
	void lockExpires() {
		missTimes(LOGIN_ID, 5);
		jdbcTemplate.update("update tb_login_failure set locked_until = date_sub(now(6), interval 1 second)");

		MvcTestResult miss = login(LOGIN_ID, WRONG);
		Integer countAfterMiss = failedCount(LOGIN_ID);
		MvcTestResult ok = login(LOGIN_ID, PASSWORD);

		assertThat(miss).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A006");
		assertThat(countAfterMiss).isEqualTo(1);
		assertThat(ok).hasStatus(200);
		assertThat(failureRows(LOGIN_ID)).isZero();
	}

	@Test
	@DisplayName("US4-AC5 3번 틀린 뒤 맞는 비밀번호로 로그인하면 로그인되고 실패 횟수가 0이 된다")
	void successClearsFailures() {
		missTimes(LOGIN_ID, 3);

		assertThat(login(LOGIN_ID, PASSWORD)).hasStatus(200);
		assertThat(failureRows(LOGIN_ID)).isZero();
		missTimes(LOGIN_ID, 4);
		assertThat(login(LOGIN_ID, WRONG)).bodyJson().extractingPath("$.code").isEqualTo("A501");
	}

	@Test
	@DisplayName("US4-AC6 없는 아이디도 있는 아이디와 똑같이 다섯째에 임시 잠금(A501)이다")
	void unknownLoginIdLooksTheSame() {
		List<String> existing = codesOfFiveMisses(LOGIN_ID);
		List<String> unknown = codesOfFiveMisses("nobody_here");

		assertThat(unknown).isEqualTo(existing).containsExactly("A006", "A006", "A006", "A006", "A501");
	}

	@Test
	@DisplayName("US4-AC7 임시 잠금 중이어도 연결한 소셜 계정으로는 로그인된다")
	void socialLoginIsNotLocked() {
		jdbcTemplate.update("insert into tb_user_social_account (user_id, provider, subject, email, display_name, "
			+ "created_at) values (?, 'GOOGLE', 'google-sub-0001', 'kim@example.com', 'Kim', now(6))", MEMBER_ID);
		missTimes(LOGIN_ID, 5);
		provider.register("code-1", "google-sub-0001", "kim@example.com", true, "Kim");

		MvcTestResult authorize = mvc.get().uri(OAUTH + "/authorize").exchange();
		String state = UriComponentsBuilder.fromUriString(location(authorize)).build().getQueryParams()
			.getFirst("state");
		Cookie stateCookie = authorize.getResponse().getCookie("oauth_state");
		MvcTestResult callback = mvc.get().uri(OAUTH + "/callback?code={code}&state={state}", "code-1", state)
			.cookie(stateCookie).exchange();

		assertThat(callback).hasStatus(302);
		assertThat(location(callback)).startsWith("/auth/oauth/done");
		assertThat(callback.getResponse().getCookie("refresh_token")).isNotNull();
	}

	@Test
	@DisplayName("US4-AC8 접속 이력에 다섯째 실패는 A006, 잠금 중의 시도는 임시 잠금(A501)으로 남는다")
	void loginHistoryShowsLockedAttempts() {
		missTimes(LOGIN_ID, 5);
		login(LOGIN_ID, PASSWORD);

		assertThat(jdbcTemplate.queryForList("select failure_code from tb_login_history "
			+ "where login_id = ? and success = false order by id", String.class, LOGIN_ID))
			.containsExactly("A006", "A006", "A006", "A006", "A006", "A501");
	}

	@Test
	@DisplayName("US4-AC9 임시 잠금 중이어도 사용자 관리의 계정 상태는 잠김이 아니다 (관리자 잠금과 따로)")
	void adminScreenDoesNotShowTemporaryLock() {
		missTimes(LOGIN_ID, 5);

		MvcTestResult user = mvc.get().uri("/api/v1/admin/users/" + MEMBER_ID)
			.header(HttpHeaders.AUTHORIZATION, superAdmin()).exchange();

		assertThat(user).hasStatus(200).bodyJson().extractingPath("$.locked").isEqualTo(false);
		assertThat(jdbcTemplate.queryForObject("select locked_at is null from tb_user where id = ?", Boolean.class,
			MEMBER_ID)).isTrue();
	}

	@Test
	@DisplayName("FR-015 관리자 계정도 연속 5번 틀리면 임시 잠금(A501)이고 맞는 비밀번호도 막힌다")
	void adminAccountIsLockedToo() {
		testUsers.create(20L, "ops_admin", "admin1234!", Role.ADMIN);
		missTimes("ops_admin", 4);

		assertThat(login("ops_admin", WRONG)).bodyJson().extractingPath("$.code").isEqualTo("A501");
		assertThat(login("ops_admin", "admin1234!")).hasStatus(401).bodyJson().extractingPath("$.code")
			.isEqualTo("A501");
	}

	@Test
	@DisplayName("SC-003 같은 아이디로 10개를 동시에 보내도 비밀번호 확인은 5번을 넘지 않고, 서버 오류 없이 잠긴다")
	void concurrentAttemptsCheckAtMostFivePasswords() throws Exception {
		int requests = 10;
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(requests);
		List<Future<MvcTestResult>> futures = new ArrayList<>();
		try {
			for (int i = 0; i < requests; i++) {
				futures.add(executor.submit(() -> {
					start.await();
					return login(LOGIN_ID, WRONG);
				}));
			}
			start.countDown();
			List<String> codes = new ArrayList<>();
			for (Future<MvcTestResult> future : futures) {
				MvcTestResult result = future.get();
				assertThat(result).hasStatus(401);
				codes.add(com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.code"));
			}
			assertThat(codes).containsOnly("A006", "A501");
		} finally {
			executor.shutdownNow();
		}
		// 비밀번호를 확인한 시도만 A006으로 접속 이력에 남는다 (잠금 중의 시도는 A501)
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_login_history where login_id = ? "
			+ "and failure_code = 'A006'", Integer.class, LOGIN_ID)).isLessThanOrEqualTo(5);
		assertThat(jdbcTemplate.queryForObject("select locked_until > now(6) from tb_login_failure "
			+ "where login_key = ?", Boolean.class, LOGIN_ID)).isTrue();
	}

	@Test
	@DisplayName("R6 바깥 트랜잭션 안에서 로그인하다 틀려 그 트랜잭션이 롤백돼도 실패 횟수와 임시 잠금은 남는다 (REQUIRES_NEW)")
	void failureRecordSurvivesOuterRollback() {
		transactionTemplate.executeWithoutResult(status -> {
			for (int attempt = 1; attempt <= 5; attempt++) {
				assertThatThrownBy(() -> authTokenApplication.login(new LoginCommand(LOGIN_ID, WRONG)))
					.isInstanceOf(ServiceException.class);
			}
			status.setRollbackOnly();
		});

		Map<String, Object> row = jdbcTemplate.queryForMap(
			"select failed_count, locked_until > now(6) as locked from tb_login_failure where login_key = ?", LOGIN_ID);
		assertThat(((Number)row.get("failed_count")).intValue()).isEqualTo(5);
		assertThat(((Number)row.get("locked")).intValue()).isEqualTo(1);
	}

	@Test
	@DisplayName("D2 관리자가 잠근 계정도 임시 잠금 중에는 A501이 먼저고, 풀린 뒤 맞는 비밀번호면 A007이며 실패 기록이 지워진다")
	void temporaryLockComesBeforeAdminLock() {
		jdbcTemplate.update("update tb_user set locked_at = now(6) where id = ?", MEMBER_ID);
		missTimes(LOGIN_ID, 5);

		MvcTestResult whileLocked = login(LOGIN_ID, PASSWORD);
		jdbcTemplate.update("update tb_login_failure set locked_until = date_sub(now(6), interval 1 second)");
		MvcTestResult afterLock = login(LOGIN_ID, PASSWORD);

		assertThat(whileLocked).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A501");
		assertThat(afterLock).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A007");
		assertThat(failureRows(LOGIN_ID)).isZero();
	}

	@Test
	@DisplayName("R7 탈퇴 유예 회원도 틀리면 A006으로 세고, 맞히면 A401(복구 길)이며 실패 기록이 지워진다 (018 순서)")
	void withdrawnMemberFollowsSameOrder() {
		jdbcTemplate.update("update tb_user set withdrawn_at = now(6) where id = ?", MEMBER_ID);

		MvcTestResult miss = login(LOGIN_ID, WRONG);
		Integer countAfterMiss = failedCount(LOGIN_ID);
		MvcTestResult correct = login(LOGIN_ID, PASSWORD);

		assertThat(miss).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A006");
		assertThat(countAfterMiss).isEqualTo(1);
		assertThat(correct).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A401");
		assertThat(failureRows(LOGIN_ID)).isZero();
	}

	private MvcTestResult login(String loginId, String password) {
		return mvc.post().uri(LOGIN).contentType(MediaType.APPLICATION_JSON)
			.content("{\"loginId\":\"" + loginId + "\",\"password\":\"" + password + "\"}").exchange();
	}

	private void missTimes(String loginId, int times) {
		for (int attempt = 1; attempt <= times; attempt++) {
			assertThat(login(loginId, WRONG)).hasStatus(401);
		}
	}

	private List<String> codesOfFiveMisses(String loginId) {
		List<String> codes = new ArrayList<>();
		for (int attempt = 1; attempt <= 5; attempt++) {
			MvcTestResult result = login(loginId, WRONG);
			assertThat(result).hasStatus(401);
			codes.add(com.jayway.jsonpath.JsonPath.read(body(result), "$.code"));
		}
		return codes;
	}

	private Integer failedCount(String loginId) {
		return jdbcTemplate.queryForObject("select failed_count from tb_login_failure where login_key = ?",
			Integer.class, loginId);
	}

	private Integer failureRows(String loginId) {
		return jdbcTemplate.queryForObject("select count(*) from tb_login_failure where login_key = ?", Integer.class,
			loginId);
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
