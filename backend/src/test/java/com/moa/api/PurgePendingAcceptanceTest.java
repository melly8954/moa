package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.moa.api.service.user.EmailNormalizer;
import com.moa.api.service.user.MemberWithdrawalService;
import com.moa.common.mail.AuthMail;
import com.moa.common.mail.AuthMailSender;
import com.moa.common.mail.FakeAuthMailSender;
import com.moa.common.mail.FakeAuthMailSender.OutboxMail;
import com.moa.common.security.Role;
import com.moa.common.security.recovery.RecoveryCookies;
import com.moa.support.AcceptanceTest;
import com.moa.support.DatabaseCleaner;
import com.moa.support.TestUsers;

import jakarta.servlet.http.Cookie;

/**
 * 관리자가 파기 예정 계정을 한곳에서 보고 되돌린다, 탈퇴 신청·취소 작업 이력 (specs/018-member-withdrawal US6, FR-031~FR-033,
 * tasks T094, 2026-12-27). 메일은 test 프로필의 가짜 발송기 우편함에서 읽는다.
 */
@TestPropertySource(properties = "app.mail.support-address=help@moa.example")
class PurgePendingAcceptanceTest extends AcceptanceTest {

	private static final String USERS = "/api/v1/admin/users";
	private static final String WITHDRAWAL = "/api/v1/users/me/withdrawal";
	private static final String LOGIN = "/api/v1/auth/login";
	private static final String RECOVERY = "/api/v1/auth/recovery";
	private static final String ACTION_HISTORIES = "/api/v1/admin/action-histories";
	private static final long WITHDRAWN_ID = 10L;
	private static final long DELETED_ID = 11L;
	private static final long ADMIN_ACCOUNT_ID = 20L;
	private static final long PURGED_ID = 30L;
	private static final String WITHDRAWN_LOGIN_ID = "kim_user";
	private static final String DELETED_LOGIN_ID = "park_user";
	private static final String ADMIN_LOGIN_ID = "ops_admin";
	private static final String PASSWORD = "moa12345";
	private static final String WITHDRAWN_EMAIL = "kim@example.com";
	private static final String DELETED_EMAIL = "park@example.com";
	private static final String REASON = "운영 정책 위반";
	private static final long MAIL_WAIT_MILLIS = 5_000;

	@Autowired
	private TestUsers testUsers;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private DatabaseCleaner databaseCleaner;

	@Autowired
	private AuthMailSender authMailSender;

	private String admin;

	@BeforeEach
	void setUp() {
		databaseCleaner.clean();
		outbox().clear();
		testUsers.create(1L, "system", null, Role.USER);
		admin = superAdmin();
		member(WITHDRAWN_ID, WITHDRAWN_LOGIN_ID, WITHDRAWN_EMAIL);
		member(DELETED_ID, DELETED_LOGIN_ID, DELETED_EMAIL);
		testUsers.create(ADMIN_ACCOUNT_ID, ADMIN_LOGIN_ID, "admin1234!", Role.ADMIN);
	}

