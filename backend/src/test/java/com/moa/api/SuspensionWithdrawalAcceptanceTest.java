package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.moa.api.service.user.MemberWithdrawalService;
import com.moa.common.security.recovery.RecoveryCookies;

import jakarta.servlet.http.Cookie;

/**
 * 정지 중 탈퇴와 관리자 삭제 (specs/021-member-suspension US4, FR-013, D4, research R13, P11).
 * 탈퇴 요청은 018 새 모양(지금 비밀번호 + "탈퇴하겠습니다")이다. 설정 화면의 꺼진 탈퇴 줄은 프론트 단위 테스트가 본다
 */
class SuspensionWithdrawalAcceptanceTest extends SuspensionAcceptanceSupport {

	private static final String WITHDRAWAL = "/api/v1/users/me/withdrawal";
	private static final String RECOVERY = "/api/v1/auth/recovery";

	@Test
	@DisplayName("US4-AC1 영구 정지 회원은 탈퇴할 수 없고 A407이다. 비밀번호·확인 문구가 틀려도 먼저 A407이다")
	void permanentCannotWithdraw() {
		suspend(MEMBER_ID, "READ_ONLY", "PERMANENT", REASON);

		MvcTestResult right = withdraw(PASSWORD, MemberWithdrawalService.CONFIRMATION);
		MvcTestResult wrong = withdraw("wrong-password", "아니요");

		assertThat(right).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("A407");
		assertThat(wrong).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("A407");
		assertThat(withdrawnAt(MEMBER_ID)).isNull();
	}

	@Test
	@DisplayName("US4-AC2 기간 정지 회원은 018대로 탈퇴되고 유예가 시작된다")
	void termSuspendedCanWithdraw() {
		suspend(MEMBER_ID, "READ_ONLY", "DAYS_7", REASON);

		assertThat(withdraw(PASSWORD, MemberWithdrawalService.CONFIRMATION)).hasStatus(200).bodyJson()
			.extractingPath("$.purgeAt").asString().isNotBlank();
		assertThat(withdrawnAt(MEMBER_ID)).isNotNull();
	}

	@Test
	@DisplayName("US4-AC3 기간 정지 중 탈퇴하고 복구하면 정지가 원래 끝 시각 그대로이고, 접속 차단이면 복구 뒤 A405다")
	void recoveryKeepsSuspension() {
		suspend(MEMBER_ID, "READ_ONLY", "DAYS_7", REASON);
		LocalDateTime endsAt = suspensionEndsAt(MEMBER_ID);
		withdraw(PASSWORD, MemberWithdrawalService.CONFIRMATION);

		assertThat(recover(recoveryCookie(LOGIN_ID))).hasStatus(200);
		assertThat(withdrawnAt(MEMBER_ID)).isNull();
		assertThat(suspensionEndsAt(MEMBER_ID)).isEqualTo(endsAt);
		assertThat(mvc.get().uri(MY_SUSPENSION).header(HttpHeaders.AUTHORIZATION, member(MEMBER_ID)).exchange())
			.hasStatus(200).bodyJson().extractingPath("$.type").isEqualTo("READ_ONLY");

		// 접속 차단 회원은 로그인해 탈퇴할 수 없어, 탈퇴한 뒤 종류만 바꿔 둔다
		withdraw(PASSWORD, MemberWithdrawalService.CONFIRMATION);
		jdbcTemplate.update("update tb_user_suspension set type = 'ACCESS_BLOCKED' where user_id = ?", MEMBER_ID);
		MvcTestResult recovered = recover(recoveryCookie(LOGIN_ID));
		assertThat(recovered).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A405");
		assertThat(recovered.getResponse().getCookie("refresh_token")).isNull();
		assertThat(withdrawnAt(MEMBER_ID)).isNull();
		assertThat(suspensionEndsAt(MEMBER_ID)).isEqualTo(endsAt);
	}

	@Test
	@DisplayName("US4-AC4 영구 정지 회원은 관리자가 지울 수 없고(A407), 한꺼번에 지우기에 섞이면 아무것도 지우지 않고 그 회원을 알린다")
	void permanentCannotBeDeleted() {
		suspend(MEMBER_ID, "READ_ONLY", "PERMANENT", REASON);

		assertThat(adminDelete(MEMBER_ID, "운영 정책 위반")).hasStatus(409).bodyJson().extractingPath("$.code")
			.isEqualTo("A407");
		MvcTestResult bulk = adminBulkDelete("[" + OTHER_ID + "," + MEMBER_ID + "]", "운영 정책 위반");
		assertThat(bulk).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("A407");
		assertThat(bulk).bodyJson().extractingPath("$.details.ids").asArray().containsExactly((int)MEMBER_ID);
		assertThat(count("select count(*) from tb_user where deleted_at is not null")).isZero();
	}

	@Test
	@DisplayName("US4-AC5 기간 정지 회원은 관리자가 지우고 30일 안에 복구할 수 있고, 복구 뒤 정지는 원래 끝 시각 그대로다")
	void termSuspendedDeleteAndRestore() {
		suspend(MEMBER_ID, "ACCESS_BLOCKED", "DAYS_30", REASON);
		LocalDateTime endsAt = suspensionEndsAt(MEMBER_ID);

		assertThat(adminDelete(MEMBER_ID, "운영 정책 위반")).hasStatus(204);
		assertThat(mvc.post().uri(USERS + "/" + MEMBER_ID + "/restore").header(HttpHeaders.AUTHORIZATION, admin)
			.exchange()).hasStatus(200);

		assertThat(suspensionEndsAt(MEMBER_ID)).isEqualTo(endsAt);
		assertThat(adminGet(MEMBER_ID)).bodyJson().extractingPath("$.suspension.type").isEqualTo("ACCESS_BLOCKED");
		assertThat(login(LOGIN_ID, PASSWORD)).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A405");
	}

	private MvcTestResult withdraw(String password, String confirmation) {
		return mvc.post().uri(WITHDRAWAL).header(HttpHeaders.AUTHORIZATION, member(MEMBER_ID))
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"password\":" + json(password) + ",\"confirmation\":" + json(confirmation) + "}").exchange();
	}

	private Cookie recoveryCookie(String loginId) {
		MvcTestResult login = login(loginId, PASSWORD);
		assertThat(login).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A401");
		return login.getResponse().getCookie(RecoveryCookies.COOKIE);
	}

	private MvcTestResult recover(Cookie cookie) {
		return mvc.post().uri(RECOVERY).cookie(cookie).exchange();
	}

	private LocalDateTime withdrawnAt(long userId) {
		return jdbcTemplate.queryForObject("select withdrawn_at from tb_user where id = ?", LocalDateTime.class,
			userId);
	}
}
