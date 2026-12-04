package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.UnsupportedEncodingException;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.moa.common.mail.AuthMail;
import com.moa.common.mail.FakeAuthMailSender;
import com.moa.common.mail.FakeAuthMailSender.OutboxMail;
import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.DatabaseCleaner;
import com.moa.support.TestUsers;

import jakarta.servlet.http.Cookie;

/**
 * 이메일 코드로 비밀번호 재설정 (specs/019-basic-signup US3, research R10). 메일은 test 프로필의 가짜 발송기 우편함에서 읽는다.
 * 계정이 없거나 재설정할 수 없는 이메일도 응답(상태·본문)이 같고 메일만 가지 않는지 본다 (FR-014).
 * 화면은 프론트 테스트가 본다.
 */
class PasswordResetAcceptanceTest extends AcceptanceTest {

	private static final String BASE = "/api/v1/auth/password-reset";
	private static final String EMAIL_CODES = BASE + "/email-codes";
	private static final String VERIFY = EMAIL_CODES + "/verify";
	private static final String LOGIN = "/api/v1/auth/login";
	private static final String REFRESH = "/api/v1/auth/token/refresh";
	private static final String RESET_COOKIE = "password_reset";
	private static final Long MEMBER_ID = 10L;
	private static final String LOGIN_ID = "kim_user";
	private static final String EMAIL = "kim@example.com";
	private static final String OLD_PASSWORD = "moa12345";
	private static final String NEW_PASSWORD = "newpass789";
	private static final long MAIL_WAIT_MILLIS = 5_000;
	/** 메일이 가지 않는지 볼 때 비동기 발송을 기다리는 시간 */
	private static final long NO_MAIL_WAIT_MILLIS = 500;

	@Autowired
	private FakeAuthMailSender mailSender;

	@Autowired
	private TestUsers testUsers;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private DatabaseCleaner databaseCleaner;

	@BeforeEach
	void setUp() {
		databaseCleaner.clean();
		mailSender.clear();
		testUsers.create(1L, "system", null, Role.USER);
		testUsers.create(MEMBER_ID, LOGIN_ID, OLD_PASSWORD, Role.USER);
		addMemberEmail(MEMBER_ID, EMAIL);
	}

	@Test
	@DisplayName("US3-AC1 회원 이메일이 있는 비밀번호 회원이 코드를 받으면 202와 재설정 코드 메일이 간다")
	void memberGetsResetCode() {
		MvcTestResult result = requestCode(EMAIL);

		assertThat(result).hasStatus(202);
		assertThat(result).bodyJson().extractingPath("$.expiresInSeconds").isEqualTo(600);
		OutboxMail mail = waitForMail(EMAIL);
		assertThat(mail.mail()).isEqualTo(AuthMail.PASSWORD_RESET_CODE);
		assertThat(mail.code()).matches("\\d{6}");
	}

	@Test
	@DisplayName("US3-AC2 아무 회원의 이메일도 아니거나 소셜 연결에만 있는 이메일이면 응답은 같고 메일은 가지 않는다")
	void unknownOrSocialEmailLooksTheSame() {
		testUsers.create(11L, "social_user", null, Role.USER);
		jdbcTemplate.update("insert into tb_user_social_account (user_id, provider, subject, email, display_name, "
			+ "created_at) values (11, 'GOOGLE', 'sub-11', 'social@example.com', 'Name', now(6))");
		MvcTestResult member = requestCode(EMAIL);
		waitForMail(EMAIL);
		mailSender.clear();

		MvcTestResult unknown = requestCode("nobody@example.com");
		MvcTestResult social = requestCode("social@example.com");

		assertSameResponse(member, unknown);
		assertSameResponse(member, social);
		assertNoMail();
	}

