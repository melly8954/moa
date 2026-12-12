package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.util.UriComponentsBuilder;

import com.moa.api.application.v1.user.MemberPurgeApplication;
import com.moa.api.service.user.MemberWithdrawalService;
import com.moa.common.mail.AuthMail;

import jakarta.servlet.http.Cookie;

/**
 * 기간 정지 중 탈퇴한 사람은 남은 기간 동안 다시 가입하지 못한다 (specs/021-member-suspension US5, FR-014~FR-016, D5).
 * 따로 기록하지 않고 탈퇴 유예 중 남는 이메일 점유·소셜 연결로 지켜지는지를 본다. US5-AC5는 SuspensionStartupGuardTest가 본다
 */
class RejoinAfterSuspensionAcceptanceTest extends SuspensionAcceptanceSupport {

	private static final String EMAIL_CODES = "/api/v1/auth/sign-up/email-codes";
	private static final String ACCOUNTS = "/api/v1/users/me/social-accounts";
	private static final String SOCIAL_EMAIL = "lee@example.com";
	private static final String SUBJECT = "google-sub-0001";

	@Autowired
	private MemberPurgeApplication memberPurgeApplication;

	@Test
	@DisplayName("US5-AC1 30일 정지 회원이 탈퇴해 유예 중이면 같은 이메일 기본 가입은 019 이메일 중복과 같고(이미 가입 메일) 회원이 늘지 않는다")
	void withdrawnEmailCannotSignUp() {
		suspend(MEMBER_ID, "READ_ONLY", "DAYS_30", REASON);
		withdraw(MEMBER_ID, PASSWORD);
		waitForMail(EMAIL);
		outbox().clear();
		Integer members = memberCount();

		MvcTestResult fresh = requestCode("new@example.com");
		MvcTestResult result = requestCode(EMAIL);

		assertThat(result).hasStatus(202);
		assertThat(body(result)).isEqualTo(body(fresh));
		assertThat(waitForMail(EMAIL).mail()).isEqualTo(AuthMail.ALREADY_REGISTERED);
		assertThat(body(result)).doesNotContain("정지");
		assertThat(memberCount()).isEqualTo(members);
	}

	@Test
	@DisplayName("US5-AC2 30일 정지 소셜 회원이 탈퇴해 유예 중이면 같은 소셜 계정 로그인은 018 복구 안내이고 새 회원이 없다")
	void withdrawnSocialShowsRecovery() {
		long socialId = socialMember(SUBJECT, SOCIAL_EMAIL);
		suspend(socialId, "READ_ONLY", "DAYS_30", REASON);
		withdraw(socialId, null);
		Integer members = memberCount();

		MvcTestResult callback = callback("code-again", SUBJECT, SOCIAL_EMAIL);

		assertThat(location(callback)).startsWith("/sign-in/recover");
		assertThat(callback.getResponse().getCookie("oauth_signup")).isNull();
		assertThat(memberCount()).isEqualTo(members);
	}

	@Test
	@DisplayName("US5-AC3 유예 중인 그 소셜 계정을 다른 회원이 설정에서 연결하면 inUse(A012)로 막힌다")
	void withdrawnSocialCannotBeConnected() {
		long socialId = socialMember(SUBJECT, SOCIAL_EMAIL);
		suspend(socialId, "READ_ONLY", "DAYS_30", REASON);
		withdraw(socialId, null);

		MvcTestResult callback = connectCallback(OTHER_ID, "code-link", SUBJECT, SOCIAL_EMAIL);

		assertThat(location(callback)).isEqualTo("/settings?socialLink=inUse&provider=google");
		assertThat(count("select count(*) from tb_user_social_account where user_id = ?", OTHER_ID)).isZero();
	}

	@Test
	@DisplayName("US5-AC4 30일 정지 회원을 관리자가 지웠으면(30일 안) 같은 이메일 가입·연결된 소셜 계정 로그인으로 새 회원이 생기지 않는다")
	void adminDeletedCannotRejoin() {
		long socialId = socialMember(SUBJECT, SOCIAL_EMAIL);
		suspend(MEMBER_ID, "ACCESS_BLOCKED", "DAYS_30", REASON);
		suspend(socialId, "ACCESS_BLOCKED", "DAYS_30", REASON);
		assertThat(adminDelete(MEMBER_ID, "운영 정책 위반")).hasStatus(204);
		assertThat(adminDelete(socialId, "운영 정책 위반")).hasStatus(204);
		waitForMail(EMAIL);
		waitForMail(SOCIAL_EMAIL);
		outbox().clear();
		Integer members = memberCount();

		assertThat(requestCode(EMAIL)).hasStatus(202);
		assertThat(waitForMail(EMAIL).mail()).isNotEqualTo(AuthMail.SIGNUP_CODE);
		MvcTestResult callback = callback("code-again", SUBJECT, SOCIAL_EMAIL);
		assertThat(location(callback)).isEqualTo("/sign-in?oauthError=deletedByAdmin");
		assertThat(memberCount()).isEqualTo(members);
	}