	@Test
	@DisplayName("US6-AC1 파기 예정 계정에 탈퇴 예정·삭제 예정 회원이 요청 시각 최신 순으로 상태·사유·완전 삭제 예정과 보이고, "
		+ "기본 목록과 파기된 계정은 빠진다")
	void purgePendingShowsWithdrawnAndDeleted() {
		testUsers.create(PURGED_ID, "gone_user", PASSWORD, Role.USER);
		jdbcTemplate.update("update tb_user set withdrawn_at = now(6) - interval 40 day, "
			+ "deleted_at = now(6) - interval 5 day, purged_at = now(6) - interval 5 day where id = ?", PURGED_ID);
		assertThat(withdraw(WITHDRAWN_ID)).hasStatus(200);
		assertThat(delete(DELETED_ID)).hasStatus(204);

		MvcTestResult pending = list("");
		String json = body(pending);

		assertThat(pending).hasStatus(200);
		assertThat(JsonPath.<List<String>>read(json, "$.content[*].loginId"))
			.containsExactly(DELETED_LOGIN_ID, WITHDRAWN_LOGIN_ID);
		Map<String, Object> deleted = JsonPath.read(json, "$.content[0]");
		Map<String, Object> withdrawn = JsonPath.read(json, "$.content[1]");
		assertThat(deleted).containsEntry("pendingStatus", "DELETION").containsEntry("deletedReason", REASON)
			.containsEntry("restorable", true);
		assertThat(deleted.get("requestedAt")).isEqualTo(deleted.get("deletedAt"));
		assertThat(thirtyDaysApart(deleted)).isTrue();
		assertThat(withdrawn).containsEntry("pendingStatus", "WITHDRAWAL").containsEntry("deletedReason", null)
			.containsEntry("deletedAt", null).containsEntry("restorable", true);
		assertThat(withdrawn.get("requestedAt")).isNotNull().isEqualTo(withdrawn.get("withdrawnAt"));
		assertThat(thirtyDaysApart(withdrawn)).isTrue();
		assertThat(JsonPath.<List<String>>read(body(mvc.get().uri(USERS).header(HttpHeaders.AUTHORIZATION, admin)
			.exchange()), "$.content[*].loginId"))
			.doesNotContain(WITHDRAWN_LOGIN_ID, DELETED_LOGIN_ID, "gone_user");
	}

	@Test
	@DisplayName("US6-AC2 지운 관리자 계정은 \"삭제됨 · 파기 안 함\"(DELETED_NOT_PURGED)이고 완전 삭제 예정이 없으며 복구는 B401이다")
	void deletedAdminAccountIsNotPurged() {
		assertThat(delete(ADMIN_ACCOUNT_ID)).hasStatus(204);

		Map<String, Object> row = JsonPath.read(body(list("")), "$.content[0]");
		MvcTestResult restored = restore(ADMIN_ACCOUNT_ID, null);

		assertThat(row).containsEntry("loginId", ADMIN_LOGIN_ID).containsEntry("pendingStatus", "DELETED_NOT_PURGED")
			.containsEntry("purgeAt", null).containsEntry("restorable", false);
		assertThat(restored).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B401");
	}

	@Test
	@DisplayName("US6-AC3 상태 거르기: 탈퇴 예정은 탈퇴한 회원만, 삭제 예정은 지운 회원과 지운 관리자 계정, 없으면 모두. "
		+ "계정 종류·검색어도 함께 걸린다")
	void pendingFilter() {
		assertThat(withdraw(WITHDRAWN_ID)).hasStatus(200);
		assertThat(delete(DELETED_ID)).hasStatus(204);
		assertThat(delete(ADMIN_ACCOUNT_ID)).hasStatus(204);

		assertThat(loginIds("&pending=WITHDRAWAL")).containsExactly(WITHDRAWN_LOGIN_ID);
		assertThat(loginIds("&pending=DELETION")).containsExactlyInAnyOrder(DELETED_LOGIN_ID, ADMIN_LOGIN_ID);
		assertThat(loginIds("")).containsExactlyInAnyOrder(WITHDRAWN_LOGIN_ID, DELETED_LOGIN_ID, ADMIN_LOGIN_ID);
		assertThat(loginIds("&pending=DELETION&role=USER")).containsExactly(DELETED_LOGIN_ID);
		assertThat(loginIds("&keyword=kim")).containsExactly(WITHDRAWN_LOGIN_ID);
	}