	@Test
	@DisplayName("US3-AC3 맞는 코드를 넣으면 그 회원의 아이디를 주고 재설정 쿠키(30분)를 심는다")
	void verifyGivesLoginIdAndCookie() {
		requestCode(EMAIL);

		MvcTestResult result = verify(EMAIL, waitForMail(EMAIL).code());

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.loginId").isEqualTo(LOGIN_ID);
		Cookie cookie = result.getResponse().getCookie(RESET_COOKIE);
		assertThat(cookie).isNotNull();
		assertThat(cookie.isHttpOnly()).isTrue();
		assertThat(cookie.getPath()).isEqualTo(BASE);
		assertThat(cookie.getMaxAge()).isEqualTo(1800);
	}

	@Test
	@DisplayName("US3-AC4 새 비밀번호로 바꾸면 다른 기기 로그인이 끊기고, 새 비밀번호로만 로그인되며 비밀번호 변경 요구가 풀린다")
	void resetChangesPasswordAndRevokesSessions() {
		jdbcTemplate.update("update tb_user set password_change_required = true where id = ?", MEMBER_ID);
		Cookie otherDevice = login(OLD_PASSWORD).getResponse().getCookie("refresh_token");

		MvcTestResult result = reset(verifiedCookie(), NEW_PASSWORD);

		assertThat(result).hasStatus(204);
		assertThat(result.getResponse().getCookie(RESET_COOKIE).getMaxAge()).isZero();
		assertThat(mvc.post().uri(REFRESH).cookie(otherDevice).exchange()).hasStatus(401);
		assertThat(login(OLD_PASSWORD)).hasStatus(401);
		assertThat(login(NEW_PASSWORD)).hasStatus(200);
		assertThat(jdbcTemplate.queryForObject("select password_change_required from tb_user where id = ?",
			Boolean.class, MEMBER_ID)).isFalse();
	}