	@Test
	@DisplayName("US5-AC6 영구 정지 회원의 이메일 가입·소셜 로그인은 이메일 점유와 소셜 연결 때문에 새 회원이 생기지 않는다")
	void permanentCannotRejoin() {
		long socialId = socialMember(SUBJECT, SOCIAL_EMAIL);
		suspend(MEMBER_ID, "READ_ONLY", "PERMANENT", REASON);
		suspend(socialId, "ACCESS_BLOCKED", "PERMANENT", REASON);
		waitForMail(EMAIL);
		outbox().clear();
		Integer members = memberCount();

		assertThat(requestCode(EMAIL)).hasStatus(202);
		assertThat(waitForMail(EMAIL).mail()).isEqualTo(AuthMail.ALREADY_REGISTERED);
		assertThat(location(callback("code-again", SUBJECT, SOCIAL_EMAIL))).isEqualTo("/sign-in?oauthError=suspended");
		assertThat(memberCount()).isEqualTo(members);
	}

	@Test
	@DisplayName("US5-AC7 정지 중 탈퇴한 회원이 파기되면 정지 기록이 어디에도 없고, 같은 이메일·소셜 계정으로 새로 가입할 수 있다")
	void purgedMemberCanRejoin() {
		long socialId = socialMember(SUBJECT, SOCIAL_EMAIL);
		suspend(MEMBER_ID, "READ_ONLY", "DAYS_30", REASON);
		suspend(socialId, "READ_ONLY", "DAYS_1", REASON);
		withdraw(MEMBER_ID, PASSWORD);
		withdraw(socialId, null);
		LocalDateTime longAgo = LocalDateTime.now().minusDays(31);
		jdbcTemplate.update("update tb_user set withdrawn_at = ? where id in (?, ?)", longAgo, MEMBER_ID, socialId);
		jdbcTemplate.update("update tb_user_suspension set ends_at = ?", longAgo.plusDays(1));

		assertThat(memberPurgeApplication.purgeDue()).isEqualTo(2);

		assertThat(count("select count(*) from tb_user_suspension where user_id in (?, ?)", MEMBER_ID, socialId))
			.isZero();
		assertThat(count("select count(*) from tb_user_suspension_history where user_id in (?, ?)", MEMBER_ID,
			socialId)).isZero();
		outbox().clear();
		assertThat(requestCode(EMAIL)).hasStatus(202);
		assertThat(waitForMail(EMAIL).mail()).isEqualTo(AuthMail.SIGNUP_CODE);
		MvcTestResult callback = callback("code-again", SUBJECT, SOCIAL_EMAIL);
		assertThat(callback.getResponse().getCookie("oauth_signup")).isNotNull();
	}

	private void withdraw(long userId, String password) {
		assertThat(mvc.post().uri("/api/v1/users/me/withdrawal").header(HttpHeaders.AUTHORIZATION, member(userId))
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"password\":" + json(password) + ",\"confirmation\":\"" + MemberWithdrawalService.CONFIRMATION
				+ "\"}")
			.exchange()).hasStatus(200);
	}

	private MvcTestResult requestCode(String email) {
		return mvc.post().uri(EMAIL_CODES).contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"" + email + "\"}").exchange();
	}

	/** 로그인한 회원이 설정에서 연결을 시작해 제공자에서 돌아온 응답(302) */
	private MvcTestResult connectCallback(long userId, String code, String subject, String email) {
		MvcTestResult started = mvc.post().uri(ACCOUNTS + "/google/link")
			.header(HttpHeaders.AUTHORIZATION, member(userId)).exchange();
		assertThat(started).hasStatus(200);
		Cookie stateCookie = started.getResponse().getCookie("oauth_state");
		provider.register(code, subject, email, true, "Provider Name");
		MvcTestResult authorize = mvc.get().uri(OAUTH + "/authorize?mode=link").cookie(stateCookie).exchange();
		String state = UriComponentsBuilder.fromUriString(location(authorize)).build().getQueryParams()
			.getFirst("state");
		MvcTestResult callback = mvc.get().uri(OAUTH + "/callback?code={code}&state={state}", code, state)
			.cookie(stateCookie).exchange();
		assertThat(callback).hasStatus(302);
		return callback;
	}
}
