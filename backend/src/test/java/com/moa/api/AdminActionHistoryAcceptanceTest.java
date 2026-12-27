package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.moa.api.application.v1.user.MemberPurgeApplication;
import com.moa.api.repository.writer.actionhistory.AdminActionHistoryWriter;
import com.moa.api.scheduler.AdminActionHistoryCleaner;
import com.moa.api.service.user.MemberWithdrawalService;
import com.moa.common.mail.AuthMail;
import com.moa.common.mail.FakeAuthMailSender.OutboxMail;
import com.moa.common.security.recovery.RecoveryCookies;
import com.moa.support.MenuSeed;

import jakarta.servlet.http.Cookie;

/**
 * 관리자 작업 이력. 스펙 specs/023-admin-action-history의 수용 시나리오다.
 * 기록은 실제 관리 API로 만들고, 목록·정리 시나리오는 시각을 정해 표에 바로 넣는다.
 * 메일은 커밋 뒤 따로 가므로 받는 주소와 메일 종류를 함께 맞춰 기다린다
 */
class AdminActionHistoryAcceptanceTest extends SuspensionAcceptanceSupport {

	private static final String HISTORIES = "/api/v1/admin/action-histories";
	private static final long SUPER_ADMIN_ID = 2L;
	private static final long OPERATOR_ID = 30L;
	private static final String OPERATOR_LOGIN_ID = "ops_lead";
	private static final String MEMBER_TAG = "0001";
	private static final String OTHER_TAG = "0002";

	@Autowired
	private MenuSeed menuSeed;

	@Autowired
	private AdminActionHistoryCleaner adminActionHistoryCleaner;

	@Autowired
	private MemberPurgeApplication memberPurgeApplication;

	/** 저장 실패(US2-AC4)를 만들 때만 바꾼다. 그 밖에는 실제 동작이다 */
	@MockitoSpyBean
	private AdminActionHistoryWriter adminActionHistoryWriter;

	@BeforeEach
	void prepareProfiles() {
		menuSeed.restore();
		profile(MEMBER_ID, LOGIN_ID, MEMBER_TAG);
		profile(OTHER_ID, OTHER_LOGIN_ID, OTHER_TAG);
	}

	@AfterEach
	void resetWriterSpy() {
		Mockito.reset(adminActionHistoryWriter);
	}

	@Test
	@DisplayName("US1-AC1 정지되지 않은 회원을 7일 읽기 전용으로 정지하면 작업자·대상·사유·세부가 있는 정지 기록 1건이 남는다")
	void suspendRecordsHistory() {
		assertThat(suspend(MEMBER_ID, "READ_ONLY", "DAYS_7", REASON)).hasStatus(200);
		waitForMail(EMAIL, AuthMail.ACCOUNT_SUSPENDED);

		List<Map<String, Object>> rows = histories();
		assertThat(rows).hasSize(1);
		Map<String, Object> row = rows.getFirst();
		assertThat(row.get("action_type")).isEqualTo("SUSPEND");
		assertActor(row, SUPER_ADMIN_ID, "admin");
		assertTarget(row, MEMBER_ID, LOGIN_ID, LOGIN_ID, MEMBER_TAG);
		assertThat(row.get("reason")).isEqualTo(REASON);
		assertThat(row.get("suspension_type")).isEqualTo("READ_ONLY");
		assertThat(row.get("suspension_period")).isEqualTo("DAYS_7");
		assertThat(jdbcTemplate.queryForObject("select suspension_ends_at from tb_admin_action_history",
			LocalDateTime.class)).isEqualTo(suspensionEndsAt(MEMBER_ID));
		assertThat(row.get("previous_suspension_type")).isNull();
		assertThat(row.get("previous_suspension_period")).isNull();
		assertThat(row.get("restore_lock")).isNull();
		assertThat(row.get("created_at")).isNotNull();
	}

	@Test
	@DisplayName("US1-AC2 7일 읽기 전용 정지를 영구 접속 차단으로 바꾸면 새 정지와 바뀌기 전 정지가 있는 정지 변경 기록 1건이 남는다")
	void changeRecordsPreviousSuspension() {
		assertThat(suspend(MEMBER_ID, "READ_ONLY", "DAYS_7", REASON)).hasStatus(200);
		assertThat(suspend(MEMBER_ID, "ACCESS_BLOCKED", "PERMANENT", "운영 정책 위반")).hasStatus(200);
		waitForMails(EMAIL, AuthMail.ACCOUNT_SUSPENDED, 2);

		List<Map<String, Object>> rows = histories();
		assertThat(rows).extracting(row -> row.get("action_type")).containsExactly("SUSPEND", "SUSPENSION_CHANGE");
		Map<String, Object> change = rows.get(1);
		assertThat(change.get("reason")).isEqualTo("운영 정책 위반");
		assertThat(change.get("suspension_type")).isEqualTo("ACCESS_BLOCKED");
		assertThat(change.get("suspension_period")).isEqualTo("PERMANENT");
		assertThat(change.get("suspension_ends_at")).isNull();
		assertThat(change.get("previous_suspension_type")).isEqualTo("READ_ONLY");
		assertThat(change.get("previous_suspension_period")).isEqualTo("DAYS_7");
		assertThat(change.get("restore_lock")).isNull();
	}

