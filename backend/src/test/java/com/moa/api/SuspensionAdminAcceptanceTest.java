package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.moa.common.mail.AuthMail;
import com.moa.common.mail.FakeAuthMailSender.OutboxMail;
import com.moa.common.mail.SuspensionNotice;

/**
 * 관리자가 회원을 정지하고 푼다 (specs/021-member-suspension US1, FR-001~FR-005·FR-012·FR-017·FR-018, D4·D6·D7).
 * 화면 쪽(드로어 정지 구역·창의 단추 끄기)은 프론트 단위 테스트(admin-suspension.dom.test.tsx)가 본다
 */
class SuspensionAdminAcceptanceTest extends SuspensionAcceptanceSupport {

	@Test
	@DisplayName("US1-AC1 회원을 종류·기간·사유로 정지하면 저장되고 하나 조회·목록에 종류와 끝 시각(영구면 null)이 보인다")
	void suspendShowsInAdmin() {
		MvcTestResult suspended = suspend(MEMBER_ID, "READ_ONLY", "DAYS_7", "  " + REASON + "  ");
		suspend(OTHER_ID, "ACCESS_BLOCKED", "PERMANENT", REASON);

		assertThat(suspended).hasStatus(200);
		assertThat(suspended).bodyJson().extractingPath("$.suspension.type").isEqualTo("READ_ONLY");
		assertThat(suspended).bodyJson().extractingPath("$.suspension.period").isEqualTo("DAYS_7");
		assertThat(suspended).bodyJson().extractingPath("$.suspension.reason").isEqualTo(REASON);
		OffsetDateTime startedAt = OffsetDateTime.parse(JsonPath.read(body(suspended), "$.suspension.startedAt"));
		OffsetDateTime endsAt = OffsetDateTime.parse(JsonPath.read(body(suspended), "$.suspension.endsAt"));
		assertThat(endsAt).isEqualTo(startedAt.plusDays(7));
		assertThat(adminGet(MEMBER_ID)).bodyJson().extractingPath("$.suspension.type").isEqualTo("READ_ONLY");
		assertThat(adminGet(OTHER_ID)).bodyJson().extractingPath("$.suspension.endsAt").isNull();

		MvcTestResult list = adminList("suspended=true");
		assertThat(list).bodyJson().extractingPath("$.totalElements").isEqualTo(2);
		assertThat(adminList("keyword=" + LOGIN_ID)).bodyJson().extractingPath("$.content[0].suspension.type")
			.isEqualTo("READ_ONLY");
	}

	@Test
	@DisplayName("US1-AC2 사유가 비었거나 2자 미만·200자 초과, 기간·종류가 없으면 V001로 막히고 정지되지 않는다")
	void invalidRequestIsRejected() {
		List<MvcTestResult> results = List.of(suspend(MEMBER_ID, "READ_ONLY", "DAYS_1", null),
			suspend(MEMBER_ID, "READ_ONLY", "DAYS_1", " 가 "),
			suspend(MEMBER_ID, "READ_ONLY", "DAYS_1", "가".repeat(201)),
			suspend(MEMBER_ID, "READ_ONLY", null, REASON), suspend(MEMBER_ID, null, "DAYS_1", REASON));

		assertThat(results).allSatisfy(
			result -> assertThat(result).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("V001"));
		assertThat(count("select count(*) from tb_user_suspension_history")).isZero();
	}

	@Test
	@DisplayName("US1-AC3 관리자 계정·시스템 계정은 정지할 수 없고(B001), 사용자 관리 권한이 없으면 A005다")
	void onlyMembersCanBeSuspended() {
		String noUserManage = operator(30L, "security_op", "LOGIN_HISTORY_READ");

		assertThat(suspend(ADMIN_ACCOUNT_ID, "READ_ONLY", "DAYS_1", REASON)).hasStatus(409).bodyJson()
			.extractingPath("$.code").isEqualTo("B001");
		assertThat(suspend(SYSTEM_ID, "READ_ONLY", "DAYS_1", REASON)).hasStatus(409);
		assertThat(suspendAs(noUserManage, MEMBER_ID, "READ_ONLY", "DAYS_1", REASON)).hasStatus(403).bodyJson()
			.extractingPath("$.code").isEqualTo("A005");
		assertThat(suspend(999L, "READ_ONLY", "DAYS_1", REASON)).hasStatus(404);
		assertThat(count("select count(*) from tb_user_suspension")).isZero();
	}