	@Test
	@DisplayName("US6-AC4 관리자가 탈퇴 예정 회원을 복구하면 로그인되고 파기 예정에서 빠지며, \"탈퇴 신청이 취소됐어요\" 메일과 "
		+ "작업 이력 \"탈퇴 취소\"(작업자 관리자, 잠금 없음)가 남는다")
	void adminCancelsWithdrawal() {
		assertThat(withdraw(WITHDRAWN_ID)).hasStatus(200);

		MvcTestResult restored = restore(WITHDRAWN_ID, null);

		assertThat(restored).hasStatus(200).bodyJson().extractingPath("$.withdrawnAt").isNull();
		assertThat(withdrawnAt(WITHDRAWN_ID)).isNull();
		assertThat(login(WITHDRAWN_LOGIN_ID)).hasStatus(200);
		assertThat(loginIds("")).doesNotContain(WITHDRAWN_LOGIN_ID);
		OutboxMail mail = waitForMail(WITHDRAWN_EMAIL);
		assertThat(mail.mail()).isEqualTo(AuthMail.ACCOUNT_WITHDRAWAL_CANCELED_BY_ADMIN);
		assertThat(mail.subject()).isEqualTo("[moa] 탈퇴 신청이 취소됐어요");
		assertThat(mail.body()).contains("moa 관리자가 회원님의 탈퇴 신청을 취소해 계정을 되돌렸습니다")
			.contains("이제 전처럼 로그인할 수 있습니다")
			.contains("직접 요청하지 않았다면 help@moa.example로 알려 주세요");
		assertThat(histories("WITHDRAWAL_CANCEL")).singleElement().satisfies(row -> {
			assertThat(row).containsEntry("actor_user_id", 2L).containsEntry("target_user_id", WITHDRAWN_ID)
				.containsEntry("restore_lock", "NONE");
		});
	}

	@Test
	@DisplayName("US6-AC5 잠긴 채 탈퇴한 회원을 unlock으로 복구하면 잠금도 풀리고(UNLOCKED), 그냥 복구하면 잠금이 남아 A007이고 "
		+ "\"아직 로그인이 제한돼 있다\" 메일(KEPT)이 간다")
	void adminCancelsWithdrawalOfLockedMember() {
		assertThat(withdraw(WITHDRAWN_ID)).hasStatus(200);
		assertThat(withdraw(DELETED_ID)).hasStatus(200);
		jdbcTemplate.update("update tb_user set locked_at = now(6) where id in (?, ?)", WITHDRAWN_ID, DELETED_ID);

		MvcTestResult unlocked = restore(WITHDRAWN_ID, "{\"unlock\":true}");
		MvcTestResult kept = restore(DELETED_ID, null);

		assertThat(unlocked).hasStatus(200).bodyJson().extractingPath("$.locked").isEqualTo(false);
		assertThat(login(WITHDRAWN_LOGIN_ID)).hasStatus(200);
		assertThat(waitForMail(WITHDRAWN_EMAIL).mail()).isEqualTo(AuthMail.ACCOUNT_WITHDRAWAL_CANCELED_BY_ADMIN);
		assertThat(kept).hasStatus(200).bodyJson().extractingPath("$.locked").isEqualTo(true);
		assertThat(login(DELETED_LOGIN_ID)).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A007");
		OutboxMail keptMail = waitForMail(DELETED_EMAIL);
		assertThat(keptMail.mail()).isEqualTo(AuthMail.ACCOUNT_WITHDRAWAL_CANCELED_STILL_LOCKED);
		assertThat(keptMail.body()).contains("계정은 되돌렸지만 아직 로그인이 제한돼 있습니다")
			.doesNotContain("로그인할 수 있습니다");
		assertThat(histories("WITHDRAWAL_CANCEL")).extracting(row -> row.get("target_user_id") + ":"
			+ row.get("restore_lock")).containsExactlyInAnyOrder(WITHDRAWN_ID + ":UNLOCKED", DELETED_ID + ":KEPT");
	}