	@Test
	@DisplayName("US1-AC3 정지를 풀면 푼 정지의 종류·기간이 있고 사유가 빈 정지 해제 기록 1건이 남는다")
	void releaseRecordsReleasedSuspension() {
		assertThat(suspend(MEMBER_ID, "READ_ONLY", "DAYS_7", REASON)).hasStatus(200);
		assertThat(release(MEMBER_ID)).hasStatus(204);
		waitForMail(EMAIL, AuthMail.ACCOUNT_SUSPENSION_RELEASED);

		List<Map<String, Object>> rows = histories();
		assertThat(rows).extracting(row -> row.get("action_type")).containsExactly("SUSPEND", "SUSPENSION_RELEASE");
		Map<String, Object> released = rows.get(1);
		assertActor(released, SUPER_ADMIN_ID, "admin");
		assertTarget(released, MEMBER_ID, LOGIN_ID, LOGIN_ID, MEMBER_TAG);
		assertThat(released.get("reason")).isNull();
		assertThat(released.get("suspension_type")).isEqualTo("READ_ONLY");
		assertThat(released.get("suspension_period")).isEqualTo("DAYS_7");
		assertThat(released.get("suspension_ends_at")).isNull();
		assertThat(released.get("previous_suspension_type")).isNull();
	}

	@Test
	@DisplayName("US1-AC4 회원을 사유와 함께 삭제하면 그 사유를 가진 관리자 삭제 기록 1건이 남는다")
	void adminDeleteRecordsReason() {
		assertThat(adminDelete(MEMBER_ID, REASON)).hasStatus(204);
		waitForMail(EMAIL, AuthMail.ACCOUNT_DELETED_BY_ADMIN);

		List<Map<String, Object>> rows = histories();
		assertThat(rows).hasSize(1);
		Map<String, Object> row = rows.getFirst();
		assertThat(row.get("action_type")).isEqualTo("ADMIN_DELETE");
		assertActor(row, SUPER_ADMIN_ID, "admin");
		assertTarget(row, MEMBER_ID, LOGIN_ID, LOGIN_ID, MEMBER_TAG);
		assertThat(row.get("reason")).isEqualTo(REASON);
		assertNoDetails(row);
	}

	@Test
	@DisplayName("US1-AC5 회원 둘과 관리자 계정 하나를 한꺼번에 지우면 계정마다 같은 사유·작업자의 관리자 삭제 기록이 모두 3건 남는다")
	void bulkDeleteRecordsEachTarget() {
		assertThat(adminBulkDelete("[" + MEMBER_ID + "," + OTHER_ID + "," + ADMIN_ACCOUNT_ID + "]", REASON))
			.hasStatus(204);
		waitForMail(EMAIL, AuthMail.ACCOUNT_DELETED_BY_ADMIN);
		waitForMail(OTHER_EMAIL, AuthMail.ACCOUNT_DELETED_BY_ADMIN);

		List<Map<String, Object>> rows = histories();
		assertThat(rows).hasSize(3);
		assertThat(rows).extracting(row -> row.get("action_type")).containsOnly("ADMIN_DELETE");
		assertThat(rows).extracting(row -> row.get("reason")).containsOnly(REASON);
		assertThat(rows).extracting(row -> row.get("actor_user_id")).containsOnly(SUPER_ADMIN_ID);
		assertThat(rows).extracting(row -> row.get("target_user_id"))
			.containsExactlyInAnyOrder(MEMBER_ID, OTHER_ID, ADMIN_ACCOUNT_ID);
	}

	@Test
	@DisplayName("US1-AC6 지웠고 잠긴 회원을 잠금도 풀어 복구하면 잠금 '함께 풂'인 복구 기록 1건만 남고 잠금 해제 기록은 따로 없다")
	void restoreWithUnlockRecordsOnlyRestore() {
		assertThat(lock(MEMBER_ID)).hasStatus(204);
		assertThat(adminDelete(MEMBER_ID, REASON)).hasStatus(204);
		waitForMail(EMAIL, AuthMail.ACCOUNT_DELETED_BY_ADMIN);

		assertThat(restore(MEMBER_ID, true)).hasStatus(200);
		waitForMail(EMAIL, AuthMail.ACCOUNT_RESTORED_BY_ADMIN);

		List<Map<String, Object>> rows = histories();
		assertThat(rows).extracting(row -> row.get("action_type"))
			.containsExactly("LOCK", "ADMIN_DELETE", "RESTORE");
		Map<String, Object> restored = rows.get(2);
		assertThat(restored.get("restore_lock")).isEqualTo("UNLOCKED");
		assertThat(restored.get("reason")).isNull();
		assertTarget(restored, MEMBER_ID, LOGIN_ID, LOGIN_ID, MEMBER_TAG);
	}