	@Test
	@DisplayName("US1-AC4 정지하면 회원 이메일로 종류·시작·끝(한국 시각, 영구는 해제될 때까지)·사유·운영 이메일 메일이 가고, 주소가 없으면 NONE으로 메일 없이 정지된다")
	void suspensionMail() {
		assertThat(suspend(MEMBER_ID, "ACCESS_BLOCKED", "DAYS_3", REASON)).bodyJson().extractingPath("$.noticeChannel")
			.isEqualTo("MEMBER_EMAIL");

		OutboxMail mail = waitForMail(EMAIL);
		LocalDateTime startedAt = jdbcTemplate.queryForObject(
			"select started_at from tb_user_suspension_history where user_id = ?", LocalDateTime.class, MEMBER_ID);
		assertThat(mail.mail()).isEqualTo(AuthMail.ACCOUNT_SUSPENDED);
		assertThat(mail.subject()).isEqualTo("[moa] 계정 이용이 정지됐어요");
		assertThat(mail.body()).contains("정지 종류: 접속 차단")
			.contains("시작: " + seoul(startedAt))
			.contains("끝: " + seoul(startedAt.plusDays(3)))
			.contains("사유: " + REASON)
			.contains(SUPPORT);

		jdbcTemplate.update("delete from tb_user_email where user_id = ?", OTHER_ID);
		outbox().clear();
		MvcTestResult noAddress = suspend(OTHER_ID, "READ_ONLY", "PERMANENT", REASON);
		assertThat(noAddress).hasStatus(200).bodyJson().extractingPath("$.noticeChannel").isEqualTo("NONE");
		pauseMillis(NO_MAIL_WAIT_MILLIS);
		assertThat(outbox().mails()).isEmpty();
		assertThat(count("select count(*) from tb_user_suspension where user_id = ?", OTHER_ID)).isOne();
	}

	@Test
	@DisplayName("US1-AC5 정지를 풀면 바로 쓸 수 있고, 해제 메일이 가고, 이력에 해제한 관리자와 시각이 남는다")
	void releaseRestoresAccess() {
		suspend(MEMBER_ID, "READ_ONLY", "DAYS_30", REASON);
		waitForMail(EMAIL);
		outbox().clear();

		assertThat(release(MEMBER_ID)).hasStatus(204);

		assertThat(mvc.get().uri(MY_SUSPENSION).header(HttpHeaders.AUTHORIZATION, member(MEMBER_ID)).exchange())
			.hasStatus(204);
		assertThat(adminGet(MEMBER_ID)).bodyJson().extractingPath("$.suspension").isNull();
		OutboxMail mail = waitForMail(EMAIL);
		assertThat(mail.mail()).isEqualTo(AuthMail.ACCOUNT_SUSPENSION_RELEASED);
		assertThat(mail.subject()).isEqualTo("[moa] 계정 정지가 풀렸어요");
		MvcTestResult history = history(MEMBER_ID, 0);
		assertThat(history).bodyJson().extractingPath("$.content[0].end.type").isEqualTo("RELEASED");
		assertThat(history).bodyJson().extractingPath("$.content[0].end.by.id").isEqualTo(2);
		assertThat(history).bodyJson().extractingPath("$.content[0].end.at").asString().isNotBlank();
		assertThat(release(MEMBER_ID)).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B001");
	}