	@Test
	@DisplayName("US6-AC6 탈퇴한 지 30일이 지났으면(파기 전) 관리자 복구는 B401이고 아무것도 바뀌지 않으며 작업 이력도 없다")
	void adminCancelAfterGracePeriod() {
		assertThat(withdraw(WITHDRAWN_ID)).hasStatus(200);
		jdbcTemplate.update("update tb_user set withdrawn_at = now(6) - interval 31 day where id = ?", WITHDRAWN_ID);
		LocalDateTime before = withdrawnAt(WITHDRAWN_ID);

		MvcTestResult restored = restore(WITHDRAWN_ID, null);

		assertThat(restored).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B401");
		assertThat(withdrawnAt(WITHDRAWN_ID)).isEqualTo(before);
		assertThat(histories("WITHDRAWAL_CANCEL")).isEmpty();
		assertThat(JsonPath.<List<Boolean>>read(body(list("")), "$.content[*].restorable")).containsExactly(false);
	}

	@Test
	@DisplayName("US6-AC7 회원이 스스로 탈퇴하면 작업 이력 \"탈퇴 신청\" 한 건이 남고 작업자·대상 모두 그 회원이다. "
		+ "다시 보낸 탈퇴는 남기지 않는다")
	void withdrawalRequestIsRecorded() {
		assertThat(withdraw(WITHDRAWN_ID)).hasStatus(200);
		withdraw(WITHDRAWN_ID);

		assertThat(histories("WITHDRAWAL_REQUEST")).singleElement().satisfies(row -> {
			assertThat(row).containsEntry("actor_user_id", WITHDRAWN_ID).containsEntry("target_user_id", WITHDRAWN_ID)
				.containsEntry("actor_login_id", WITHDRAWN_LOGIN_ID).containsEntry("restore_lock", null)
				.containsEntry("reason", null);
		});
	}

	@Test
	@DisplayName("US6-AC8 회원이 다시 로그인해 스스로 복구하면 작업 이력 \"탈퇴 취소\" 한 건이 남고 작업자·대상 모두 그 회원이며 "
		+ "잠금 처리는 비었다")
	void selfWithdrawalCancelIsRecorded() {
		assertThat(withdraw(WITHDRAWN_ID)).hasStatus(200);
		Cookie ticket = login(WITHDRAWN_LOGIN_ID).getResponse().getCookie(RecoveryCookies.COOKIE);

		assertThat(mvc.post().uri(RECOVERY).cookie(ticket).exchange()).hasStatus(200);

		assertThat(histories("WITHDRAWAL_CANCEL")).singleElement().satisfies(row -> {
			assertThat(row).containsEntry("actor_user_id", WITHDRAWN_ID).containsEntry("target_user_id", WITHDRAWN_ID)
				.containsEntry("restore_lock", null);
		});
	}

	@Test
	@DisplayName("US6-AC9 작업 이력 API에서 탈퇴 신청·탈퇴 취소로 거를 수 있고, 회원 스스로 한 기록은 작업자와 대상이 같은 계정이다")
	void withdrawalHistoriesInList() {
		assertThat(withdraw(WITHDRAWN_ID)).hasStatus(200);
		Cookie ticket = login(WITHDRAWN_LOGIN_ID).getResponse().getCookie(RecoveryCookies.COOKIE);
		assertThat(mvc.post().uri(RECOVERY).cookie(ticket).exchange()).hasStatus(200);

		for (String type : List.of("WITHDRAWAL_REQUEST", "WITHDRAWAL_CANCEL")) {
			String json = body(mvc.get().uri(ACTION_HISTORIES + "?actionType=" + type)
				.header(HttpHeaders.AUTHORIZATION, admin).exchange());

			assertThat(JsonPath.<List<String>>read(json, "$.content[*].actionType")).containsExactly(type);
			assertThat(JsonPath.<List<Integer>>read(json, "$.content[*].actor.userId"))
				.containsExactly((int)WITHDRAWN_ID);
			assertThat(JsonPath.<List<Integer>>read(json, "$.content[*].target.userId"))
				.containsExactly((int)WITHDRAWN_ID);
		}
	}