	@Test
	@DisplayName("US1-AC7 잠금도 풀기 없이 복구하면 잠긴 회원은 잠금 '그대로 둠', 잠기지 않은 회원은 '잠금 없음'으로 남는다")
	void restoreWithoutUnlockRecordsLockHandling() {
		assertThat(lock(MEMBER_ID)).hasStatus(204);
		assertThat(adminDelete(MEMBER_ID, REASON)).hasStatus(204);
		assertThat(adminDelete(OTHER_ID, REASON)).hasStatus(204);
		waitForMail(EMAIL, AuthMail.ACCOUNT_DELETED_BY_ADMIN);
		waitForMail(OTHER_EMAIL, AuthMail.ACCOUNT_DELETED_BY_ADMIN);

		assertThat(restore(MEMBER_ID, false)).hasStatus(200);
		assertThat(restore(OTHER_ID, false)).hasStatus(200);
		waitForMail(EMAIL, AuthMail.ACCOUNT_RESTORED_STILL_LOCKED);
		waitForMail(OTHER_EMAIL, AuthMail.ACCOUNT_RESTORED_BY_ADMIN);

		assertThat(restoreLockOf(MEMBER_ID)).isEqualTo("KEPT");
		assertThat(restoreLockOf(OTHER_ID)).isEqualTo("NONE");
	}

	@Test
	@DisplayName("US1-AC8 잠기지 않은 운영자 계정을 잠그면 대상이 그 계정인 잠금 기록 1건이 남고 닉네임#태그 없이 아이디만 남는다")
	void lockOperatorRecordsLoginIdOnly() {
		assertThat(lock(ADMIN_ACCOUNT_ID)).hasStatus(204);

		List<Map<String, Object>> rows = histories();
		assertThat(rows).hasSize(1);
		Map<String, Object> row = rows.getFirst();
		assertThat(row.get("action_type")).isEqualTo("LOCK");
		assertActor(row, SUPER_ADMIN_ID, "admin");
		assertTarget(row, ADMIN_ACCOUNT_ID, "ops_admin", null, null);
		assertThat(row.get("reason")).isNull();
		assertNoDetails(row);
	}

	@Test
	@DisplayName("US1-AC9 잠긴 회원의 잠금을 풀면 잠금 해제 기록 1건이 남는다")
	void unlockRecordsHistory() {
		assertThat(lock(MEMBER_ID)).hasStatus(204);

		assertThat(unlock(MEMBER_ID)).hasStatus(204);

		List<Map<String, Object>> rows = histories();
		assertThat(rows).extracting(row -> row.get("action_type")).containsExactly("LOCK", "UNLOCK");
		assertTarget(rows.get(1), MEMBER_ID, LOGIN_ID, LOGIN_ID, MEMBER_TAG);
		assertNoDetails(rows.get(1));
	}

	@Test
	@DisplayName("US2-AC1 영구 정지 때문에 막힌 한꺼번에 지우기, 권한이 없어 막힌 작업, 다룰 수 없는 계정이라 막힌 작업은 작업 이력을 남기지 않는다")
	void blockedActionsLeaveNoHistory() {
		assertThat(suspend(MEMBER_ID, "ACCESS_BLOCKED", "PERMANENT", REASON)).hasStatus(200);
		waitForMail(EMAIL, AuthMail.ACCOUNT_SUSPENDED);
		int before = historyCount();
		String noPermission = operator(31L, "ops_viewer", "PURGE_LOG_READ");
		String userManager = operator(OPERATOR_ID, OPERATOR_LOGIN_ID, "USER_MANAGE");

		MvcTestResult bulk = adminBulkDelete("[" + MEMBER_ID + "," + OTHER_ID + "]", REASON);
		MvcTestResult forbidden = mvc.put().uri(USERS + "/" + OTHER_ID + "/lock")
			.header(HttpHeaders.AUTHORIZATION, noPermission).exchange();
		MvcTestResult notManageable = mvc.put().uri(USERS + "/" + SUPER_ADMIN_ID + "/lock")
			.header(HttpHeaders.AUTHORIZATION, userManager).exchange();

		assertThat(code(bulk)).isEqualTo("A407");
		assertThat(forbidden).hasStatus(403);
		assertThat(notManageable).hasStatus4xxClientError();
		assertThat(count("select count(*) from tb_user where id in (?, ?) and deleted_at is null", MEMBER_ID,
			OTHER_ID)).isEqualTo(2);
		assertThat(historyCount()).isEqualTo(before);
	}

	@Test
	@DisplayName("US2-AC2 이미 잠긴 계정을 다시 잠그고 잠기지 않은 계정의 잠금을 풀면 둘 다 성공하지만 작업 이력은 남지 않는다")
	void noChangeLeavesNoHistory() {
		assertThat(lock(MEMBER_ID)).hasStatus(204);
		int before = historyCount();

		MvcTestResult lockedAgain = lock(MEMBER_ID);
		MvcTestResult unlockedAlready = unlock(OTHER_ID);

		assertThat(lockedAgain).hasStatus(204);
		assertThat(unlockedAlready).hasStatus(204);
		assertThat(historyCount()).isEqualTo(before);
	}