	@Test
	@DisplayName("US1-AC6 끝 시각이 지나면 작업 없이 정지가 아니고, 목록·하나 조회에 보이지 않고, 메일은 가지 않는다")
	void expiredSuspensionEndsByItself() {
		suspend(MEMBER_ID, "ACCESS_BLOCKED", "DAYS_1", REASON);
		waitForMail(EMAIL);
		outbox().clear();

		expire(MEMBER_ID);

		assertThat(login(LOGIN_ID, PASSWORD)).hasStatus(200);
		assertThat(adminGet(MEMBER_ID)).bodyJson().extractingPath("$.suspension").isNull();
		assertThat(adminList("suspended=true")).bodyJson().extractingPath("$.totalElements").isEqualTo(0);
		assertThat(history(MEMBER_ID, 0)).bodyJson().extractingPath("$.content[0].end.type").isEqualTo("EXPIRED");
		pauseMillis(NO_MAIL_WAIT_MILLIS);
		assertThat(outbox().mails()).isEmpty();
	}

	@Test
	@DisplayName("US1-AC7 정지 중에 다시 정지하면 새 정지가 지금부터 걸리고, 이전 정지는 이력에 바뀜으로 끝나고, 메일은 한 통이다")
	void suspendAgainReplaces() {
		suspend(MEMBER_ID, "READ_ONLY", "DAYS_30", REASON);
		waitForMail(EMAIL);
		outbox().clear();

		assertThat(suspend(MEMBER_ID, "ACCESS_BLOCKED", "DAYS_1", "다른 사유")).hasStatus(200);

		assertThat(adminGet(MEMBER_ID)).bodyJson().extractingPath("$.suspension.type").isEqualTo("ACCESS_BLOCKED");
		assertThat(count("select count(*) from tb_user_suspension")).isOne();
		MvcTestResult history = history(MEMBER_ID, 0);
		assertThat(history).bodyJson().extractingPath("$.content[0].end").isNull();
		assertThat(history).bodyJson().extractingPath("$.content[1].end.type").isEqualTo("REPLACED");
		waitForMail(EMAIL);
		pauseMillis(NO_MAIL_WAIT_MILLIS);
		assertThat(outbox().mails()).hasSize(1);
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	@DisplayName("US1-AC8 메일을 보내지 못해도 정지·해제는 저장되고, 로그에 이메일 원문·사유가 없다")
	void mailFailureKeepsSuspension(CapturedOutput output) {
		doThrow(new IllegalStateException("smtp down")).when(authMailSender)
			.sendSuspension(anyString(), any(AuthMail.class), any(SuspensionNotice.class));

		assertThat(suspend(MEMBER_ID, "READ_ONLY", "DAYS_7", REASON)).hasStatus(200);
		pauseMillis(NO_MAIL_WAIT_MILLIS);
		assertThat(count("select count(*) from tb_user_suspension where user_id = ?", MEMBER_ID)).isOne();
		assertThat(release(MEMBER_ID)).hasStatus(204);
		pauseMillis(NO_MAIL_WAIT_MILLIS);

		assertThat(count("select count(*) from tb_user_suspension where user_id = ?", MEMBER_ID)).isZero();
		assertThat(output.getAll()).contains("정지 알림 메일을 보내지 못했습니다").doesNotContain(EMAIL)
			.doesNotContain(REASON);
	}

	@Test
	@DisplayName("US1-AC9 정지 이력은 정지한 관리자·시각·종류·기간·사유·끝(해제·바뀜·기간 끝남)이 최근 것부터 5개씩 보인다")
	void historyNewestFirst() {
		suspend(MEMBER_ID, "READ_ONLY", "DAYS_1", "첫 사유");
		expire(MEMBER_ID);
		suspend(MEMBER_ID, "READ_ONLY", "DAYS_3", "둘째 사유");
		suspend(MEMBER_ID, "ACCESS_BLOCKED", "DAYS_7", "셋째 사유");
		release(MEMBER_ID);
		for (int i = 0; i < 3; i++) {
			suspend(MEMBER_ID, "READ_ONLY", "DAYS_1", "사유 " + i);
		}

		MvcTestResult first = history(MEMBER_ID, 0);
		assertThat(first).bodyJson().extractingPath("$.totalElements").isEqualTo(6);
		assertThat(first).bodyJson().extractingPath("$.content.length()").isEqualTo(5);
		assertThat(first).bodyJson().extractingPath("$.content[0].reason").isEqualTo("사유 2");
		assertThat(first).bodyJson().extractingPath("$.content[0].suspendedBy.id").isEqualTo(2);
		assertThat(first).bodyJson().extractingPath("$.content[0].suspendedBy.name").asString().isNotBlank();
		assertThat(first).bodyJson().extractingPath("$.content[3].reason").isEqualTo("셋째 사유");
		assertThat(first).bodyJson().extractingPath("$.content[3].end.type").isEqualTo("RELEASED");
		assertThat(first).bodyJson().extractingPath("$.content[4].end.type").isEqualTo("REPLACED");
		MvcTestResult second = history(MEMBER_ID, 1);
		assertThat(second).bodyJson().extractingPath("$.content[0].reason").isEqualTo("첫 사유");
		assertThat(second).bodyJson().extractingPath("$.content[0].end.type").isEqualTo("EXPIRED");
		assertThat(second).bodyJson().extractingPath("$.content[0].end.by").isNull();
	}

	@Test
	@DisplayName("Edge 영구 정지와 지우기를 동시에 하면 차례로 돌아, 영구 정지 회원이 지워지는 일 없이 결과가 하나로 정해진다")
	void concurrentPermanentSuspendAndDelete() throws Exception {
		for (long id = 100; id < 106; id++) {
			basicMember(id, "race_" + id, "race" + id + "@example.com");
			long target = id;
			List<MvcTestResult> results = runTogether(() -> suspend(target, "READ_ONLY", "PERMANENT", REASON),
				() -> adminDelete(target, "운영 정책 위반"));

			assertDecidedOnce(target, results.get(0), results.get(1));
		}
	}

	@Test
	@DisplayName("Edge 한꺼번에 지우기와 그 안 회원의 영구 정지를 동시에 하면 교착 없이 차례로 돌고, 영구 정지 회원은 지워지지 않는다")
	void concurrentPermanentSuspendAndBulkDelete() throws Exception {
		for (long id = 200; id < 206; id += 2) {
			basicMember(id, "bulk_" + id, "bulk" + id + "@example.com");
			basicMember(id + 1, "bulk_" + (id + 1), "bulk" + (id + 1) + "@example.com");
			long first = id;
			long second = id + 1;
			List<MvcTestResult> results = runTogether(() -> suspend(second, "READ_ONLY", "PERMANENT", REASON),
				() -> adminBulkDelete("[" + second + "," + first + "]", "운영 정책 위반"));

			assertDecidedOnce(second, results.get(0), results.get(1));
			// 한꺼번에 지우기는 하나라도 못 지우면 아무것도 지우지 않는다
			assertThat(isDeleted(first)).isEqualTo(isDeleted(second));
		}
	}

	/** 정지가 먼저면 지우기가 A407(안 지워짐), 지우기가 먼저면 정지가 B001(지운 계정)이고 정지가 없다 */
	private void assertDecidedOnce(long target, MvcTestResult suspend, MvcTestResult delete) {
		boolean deleted = isDeleted(target);
		boolean suspended = count("select count(*) from tb_user_suspension where user_id = ?", target) > 0;
		assertThat(deleted && suspended).as("영구 정지 회원이 지워졌다").isFalse();
		if (deleted) {
			assertThat(code(suspend)).isEqualTo("B001");
			assertThat(delete.getResponse().getStatus()).isIn(200, 204);
		} else {
			assertThat(suspend).hasStatus(200);
			assertThat(code(delete)).isEqualTo("A407");
			assertThat(suspended).isTrue();
		}
	}

	private boolean isDeleted(long id) {
		return jdbcTemplate.queryForObject("select deleted_at is not null from tb_user where id = ?", Boolean.class,
			id);
	}
}
