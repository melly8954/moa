package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;

import jakarta.servlet.http.Cookie;

/**
 * 접속 차단 정지 회원은 정지 안내만 본다 (specs/021-member-suspension US3, FR-011, research R4·R5, P5).
 * 랜딩 로그인 폼·소셜 안내 문구는 프론트 단위 테스트(suspension-sign-in.dom.test.tsx)가 본다
 */
class AccessBlockedSuspensionAcceptanceTest extends SuspensionAcceptanceSupport {

	private static final String SOCIAL_EMAIL = "lee@example.com";
	private static final String SUBJECT = "google-sub-0001";

	@Test
	@DisplayName("US3-AC1 맞는 아이디·비밀번호로 로그인하면 A405로 로그인되지 않고 끝 시각(영구면 없음)과 운영 이메일을 받는다")
	void loginShowsSuspension() {
		MvcTestResult suspended = suspend(MEMBER_ID, "ACCESS_BLOCKED", "DAYS_7", REASON);
		suspend(OTHER_ID, "ACCESS_BLOCKED", "PERMANENT", REASON);

		MvcTestResult result = login(LOGIN_ID, PASSWORD);
		assertThat(result).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A405");
		assertThat(OffsetDateTime.parse(JsonPath.read(body(result), "$.details.until")).toInstant())
			.isEqualTo(OffsetDateTime.parse(JsonPath.read(body(suspended), "$.suspension.endsAt")).toInstant());
		assertThat(result).bodyJson().extractingPath("$.details.supportEmail").isEqualTo(SUPPORT);
		assertThat(result.getResponse().getCookie("refresh_token")).isNull();
		assertThat(body(result)).doesNotContain(REASON);

		MvcTestResult permanent = login(OTHER_LOGIN_ID, PASSWORD);
		assertThat(permanent).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A405");
		// 영구면 끝 시각이 없다: contracts대로 until 칸을 싣지 않으므로 칸이 없음을 본다 (2026-12-12 사용자 승인, PR CI에서 isNull이 경로 없음으로 실패)
		assertThat(permanent).bodyJson().doesNotHavePath("$.details.until");
	}

	@Test
	@DisplayName("US3-AC2 틀린 비밀번호는 정지하지 않은 회원과 같은 A006이고 정지 사실이 드러나지 않으며, 실패 횟수는 센다")
	void wrongPasswordLooksTheSame() {
		suspend(MEMBER_ID, "ACCESS_BLOCKED", "PERMANENT", REASON);

		MvcTestResult suspended = login(LOGIN_ID, "wrong-password");
		MvcTestResult normal = login(OTHER_LOGIN_ID, "wrong-password");

		assertThat(suspended).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A006");
		assertThat(normal).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A006");
		assertThat(JsonPath.<String>read(body(suspended), "$.message"))
			.isEqualTo(JsonPath.read(body(normal), "$.message"));
		assertThat(body(suspended)).doesNotContain("A405").doesNotContain("until");
		assertThat(count("select failed_count from tb_login_failure where login_key = ?", LOGIN_ID)).isOne();
	}

	@Test
	@DisplayName("US3-AC3 접속 차단 소셜 회원이 연결된 소셜 계정으로 로그인하면 suspended 안내로 가고 새 회원이 생기지 않는다")
	void socialLoginShowsSuspension() {
		long socialId = socialMember(SUBJECT, SOCIAL_EMAIL);
		suspend(socialId, "ACCESS_BLOCKED", "DAYS_30", REASON);
		Integer members = memberCount();

		MvcTestResult callback = callback("code-again", SUBJECT, SOCIAL_EMAIL);

		assertThat(location(callback)).startsWith("/sign-in?oauthError=suspended&suspendedUntil=");
		assertThat(callback.getResponse().getCookie("refresh_token")).isNull();
		assertThat(callback.getResponse().getCookie("oauth_signup")).isNull();
		assertThat(memberCount()).isEqualTo(members);

		suspend(socialId, "ACCESS_BLOCKED", "PERMANENT", REASON);
		assertThat(location(callback("code-third", SUBJECT, SOCIAL_EMAIL))).isEqualTo("/sign-in?oauthError=suspended");
	}

	@Test
	@DisplayName("US3-AC4 여러 기기에 로그인해 둔 회원을 접속 차단하면 모든 기기의 다음 요청이 A002이고 토큰 연장도 막힌다")
	void existingSessionsAreCut() {
		MvcTestResult first = login(LOGIN_ID, PASSWORD);
		MvcTestResult second = login(LOGIN_ID, PASSWORD);
		Cookie refresh = first.getResponse().getCookie("refresh_token");

		suspend(MEMBER_ID, "ACCESS_BLOCKED", "DAYS_1", REASON);

		for (MvcTestResult device : new MvcTestResult[] {first, second}) {
			String access = "Bearer " + JsonPath.read(body(device), "$.accessToken");
			assertThat(mvc.get().uri("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, access).exchange())
				.hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A002");
		}
		assertThat(mvc.post().uri(REFRESH).cookie(refresh).exchange()).hasStatus(401);
		assertThat(count("select count(*) from tb_refresh_token where user_id = ? and revoked_at is null", MEMBER_ID))
			.isZero();
	}

	@Test
	@DisplayName("US3-AC5 접속 차단 회원의 아이디·비밀번호 로그인과 소셜 로그인은 접속 이력에 A405로 남는다")
	void loginHistoryRecordsA405() {
		long socialId = socialMember(SUBJECT, SOCIAL_EMAIL);
		suspend(MEMBER_ID, "ACCESS_BLOCKED", "DAYS_7", REASON);
		suspend(socialId, "ACCESS_BLOCKED", "DAYS_7", REASON);

		login(LOGIN_ID, PASSWORD);
		callback("code-again", SUBJECT, SOCIAL_EMAIL);

		MvcTestResult histories = mvc.get().uri("/api/v1/admin/login-histories?success=false")
			.header(HttpHeaders.AUTHORIZATION, admin).exchange();
		assertThat(histories).bodyJson().extractingPath("$.content[*].failureCode").asArray()
			.containsExactlyInAnyOrder("A405", "A405");
	}

	@Test
	@DisplayName("US3-AC6 접속 차단 정지가 풀리면(관리자 해제, 끝 시각 지남) 정지 전과 같이 로그인된다")
	void releasedMemberLogsIn() {
		suspend(MEMBER_ID, "ACCESS_BLOCKED", "DAYS_30", REASON);
		suspend(OTHER_ID, "ACCESS_BLOCKED", "DAYS_1", REASON);

		release(MEMBER_ID);
		expire(OTHER_ID);

		assertThat(login(LOGIN_ID, PASSWORD)).hasStatus(200);
		assertThat(login(OTHER_LOGIN_ID, PASSWORD)).hasStatus(200);
	}
}