	@Test
	@DisplayName("US2-AC3 회원 스스로 탈퇴·복구는 탈퇴 신청·탈퇴 취소 두 건만 남고(2026-12-27, 018 US6), 끝 시각이 지난 정지, "
		+ "사용자 만들기·비밀번호 초기화·역할 바꾸기는 작업 이력을 남기지 않는다")
	void otherActionsLeaveNoHistory() {
		assertThat(suspend(OTHER_ID, "READ_ONLY", "DAYS_7", REASON)).hasStatus(200);
		waitForMail(OTHER_EMAIL, AuthMail.ACCOUNT_SUSPENDED);
		int before = historyCount();

		String member = loggedIn(LOGIN_ID);
		assertThat(mvc.post().uri("/api/v1/users/me/withdrawal").header(HttpHeaders.AUTHORIZATION, member)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"password\":" + json(PASSWORD) + ",\"confirmation\":"
				+ json(MemberWithdrawalService.CONFIRMATION) + "}")
			.exchange()).hasStatus(200);
		Cookie recovery = login(LOGIN_ID, PASSWORD).getResponse().getCookie(RecoveryCookies.COOKIE);
		assertThat(mvc.post().uri("/api/v1/auth/recovery").cookie(recovery).exchange()).hasStatus(200);
		// moa 2026-12-27: 스펙 변경(023 FR-001·FR-007, 018 FR-033)으로 회원 스스로 탈퇴·복구는 두 건을 남긴다
		assertThat(historyCount()).isEqualTo(before + 2);
		assertThat(jdbcTemplate.queryForList("select action_type from tb_admin_action_history order by id desc limit 2",
			String.class)).containsExactly("WITHDRAWAL_CANCEL", "WITHDRAWAL_REQUEST");
		before = historyCount();
		expire(OTHER_ID);
		assertThat(mvc.get().uri(MY_SUSPENSION).header(HttpHeaders.AUTHORIZATION, member(OTHER_ID)).exchange())
			.hasStatus2xxSuccessful();
		assertThat(mvc.post().uri(USERS).header(HttpHeaders.AUTHORIZATION, admin)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"loginId\":\"hong\",\"name\":\"홍길동\",\"role\":\"USER\"}")
			.exchange()).hasStatus(201);
		assertThat(mvc.post().uri(USERS + "/" + ADMIN_ACCOUNT_ID + "/password-reset")
			.header(HttpHeaders.AUTHORIZATION, admin).exchange()).hasStatus(200);
		assertThat(mvc.put().uri(USERS + "/" + ADMIN_ACCOUNT_ID + "/role").header(HttpHeaders.AUTHORIZATION, admin)
			.contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"USER\"}").exchange()).hasStatus(200);

		assertThat(historyCount()).isEqualTo(before);
	}

	@Test
	@DisplayName("US2-AC4 작업 이력을 저장할 수 없으면 정지가 이루어지지 않고 오류가 나며 정지 메일도 가지 않는다")
	void historyFailureRollsBackSuspension() {
		doThrow(new IllegalStateException("작업 이력 저장 실패")).when(adminActionHistoryWriter).save(any());

		MvcTestResult result = suspend(MEMBER_ID, "READ_ONLY", "DAYS_7", REASON);

		assertThat(result).hasStatus5xxServerError();
		assertThat(count("select count(*) from tb_user_suspension where user_id = ?", MEMBER_ID)).isZero();
		assertThat(count("select count(*) from tb_user_suspension_history where user_id = ?", MEMBER_ID)).isZero();
		assertThat(historyCount()).isZero();
		pauseMillis(NO_MAIL_WAIT_MILLIS);
		assertThat(outbox().mails()).noneMatch(mail -> mail.mail() == AuthMail.ACCOUNT_SUSPENDED);
	}

	@Test
	@DisplayName("US3-AC1 최고 관리자가 목록을 열면 기록이 최신순으로 쪽을 나눠 작업 시각·종류·대상·작업자·사유·세부와 함께 보인다")
	void superAdminListsNewestFirst() {
		LocalDateTime now = LocalDateTime.now().withNano(0);
		insert("SUSPEND", LOGIN_ID, LOGIN_ID, MEMBER_TAG, REASON, now.minusDays(3));
		insert("LOCK", OTHER_LOGIN_ID, OTHER_LOGIN_ID, OTHER_TAG, null, now.minusDays(2));
		long newest = insert("ADMIN_DELETE", LOGIN_ID, LOGIN_ID, MEMBER_TAG, "삭제 사유", now.minusDays(1));

		MvcTestResult result = list("?page=0&size=2");

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.totalElements").isEqualTo(3);
		assertThat(result).bodyJson().extractingPath("$.totalPages").isEqualTo(2);
		assertThat(result).bodyJson().extractingPath("$.content[*].actionType").asArray()
			.containsExactly("ADMIN_DELETE", "LOCK");
		assertThat(result).bodyJson().extractingPath("$.content[0].id").isEqualTo((int)newest);
		assertThat(result).bodyJson().extractingPath("$.content[0].createdAt").isNotNull();
		assertThat(result).bodyJson().extractingPath("$.content[0].actor.loginId").isEqualTo("admin");
		assertThat(result).bodyJson().extractingPath("$.content[0].target.loginId").isEqualTo(LOGIN_ID);
		assertThat(result).bodyJson().extractingPath("$.content[0].target.nickname").isEqualTo(LOGIN_ID);
		assertThat(result).bodyJson().extractingPath("$.content[0].target.nicknameTag").isEqualTo(MEMBER_TAG);
		assertThat(result).bodyJson().extractingPath("$.content[0].reason").isEqualTo("삭제 사유");
		assertThat(result).bodyJson().extractingPath("$.content[0].details").isNotNull();
		assertThat(list("?page=1&size=2")).bodyJson().extractingPath("$.content[*].actionType").asArray()
			.containsExactly("SUSPEND");
	}

	@Test
	@DisplayName("US3-AC2 기간·작업 종류·작업자 아이디·대상 아이디를 함께 넣으면 모두 맞는 기록만 보이고 아이디는 정확히 같은 것만 찾는다")
	void filtersCombineWithAnd() {
		long match = insert("SUSPEND", LOGIN_ID, LOGIN_ID, MEMBER_TAG, REASON, LocalDateTime.of(2026, 12, 10, 9, 0));
		insert("SUSPEND", LOGIN_ID, LOGIN_ID, MEMBER_TAG, REASON, LocalDateTime.of(2026, 12, 1, 9, 0));
		insert("LOCK", LOGIN_ID, LOGIN_ID, MEMBER_TAG, null, LocalDateTime.of(2026, 12, 10, 10, 0));
		insert("SUSPEND", OTHER_LOGIN_ID, OTHER_LOGIN_ID, OTHER_TAG, REASON, LocalDateTime.of(2026, 12, 10, 11, 0));

		MvcTestResult result = list("?from=2026-12-05&to=2026-12-12&actionType=SUSPEND&actorLoginId=admin"
			+ "&targetLoginId=" + LOGIN_ID);
		MvcTestResult partial = list("?from=2026-12-05&to=2026-12-12&targetLoginId=kim");
		MvcTestResult otherActor = list("?actorLoginId=ops_admin");

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.content[*].id").asArray().containsExactly((int)match);
		assertThat(partial).bodyJson().extractingPath("$.totalElements").isEqualTo(0);
		assertThat(otherActor).bodyJson().extractingPath("$.totalElements").isEqualTo(0);
		assertThat(list("?from=2026-12-12&to=2026-12-05")).hasStatus(400).bodyJson().extractingPath("$.code")
			.isEqualTo("V001");
	}

	@Test
	@DisplayName("US3-AC3 작업 이력 조회 권한만 받은 운영자는 운영 아래 파기 이력 다음에 작업 이력을 보고 목록을 연다")
	void operatorWithReadPermissionSeesMenu() {
		String reader = operator(OPERATOR_ID, OPERATOR_LOGIN_ID, "ADMIN_ACTION_HISTORY_READ");

		MvcTestResult menus = mvc.get().uri("/api/v1/menus/me").header(HttpHeaders.AUTHORIZATION, reader).exchange();

		assertThat(menus).hasStatus(200);
		List<String> operations = JsonPath.read(body(menus), "$[0].children[*].name");
		assertThat(operations).containsSubsequence("파기 이력", "작업 이력");
		assertThat(operations.indexOf("작업 이력")).isEqualTo(operations.indexOf("파기 이력") + 1);
		assertThat(menus).bodyJson().extractingPath("$..[?(@.accessible == true)].name").asArray()
			.contains("작업 이력").doesNotContain("파기 이력", "사용자 관리");
		assertThat(mvc.get().uri(HISTORIES).header(HttpHeaders.AUTHORIZATION, reader).exchange()).hasStatus(200);
	}

	@Test
	@DisplayName("US3-AC4 작업 이력 조회 권한이 없는 운영자는 메뉴에 들어갈 수 없고 목록 요청이 권한 없음으로 막힌다")
	void operatorWithoutPermissionIsForbidden() {
		String other = operator(OPERATOR_ID, OPERATOR_LOGIN_ID, "USER_MANAGE");

		MvcTestResult menus = mvc.get().uri("/api/v1/menus/me").header(HttpHeaders.AUTHORIZATION, other).exchange();
		MvcTestResult listed = mvc.get().uri(HISTORIES).header(HttpHeaders.AUTHORIZATION, other).exchange();

		assertThat(menus).bodyJson().extractingPath("$..[?(@.accessible == true)].name").asArray()
			.doesNotContain("작업 이력");
		assertThat(listed).hasStatus(403);
	}

	@Test
	@DisplayName("US3-AC5 작업 이력은 고치거나 지우는 요청을 받지 않는다")
	void historiesAreReadOnly() {
		long id = insert("SUSPEND", LOGIN_ID, LOGIN_ID, MEMBER_TAG, REASON, LocalDateTime.now().minusDays(1));
		String item = HISTORIES + "/" + id;

		assertThat(mvc.post().uri(HISTORIES).header(HttpHeaders.AUTHORIZATION, admin)
			.contentType(MediaType.APPLICATION_JSON).content("{}").exchange()).hasStatus(405);
		assertThat(mvc.put().uri(HISTORIES).header(HttpHeaders.AUTHORIZATION, admin)
			.contentType(MediaType.APPLICATION_JSON).content("{}").exchange()).hasStatus(405);
		assertThat(mvc.patch().uri(HISTORIES).header(HttpHeaders.AUTHORIZATION, admin)
			.contentType(MediaType.APPLICATION_JSON).content("{}").exchange()).hasStatus(405);
		assertThat(mvc.delete().uri(HISTORIES).header(HttpHeaders.AUTHORIZATION, admin).exchange()).hasStatus(405);
		assertThat(mvc.delete().uri(item).header(HttpHeaders.AUTHORIZATION, admin).exchange())
			.hasStatus4xxClientError();
		assertThat(historyCount()).isEqualTo(1);
		assertThat(jdbcTemplate.queryForObject("select reason from tb_admin_action_history where id = ?",
			String.class, id)).isEqualTo(REASON);
	}

	@Test
	@DisplayName("US3-AC6 대상 계정이 파기된 기록은 대상 아이디·닉네임과 사유가 비고 종류·시각·작업자·세부는 그대로 보인다")
	void purgedTargetShowsErasedValues() {
		assertThat(suspend(MEMBER_ID, "READ_ONLY", "DAYS_7", REASON)).hasStatus(200);
		waitForMail(EMAIL, AuthMail.ACCOUNT_SUSPENDED);
		assertThat(adminDelete(MEMBER_ID, "삭제 사유")).hasStatus(204);
		waitForMail(EMAIL, AuthMail.ACCOUNT_DELETED_BY_ADMIN);
		deletedDaysAgo(MEMBER_ID, 31);
		memberPurgeApplication.purgeDue();

		MvcTestResult result = list("?targetUserId=" + MEMBER_ID);

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.content[*].actionType").asArray()
			.containsExactly("ADMIN_DELETE", "SUSPEND");
		assertThat(result).bodyJson().extractingPath("$.content[*].target.loginId").asArray().containsOnlyNulls();
		assertThat(result).bodyJson().extractingPath("$.content[*].target.nickname").asArray().containsOnlyNulls();
		assertThat(result).bodyJson().extractingPath("$.content[*].target.nicknameTag").asArray()
			.containsOnlyNulls();
		assertThat(result).bodyJson().extractingPath("$.content[*].reason").asArray().containsOnlyNulls();
		assertThat(result).bodyJson().extractingPath("$.content[*].target.userId").asArray()
			.containsOnly((int)MEMBER_ID);
		assertThat(result).bodyJson().extractingPath("$.content[*].actor.loginId").asArray().containsOnly("admin");
		assertThat(result).bodyJson().extractingPath("$.content[1].details.suspensionType").isEqualTo("READ_ONLY");
		assertThat(result).bodyJson().extractingPath("$.content[1].details.suspensionPeriod").isEqualTo("DAYS_7");
		assertThat(result).bodyJson().extractingPath("$.content[*].createdAt").asArray().doesNotContainNull();
	}

	@Test
	@DisplayName("US4-AC1 대상 계정 ID로 거르면 그 계정을 대상으로 한 기록만 보이고 같은 아이디를 나중에 쓴 다른 계정 기록은 섞이지 않는다")
	void targetUserIdFilterShowsOnlyThatAccount() {
		LocalDateTime now = LocalDateTime.now().withNano(0);
		long first = insertFor(MEMBER_ID, "SUSPEND", LOGIN_ID, now.minusDays(5));
		long second = insertFor(MEMBER_ID, "LOCK", LOGIN_ID, now.minusDays(4));
		insertFor(40L, "SUSPEND", LOGIN_ID, now.minusDays(1));
		insertFor(OTHER_ID, "LOCK", OTHER_LOGIN_ID, now.minusDays(2));

		MvcTestResult result = list("?targetUserId=" + MEMBER_ID + "&from=" + now.minusDays(365).toLocalDate()
			+ "&to=" + now.toLocalDate());

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.content[*].id").asArray()
			.containsExactly((int)second, (int)first);
		assertThat(list("?targetLoginId=" + LOGIN_ID)).bodyJson().extractingPath("$.totalElements").isEqualTo(3);
	}

	@Test
	@DisplayName("US5-AC1 366일 전 기록 2건과 364일 전 기록이 있으면 정리가 366일 전 2건만 지우고 행 삭제·2건·정리기 파기 이력을 남긴다")
	void cleanerDeletesExpiredHistories() {
		LocalDateTime now = LocalDateTime.now();
		insert("SUSPEND", LOGIN_ID, LOGIN_ID, MEMBER_TAG, REASON, now.minusDays(366));
		insert("LOCK", LOGIN_ID, LOGIN_ID, MEMBER_TAG, null, now.minusDays(366).minusHours(1));
		long kept = insert("UNLOCK", LOGIN_ID, LOGIN_ID, MEMBER_TAG, null, now.minusDays(364));

		adminActionHistoryCleaner.deleteExpired();

		assertThat(jdbcTemplate.queryForList("select id from tb_admin_action_history", Long.class))
			.containsExactly(kept);
		List<Map<String, Object>> logs = jdbcTemplate.queryForList(
			"select purge_method, purged_count, actor_type from tb_purge_log where target = 'ADMIN_ACTION_HISTORY'");
		assertThat(logs).hasSize(1);
		assertThat(logs.getFirst().get("purge_method")).isEqualTo("ROW_DELETE");
		assertThat(logs.getFirst().get("purged_count")).isEqualTo(2);
		assertThat(logs.getFirst().get("actor_type")).isEqualTo("SCHEDULER");
	}

	@Test
	@DisplayName("US5-AC2 정지·삭제 기록이 있는 회원이 파기되면 대상 아이디·닉네임#태그·사유만 지워지고 나머지는 남으며 파기 이력도 남는다")
	void memberPurgeErasesTargetValues() {
		assertThat(suspend(MEMBER_ID, "READ_ONLY", "DAYS_7", REASON)).hasStatus(200);
		waitForMail(EMAIL, AuthMail.ACCOUNT_SUSPENDED);
		assertThat(adminDelete(MEMBER_ID, "삭제 사유")).hasStatus(204);
		waitForMail(EMAIL, AuthMail.ACCOUNT_DELETED_BY_ADMIN);
		deletedDaysAgo(MEMBER_ID, 31);

		memberPurgeApplication.purgeDue();

		List<Map<String, Object>> rows = histories();
		assertThat(rows).extracting(row -> row.get("action_type")).containsExactly("SUSPEND", "ADMIN_DELETE");
		for (Map<String, Object> row : rows) {
			assertTarget(row, MEMBER_ID, null, null, null);
			assertThat(row.get("reason")).isNull();
			assertActor(row, SUPER_ADMIN_ID, "admin");
			assertThat(row.get("created_at")).isNotNull();
		}
		assertThat(rows.getFirst().get("suspension_type")).isEqualTo("READ_ONLY");
		assertThat(rows.getFirst().get("suspension_period")).isEqualTo("DAYS_7");
		List<Map<String, Object>> logs = jdbcTemplate.queryForList("select purge_method, purged_count, "
			+ "target_user_id from tb_purge_log where target = 'ADMIN_ACTION_HISTORY'");
		assertThat(logs).hasSize(1);
		assertThat(logs.getFirst().get("purge_method")).isEqualTo("COLUMN_ERASE");
		assertThat(logs.getFirst().get("purged_count")).isEqualTo(2);
		assertThat(logs.getFirst().get("target_user_id")).isEqualTo(MEMBER_ID);
		assertThat(count("select count(*) from tb_purge_log where target = 'MEMBER' and target_user_id = ?",
			MEMBER_ID)).isEqualTo(1);
	}

	@Test
	@DisplayName("US5-AC3 작업자로 남은 계정이 파기되면 그 계정이 작업자인 기록의 작업자 아이디가 지워지고 나머지는 남는다")
	void actorPurgeErasesActorLoginId() {
		String userManager = operator(OPERATOR_ID, OPERATOR_LOGIN_ID, "USER_MANAGE");
		assertThat(suspendAs(userManager, MEMBER_ID, "READ_ONLY", "DAYS_7", REASON)).hasStatus(200);
		waitForMail(EMAIL, AuthMail.ACCOUNT_SUSPENDED);
		// 관리자가 지운 관리자 계정은 파기되지 않는다(spec "알려진 한계"). 회원으로 바꾼 뒤 지워 파기 경로에 태운다 (research R7)
		assertThat(mvc.put().uri(USERS + "/" + OPERATOR_ID + "/role").header(HttpHeaders.AUTHORIZATION, admin)
			.contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"USER\"}").exchange()).hasStatus(200);
		assertThat(adminDelete(OPERATOR_ID, "퇴사")).hasStatus(204);
		deletedDaysAgo(OPERATOR_ID, 31);

		memberPurgeApplication.purgeDue();

		Map<String, Object> suspended = jdbcTemplate.queryForMap(
			"select * from tb_admin_action_history where action_type = 'SUSPEND'");
		assertActor(suspended, OPERATOR_ID, null);
		assertTarget(suspended, MEMBER_ID, LOGIN_ID, LOGIN_ID, MEMBER_TAG);
		assertThat(suspended.get("reason")).isEqualTo(REASON);
		assertThat(suspended.get("suspension_type")).isEqualTo("READ_ONLY");
		assertThat(list("?actionType=SUSPEND")).bodyJson().extractingPath("$.content[0].actor.loginId").isNull();
	}

	private void profile(long userId, String nicknameKey, String tag) {
		jdbcTemplate.update("insert into tb_user_profile (user_id, nickname_key, nickname_tag, created_at, updated_at) "
			+ "values (?, ?, ?, now(6), now(6))", userId, nicknameKey, tag);
	}

	private MvcTestResult list(String query) {
		return mvc.get().uri(HISTORIES + query).header(HttpHeaders.AUTHORIZATION, admin).exchange();
	}

	private MvcTestResult lock(long id) {
		return mvc.put().uri(USERS + "/" + id + "/lock").header(HttpHeaders.AUTHORIZATION, admin).exchange();
	}

	private MvcTestResult unlock(long id) {
		return mvc.delete().uri(USERS + "/" + id + "/lock").header(HttpHeaders.AUTHORIZATION, admin).exchange();
	}

	private MvcTestResult restore(long id, boolean unlock) {
		return mvc.post().uri(USERS + "/" + id + "/restore").header(HttpHeaders.AUTHORIZATION, admin)
			.contentType(MediaType.APPLICATION_JSON).content("{\"unlock\":" + unlock + "}").exchange();
	}

	private void deletedDaysAgo(long id, int days) {
		jdbcTemplate.update("update tb_user set deleted_at = ? where id = ?", LocalDateTime.now().minusDays(days), id);
	}

	private List<Map<String, Object>> histories() {
		return jdbcTemplate.queryForList("select * from tb_admin_action_history order by id");
	}

	private int historyCount() {
		return count("select count(*) from tb_admin_action_history");
	}

	private String restoreLockOf(long targetId) {
		return jdbcTemplate.queryForObject("select restore_lock from tb_admin_action_history "
			+ "where action_type = 'RESTORE' and target_user_id = ?", String.class, targetId);
	}

	/** 최고 관리자(admin)가 회원(MEMBER_ID 또는 OTHER_ID)에게 한 기록을 이 시각으로 넣는다. ID */
	private long insert(String type, String targetLoginId, String nickname, String tag, String reason,
		LocalDateTime createdAt) {
		long targetId = OTHER_LOGIN_ID.equals(targetLoginId) ? OTHER_ID : MEMBER_ID;
		jdbcTemplate.update("insert into tb_admin_action_history (action_type, actor_user_id, actor_login_id, "
			+ "target_user_id, target_login_id, target_nickname, target_nickname_tag, reason, suspension_type, "
			+ "suspension_period, created_at, updated_at) values (?, ?, 'admin', ?, ?, ?, ?, ?, ?, ?, ?, ?)",
			type, SUPER_ADMIN_ID, targetId, targetLoginId, nickname, tag, reason,
			"SUSPEND".equals(type) ? "READ_ONLY" : null, "SUSPEND".equals(type) ? "DAYS_7" : null, createdAt,
			createdAt);
		return jdbcTemplate.queryForObject("select max(id) from tb_admin_action_history", Long.class);
	}

	/** 대상 계정 ID와 그때 아이디를 정해 넣는다. ID */
	private long insertFor(long targetId, String type, String targetLoginId, LocalDateTime createdAt) {
		jdbcTemplate.update("insert into tb_admin_action_history (action_type, actor_user_id, actor_login_id, "
			+ "target_user_id, target_login_id, created_at, updated_at) values (?, ?, 'admin', ?, ?, ?, ?)", type,
			SUPER_ADMIN_ID, targetId, targetLoginId, createdAt, createdAt);
		return jdbcTemplate.queryForObject("select max(id) from tb_admin_action_history", Long.class);
	}

	private static void assertActor(Map<String, Object> row, long userId, String loginId) {
		assertThat(row.get("actor_user_id")).isEqualTo(userId);
		assertThat(row.get("actor_login_id")).isEqualTo(loginId);
	}

	private static void assertTarget(Map<String, Object> row, long userId, String loginId, String nickname,
		String tag) {
		assertThat(row.get("target_user_id")).isEqualTo(userId);
		assertThat(row.get("target_login_id")).isEqualTo(loginId);
		assertThat(row.get("target_nickname")).isEqualTo(nickname);
		assertThat(row.get("target_nickname_tag")).isEqualTo(tag);
	}

	private static void assertNoDetails(Map<String, Object> row) {
		assertThat(row.get("suspension_type")).isNull();
		assertThat(row.get("suspension_period")).isNull();
		assertThat(row.get("suspension_ends_at")).isNull();
		assertThat(row.get("previous_suspension_type")).isNull();
		assertThat(row.get("previous_suspension_period")).isNull();
		assertThat(row.get("restore_lock")).isNull();
	}

	/** 받는 주소와 메일 종류가 모두 맞는 메일이 올 때까지 기다린다 (주소만 보면 다른 종류의 메일을 집는다) */
	private OutboxMail waitForMail(String to, AuthMail kind) {
		return waitForMails(to, kind, 1).getFirst();
	}

	private List<OutboxMail> waitForMails(String to, AuthMail kind, int expected) {
		long deadline = System.currentTimeMillis() + MAIL_WAIT_MILLIS;
		while (System.currentTimeMillis() < deadline) {
			List<OutboxMail> found = outbox().mails().stream()
				.filter(mail -> mail.to().equals(to) && mail.mail() == kind).toList();
			if (found.size() >= expected) {
				return found;
			}
			pauseMillis(20);
		}
		throw new AssertionError(kind + " 메일이 " + expected + "통 오지 않았습니다");
	}
}
