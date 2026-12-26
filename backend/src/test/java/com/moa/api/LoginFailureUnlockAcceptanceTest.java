package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.moa.common.mail.AuthMailSender;
import com.moa.common.mail.FakeAuthMailSender;
import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.TestUsers;

/**
 * 관리자 로그인 실패 잠금 풀기 (specs/019-basic-signup US7, FR-026, 2026-12-27). 드로어의 상태(GET)와 풀기(DELETE),
 * 작업 이력(specs/023-admin-action-history FR-001 LOGIN_FAILURE_UNLOCK). 화면 문구는 프론트 테스트가 본다.
 */
class LoginFailureUnlockAcceptanceTest extends AcceptanceTest {

	private static final String LOGIN = "/api/v1/auth/login";
	private static final Long SUPER_ADMIN_ID = 2L;
	private static final Long MEMBER_ID = 10L;
	private static final String LOGIN_ID = "kim_user";
	private static final String PASSWORD = "moa12345";
	private static final String WRONG = "wrong1234";
	private static final Long MANAGER_ID = 20L;
	private static final String MANAGER_LOGIN_ID = "manager";
	private static final Long WIDER_ID = 21L;
	private static final String WIDER_LOGIN_ID = "security";

	@Autowired
	private TestUsers testUsers;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	/** test 프로필의 발송기는 FakeAuthMailSender다 (SuspensionAcceptanceSupport.outbox와 같다) */
	@Autowired
	private AuthMailSender authMailSender;

	private String admin;

	@BeforeEach
	void setUp() {
		testUsers.create(1L, "system", null, Role.USER);
		admin = superAdmin();
		testUsers.create(MEMBER_ID, LOGIN_ID, PASSWORD, Role.USER);
		outbox().clear();
	}

	@Test
	@DisplayName("US7-AC1 로그인 실패로 잠긴 계정은 잠금 상태에 풀리는 시각이 있고, 계정 상태(locked)는 그대로다")
	void lockedAccountShowsLockedUntil() {
		missTimes(LOGIN_ID, 5);

		assertThat(status(MEMBER_ID, admin)).hasStatus(200).bodyJson().extractingPath("$.lockedUntil").asString()
			.isNotBlank();
		assertThat(mvc.get().uri("/api/v1/admin/users/" + MEMBER_ID).header(HttpHeaders.AUTHORIZATION, admin)
			.exchange()).hasStatus(200).bodyJson().extractingPath("$.locked").isEqualTo(false);
	}

	@Test
	@DisplayName("US7-AC2 잠금을 풀면 실패 기록이 지워지고, 맞는 비밀번호로 바로 로그인되며 다시 틀리면 1번째부터 센다")
	void releaseLetsLoginImmediately() {
		missTimes(LOGIN_ID, 5);

		assertThat(release(MEMBER_ID, admin)).hasStatus(204);

		assertThat(failureRows(LOGIN_ID)).isZero();
		assertThat(status(MEMBER_ID, admin)).hasStatus(200).bodyJson().extractingPath("$.lockedUntil").isNull();
		assertThat(login(LOGIN_ID, WRONG)).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A006");
		assertThat(failedCount(LOGIN_ID)).isEqualTo(1);
		assertThat(login(LOGIN_ID, PASSWORD)).hasStatus(200);
	}