	private FakeAuthMailSender outbox() {
		return (FakeAuthMailSender)authMailSender;
	}

	/** 019 가입을 마친 회원과 같은 행: 비밀번호, 프로필, 회원 이메일, 이메일 점유 */
	private void member(long id, String loginId, String email) {
		testUsers.create(id, loginId, PASSWORD, Role.USER);
		jdbcTemplate.update("insert into tb_user_profile (user_id, nickname_key, nickname_tag, created_at, updated_at) "
			+ "values (?, ?, '0421', now(6), now(6))", id, loginId);
		jdbcTemplate.update("insert into tb_user_email (user_id, email, verified_at, created_at, updated_at) "
			+ "values (?, ?, now(6), now(6), now(6))", id, email);
		jdbcTemplate.update("insert into tb_email_claim (email_hash, user_id, created_at) values (?, ?, now(6))",
			EmailNormalizer.sha256Hex(email), id);
	}

	private MvcTestResult withdraw(long id) {
		return mvc.post().uri(WITHDRAWAL).header(HttpHeaders.AUTHORIZATION, bearer(id, "USER"))
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"password\":\"" + PASSWORD + "\",\"confirmation\":\"" + MemberWithdrawalService.CONFIRMATION
				+ "\"}")
			.exchange();
	}

	private MvcTestResult delete(long id) {
		return mvc.delete().uri(USERS + "/" + id).header(HttpHeaders.AUTHORIZATION, admin)
			.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"" + REASON + "\"}").exchange();
	}

	private MvcTestResult restore(long id, String body) {
		var request = mvc.post().uri(USERS + "/" + id + "/restore").header(HttpHeaders.AUTHORIZATION, admin);
		return body == null ? request.exchange()
			: request.contentType(MediaType.APPLICATION_JSON).content(body).exchange();
	}

	private MvcTestResult list(String query) {
		return mvc.get().uri(USERS + "?deleted=true" + query).header(HttpHeaders.AUTHORIZATION, admin).exchange();
	}

	private List<String> loginIds(String query) {
		return JsonPath.read(body(list(query)), "$.content[*].loginId");
	}

	private MvcTestResult login(String loginId) {
		return mvc.post().uri(LOGIN).contentType(MediaType.APPLICATION_JSON)
			.content("{\"loginId\":\"" + loginId + "\",\"password\":\"" + PASSWORD + "\"}").exchange();
	}

	private LocalDateTime withdrawnAt(long id) {
		return jdbcTemplate.queryForObject("select withdrawn_at from tb_user where id = ?", LocalDateTime.class, id);
	}

	private List<Map<String, Object>> histories(String type) {
		return jdbcTemplate.queryForList("select actor_user_id, actor_login_id, target_user_id, reason, restore_lock "
			+ "from tb_admin_action_history where action_type = ?", type);
	}

	/** 완전 삭제 예정 = 요청 시각 + 30일 */
	private static boolean thirtyDaysApart(Map<String, Object> row) {
		OffsetDateTime requestedAt = OffsetDateTime.parse((String)row.get("requestedAt"));
		OffsetDateTime purgeAt = OffsetDateTime.parse((String)row.get("purgeAt"));
		return Duration.between(requestedAt, purgeAt).equals(Duration.ofDays(30));
	}

	/** 메일은 커밋 뒤 따로 보낸다(@Async). 우편함에 올 때까지 기다린다 */
	private OutboxMail waitForMail(String to) {
		long deadline = System.currentTimeMillis() + MAIL_WAIT_MILLIS;
		while (System.currentTimeMillis() < deadline) {
			for (OutboxMail mail : outbox().mails()) {
				if (mail.to().equals(to)) {
					return mail;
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

	private static String body(MvcTestResult result) {
		try {
			return result.getResponse().getContentAsString();
		} catch (java.io.UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