	@Test
	@DisplayName("US3-AC5 임시 잠금 중인 회원이 재설정으로 비밀번호를 바꾸면 잠금과 실패 횟수가 풀려 바로 새 비밀번호로 로그인된다")
	void resetClearsTemporaryLock() {
		for (int attempt = 1; attempt <= 5; attempt++) {
			assertThat(login("wrong1234")).hasStatus(401);
		}
		assertThat(login(OLD_PASSWORD)).bodyJson().extractingPath("$.code").isEqualTo("A501");

		assertThat(reset(verifiedCookie(), NEW_PASSWORD)).hasStatus(204);

		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_login_failure where login_key = ?",
			Integer.class, LOGIN_ID)).isZero();
		assertThat(login(NEW_PASSWORD)).hasStatus(200);
	}

	@Test
	@DisplayName("US3-AC6 재설정 코드도 가입 코드와 같은 규칙으로 막힌다 (60초 안 다시 받기 B504, 만료 B502)")
	void resetCodeFollowsSameLimits() {
		requestCode(EMAIL);
		String code = waitForMail(EMAIL).code();

		MvcTestResult tooSoon = requestCode(EMAIL);
		jdbcTemplate.update("update tb_email_verification set expires_at = date_sub(now(), interval 1 second)");
		MvcTestResult expired = verify(EMAIL, code);

		assertThat(tooSoon).hasStatus(429).bodyJson().extractingPath("$.code").isEqualTo("B504");
		assertThat(expired).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("B502");
	}

	@Test
	@DisplayName("US3-AC7 코드를 맞힌 뒤 30분이 지나 저장하면 바뀌지 않고 A503이다")
	void expiredResetIsRejected() {
		Cookie cookie = verifiedCookie();
		jdbcTemplate.update("update tb_email_verification set verified_at = date_sub(verified_at, interval 31 minute)");

		MvcTestResult result = reset(cookie, NEW_PASSWORD);

		assertThat(result).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A503");
		assertThat(login(OLD_PASSWORD)).hasStatus(200);
	}

	@Test
	@DisplayName("US3-AC8 관리자가 잠근 회원·탈퇴 유예 회원의 이메일이면 응답은 같고 메일은 가지 않는다. 관리자 잠금은 그대로다")
	void lockedOrWithdrawnMemberLooksTheSame() {
		testUsers.create(12L, "locked_user", OLD_PASSWORD, Role.USER);
		addMemberEmail(12L, "locked@example.com");
		jdbcTemplate.update("update tb_user set locked_at = now(6) where id = 12");
		testUsers.create(13L, "gone_user", OLD_PASSWORD, Role.USER);
		addMemberEmail(13L, "gone@example.com");
		jdbcTemplate.update("update tb_user set withdrawn_at = ? where id = 13", LocalDateTime.now());
		MvcTestResult member = requestCode(EMAIL);
		waitForMail(EMAIL);
		mailSender.clear();

		MvcTestResult locked = requestCode("locked@example.com");
		MvcTestResult withdrawn = requestCode("gone@example.com");

		assertSameResponse(member, locked);
		assertSameResponse(member, withdrawn);
		assertNoMail();
		assertThat(jdbcTemplate.queryForObject("select locked_at is not null from tb_user where id = 12",
			Boolean.class)).isTrue();
	}

	private void addMemberEmail(Long userId, String email) {
		jdbcTemplate.update("insert into tb_user_email (user_id, email, verified_at, created_at, updated_at) "
			+ "values (?, ?, now(6), now(6), now(6))", userId, email);
	}

	private MvcTestResult requestCode(String email) {
		return mvc.post().uri(EMAIL_CODES).contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"" + email + "\"}").exchange();
	}

	private MvcTestResult verify(String email, String code) {
		return mvc.post().uri(VERIFY).contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"" + email + "\",\"code\":\"" + code + "\"}").exchange();
	}

	/** 코드 받기부터 확인까지 하고 재설정 쿠키를 돌려준다 */
	private Cookie verifiedCookie() {
		assertThat(requestCode(EMAIL)).hasStatus(202);
		MvcTestResult verified = verify(EMAIL, waitForMail(EMAIL).code());
		assertThat(verified).hasStatus(200);
		return verified.getResponse().getCookie(RESET_COOKIE);
	}

	private MvcTestResult reset(Cookie cookie, String newPassword) {
		return mvc.post().uri(BASE).cookie(cookie).contentType(MediaType.APPLICATION_JSON)
			.content("{\"newPassword\":\"" + newPassword + "\"}").exchange();
	}

	private MvcTestResult login(String password) {
		return mvc.post().uri(LOGIN).contentType(MediaType.APPLICATION_JSON)
			.content("{\"loginId\":\"" + LOGIN_ID + "\",\"password\":\"" + password + "\"}").exchange();
	}

	/** 상태와 본문이 같다 (계정 유무가 드러나지 않는다, FR-014) */
	private static void assertSameResponse(MvcTestResult expected, MvcTestResult actual) {
		assertThat(actual.getResponse().getStatus()).isEqualTo(expected.getResponse().getStatus());
		assertThat(body(actual)).isEqualTo(body(expected));
	}

	private void assertNoMail() {
		pauseMillis(NO_MAIL_WAIT_MILLIS);
		assertThat(mailSender.mails()).isEmpty();
	}

	/** 메일은 커밋 뒤 따로 보낸다(@Async). 우편함에 올 때까지 기다린다 */
	private OutboxMail waitForMail(String to) {
		long deadline = System.currentTimeMillis() + MAIL_WAIT_MILLIS;
		while (System.currentTimeMillis() < deadline) {
			for (OutboxMail mail : mailSender.mails()) {
				if (mail.to().equals(to)) {
					return mail;
				}
			}
			pauseMillis(20);
		}
		throw new AssertionError("메일이 오지 않았습니다");
	}

	private static void pauseMillis(long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(ex);
		}
	}

	private static String body(MvcTestResult result) {
		try {
			return result.getResponse().getContentAsString();
		} catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