	@Test
	@DisplayName("US7-AC3 잠금을 풀면 작업 이력 LOGIN_FAILURE_UNLOCK 1건이 남고(사유 없음) 알림·메일은 없다")
	void releaseRecordsActionHistory() {
		lock(LOGIN_ID);

		assertThat(release(MEMBER_ID, admin)).hasStatus(204);

		List<Map<String, Object>> rows = jdbcTemplate.queryForList("select action_type, actor_user_id, "
			+ "actor_login_id, target_user_id, target_login_id, reason from tb_admin_action_history");
		assertThat(rows).hasSize(1);
		assertThat(rows.getFirst()).containsEntry("action_type", "LOGIN_FAILURE_UNLOCK")
			.containsEntry("actor_user_id", SUPER_ADMIN_ID)
			.containsEntry("actor_login_id", "admin")
			.containsEntry("target_user_id", MEMBER_ID)
			.containsEntry("target_login_id", LOGIN_ID)
			.containsEntry("reason", null);
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_notification where user_id = ?",
			Integer.class, MEMBER_ID)).isZero();
		assertThat(outbox().mails()).isEmpty();
	}

	@Test
	@DisplayName("US7-AC4 기록이 없거나 잠기지 않은 계정은 상태가 null이고, 풀기는 B509로 실패 횟수를 바꾸지 않으며 작업 이력도 없다")
	void notLockedIsRejected() {
		assertThat(status(MEMBER_ID, admin)).hasStatus(200).bodyJson().extractingPath("$.lockedUntil").isNull();
		assertThat(release(MEMBER_ID, admin)).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B509");

		missTimes(LOGIN_ID, 3);

		assertThat(status(MEMBER_ID, admin)).hasStatus(200).bodyJson().extractingPath("$.lockedUntil").isNull();
		assertThat(release(MEMBER_ID, admin)).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B509");
		assertThat(failedCount(LOGIN_ID)).isEqualTo(3);
		assertThat(actionRows()).isZero();
	}

	@Test
	@DisplayName("US7-AC5 잠금 시각(15분)이 지난 기록은 잠기지 않은 것으로 본다: 상태 null, 풀기 B509, 기록 그대로, 작업 이력 없음")
	void expiredLockIsNotLocked() {
		missTimes(LOGIN_ID, 5);
		jdbcTemplate.update("update tb_login_failure set locked_until = date_sub(now(6), interval 1 second)");

		assertThat(status(MEMBER_ID, admin)).hasStatus(200).bodyJson().extractingPath("$.lockedUntil").isNull();
		assertThat(release(MEMBER_ID, admin)).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B509");
		assertThat(failureRows(LOGIN_ID)).isEqualTo(1);
		assertThat(actionRows()).isZero();
	}

	@Test
	@DisplayName("US7-AC6 이미 풀린 잠금을 다시 풀면 B509이고 작업 이력은 처음 1건뿐이다")
	void releasingTwiceIsRejected() {
		lock(LOGIN_ID);
		String manager = operator(MANAGER_ID, MANAGER_LOGIN_ID, "USER_MANAGE");

		assertThat(release(MEMBER_ID, admin)).hasStatus(204);
		assertThat(release(MEMBER_ID, manager)).hasStatus(409).bodyJson().extractingPath("$.code")
			.isEqualTo("B509");

		assertThat(actionRows()).isEqualTo(1);
	}

	@Test
	@DisplayName("US7-AC7 최고 관리자 계정의 잠금은 상태는 보이고 풀기는 B001이며 기록은 그대로다")
	void superAdminLockCannotBeReleased() {
		lock("admin");

		assertThat(status(SUPER_ADMIN_ID, admin)).hasStatus(200).bodyJson().extractingPath("$.lockedUntil")
			.asString().isNotBlank();
		assertThat(release(SUPER_ADMIN_ID, admin)).hasStatus(409).bodyJson().extractingPath("$.code")
			.isEqualTo("B001");
		assertThat(failureRows("admin")).isEqualTo(1);
		assertThat(actionRows()).isZero();
	}

	@Test
	@DisplayName("US7-AC8 없는 계정 R001, 다룰 수 없는 관리자 계정 A005, 사용자 관리 권한 없음 A005이고 기록은 그대로다")
	void protectedAndMissingAreRejected() {
		String manager = operator(MANAGER_ID, MANAGER_LOGIN_ID, "USER_MANAGE");
		String noPermission = operator(WIDER_ID, WIDER_LOGIN_ID, "LOGIN_HISTORY_READ");
		lock(WIDER_LOGIN_ID);
		lock(LOGIN_ID);

		assertThat(release(999L, admin)).hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("R001");
		assertThat(status(999L, admin)).hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("R001");
		assertThat(release(WIDER_ID, manager)).hasStatus(403).bodyJson().extractingPath("$.code").isEqualTo("A005");
		assertThat(release(MEMBER_ID, noPermission)).hasStatus(403).bodyJson().extractingPath("$.code")
			.isEqualTo("A005");
		assertThat(status(MEMBER_ID, noPermission)).hasStatus(403);

		assertThat(failureRows(WIDER_LOGIN_ID)).isEqualTo(1);
		assertThat(failureRows(LOGIN_ID)).isEqualTo(1);
		assertThat(actionRows()).isZero();
	}

	@Test
	@DisplayName("US7-AC9 관리자 계정과 내 계정의 잠금도 회원과 같이 풀린다 (자기 자신은 막지 않는다)")
	void adminAndSelfCanBeReleased() {
		String manager = operator(MANAGER_ID, MANAGER_LOGIN_ID, "USER_MANAGE");
		operator(WIDER_ID, WIDER_LOGIN_ID, "LOGIN_HISTORY_READ");
		lock(WIDER_LOGIN_ID);
		lock(MANAGER_LOGIN_ID);

		assertThat(release(WIDER_ID, admin)).hasStatus(204);
		assertThat(release(MANAGER_ID, manager)).hasStatus(204);

		assertThat(failureRows(WIDER_LOGIN_ID)).isZero();
		assertThat(failureRows(MANAGER_LOGIN_ID)).isZero();
		assertThat(jdbcTemplate.queryForList("select target_user_id from tb_admin_action_history "
			+ "where action_type = 'LOGIN_FAILURE_UNLOCK' order by id", Long.class))
			.containsExactly(WIDER_ID, MANAGER_ID);
	}

	private FakeAuthMailSender outbox() {
		return (FakeAuthMailSender)authMailSender;
	}

	private MvcTestResult status(Long userId, String auth) {
		return mvc.get().uri("/api/v1/admin/users/" + userId + "/login-failure")
			.header(HttpHeaders.AUTHORIZATION, auth).exchange();
	}

	private MvcTestResult release(Long userId, String auth) {
		return mvc.delete().uri("/api/v1/admin/users/" + userId + "/login-failure")
			.header(HttpHeaders.AUTHORIZATION, auth).exchange();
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

	/** 다섯 번 틀린 것과 같은 행을 바로 넣는다 (로그인 API를 거치는 길은 US7-AC1·AC2가 본다) */
	private void lock(String loginKey) {
		jdbcTemplate.update("insert into tb_login_failure (login_key, failed_count, last_failed_at, locked_until) "
			+ "values (?, 5, now(6), date_add(now(6), interval 15 minute))", loginKey);
	}

	private Integer failedCount(String loginKey) {
		return jdbcTemplate.queryForObject("select failed_count from tb_login_failure where login_key = ?",
			Integer.class, loginKey);
	}

	private Integer failureRows(String loginKey) {
		return jdbcTemplate.queryForObject("select count(*) from tb_login_failure where login_key = ?", Integer.class,
			loginKey);
	}

	private Integer actionRows() {
		return jdbcTemplate.queryForObject("select count(*) from tb_admin_action_history", Integer.class);
	}
}
