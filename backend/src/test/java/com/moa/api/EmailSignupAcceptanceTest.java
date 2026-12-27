package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.io.UnsupportedEncodingException;
import java.time.LocalDateTime;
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
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.util.UriComponentsBuilder;

import com.jayway.jsonpath.JsonPath;
import com.moa.api.service.user.EmailNormalizer;
import com.moa.common.mail.AuthMail;
import com.moa.common.mail.FakeAuthMailSender;
import com.moa.common.mail.FakeAuthMailSender.OutboxMail;
import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.DatabaseCleaner;
import com.moa.support.FakeOAuthProviderClient;
import com.moa.support.ForbiddenWordSeed;
import com.moa.support.TestUsers;

import jakarta.servlet.http.Cookie;

/**
 * 아이디·비밀번호 가입 (specs/019-basic-signup US1). 메일은 test 프로필의 가짜 발송기(FakeAuthMailSender) 우편함에서 코드를 읽는다.
 * 브라우저 흐름은 코드 받기(202) → 코드 확인(200, email_signup 쿠키) → 계정 만들기(201) 순서로 쿠키를 이어 붙여 흉내 낸다.
 * 화면만 보는 US1-AC1·AC12는 프론트 테스트(T057)에 둔다.
 */
class EmailSignupAcceptanceTest extends AcceptanceTest {

	private static final String BASE = "/api/v1/auth/sign-up";
	private static final String EMAIL_CODES = BASE + "/email-codes";
	private static final String VERIFY = EMAIL_CODES + "/verify";
	private static final String LOGIN = "/api/v1/auth/login";
	private static final String ME = "/api/v1/users/me";
	private static final String OAUTH = "/api/v1/auth/oauth";
	private static final String TERMS = "draft";
	private static final String EMAIL = "kim@example.com";
	private static final String PASSWORD = "moa12345";
	private static final long MAIL_WAIT_MILLIS = 5_000;

	@Autowired
	private FakeAuthMailSender mailSender;

	@Autowired
	private TestUsers testUsers;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private DatabaseCleaner databaseCleaner;

	@Autowired
	private ForbiddenWordSeed forbiddenWordSeed;

	// moa 019 US5: 소셜 회원을 만들 때 쓴다 (2026-12-04 연동)
	@Autowired
	private FakeOAuthProviderClient provider;

	@BeforeEach
	void setUp() {
		databaseCleaner.clean();
		mailSender.clear();
		forbiddenWordSeed.restore();
		testUsers.create(1L, "system", null, Role.USER);
	}

	@AfterEach
	void resetProvider() {
		provider.reset();
	}

	@Test
	@DisplayName("US1-AC2 아무도 쓰지 않는 이메일로 코드를 받으면 6자리 코드 메일이 가고 남은 시간은 10분이다. 회원은 아직 없다")
	void requestCodeSendsSixDigitCode() {
		MvcTestResult result = requestCode(EMAIL);

		assertThat(result).hasStatus(202);
		assertThat(result).bodyJson().extractingPath("$.expiresInSeconds").isEqualTo(600);
		OutboxMail mail = waitForMail(EMAIL);
		assertThat(mail.mail()).isEqualTo(AuthMail.SIGNUP_CODE);
		assertThat(mail.code()).matches("\\d{6}");
		assertThat(memberCount()).isZero();
	}

	@Test
	@DisplayName("US1-AC3 맞는 코드를 10분 안에 넣으면 인증되고 그 이메일과 가입 쿠키(30분)를 받는다")
	void verifyCodeGivesSignupCookie() {
		requestCode(EMAIL);

		MvcTestResult result = verify(EMAIL, waitForMail(EMAIL).code());

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.email").isEqualTo(EMAIL);
		Cookie cookie = result.getResponse().getCookie("email_signup");
		assertThat(cookie).isNotNull();
		assertThat(cookie.isHttpOnly()).isTrue();
		assertThat(cookie.getPath()).isEqualTo(BASE);
		assertThat(cookie.getMaxAge()).isEqualTo(1800);
	}

	@Test
	@DisplayName("US1-AC4 규칙에 맞는 계정 정보와 필수 약관 둘로 가입하면 USER 회원이 만들어지고 로그인되며 닉네임에 태그가 붙는다")
	void signUpCreatesUserAndLogsIn() {
		MvcTestResult result = signUp(verifiedCookie(EMAIL), "kim_user", PASSWORD, "모아킴", TERMS, TERMS);

		assertThat(result).hasStatus(201);
		assertThat(result.getResponse().getCookie("refresh_token")).isNotNull();
		assertThat(result.getResponse().getCookie("email_signup").getMaxAge()).isZero();
		MvcTestResult me = me(accessToken(result));
		assertThat(me).hasStatus(200);
		assertThat(me).bodyJson().extractingPath("$.role").isEqualTo("USER");
		assertThat(me).bodyJson().extractingPath("$.loginId").isEqualTo("kim_user");
		assertThat(me).bodyJson().extractingPath("$.name").isEqualTo("모아킴");
		assertThat(jdbcTemplate.queryForObject("select p.nickname_tag from tb_user_profile p "
			+ "join tb_user u on u.id = p.user_id where u.login_id = 'kim_user'", String.class)).matches("\\d{4}");
	}

	@Test
	@DisplayName("US1-AC5 가입한 뒤 아이디·비밀번호 폼으로 로그인하면 그 회원으로 로그인된다")
	void signedUpMemberCanLogIn() {
		MvcTestResult signUp = signUp(verifiedCookie(EMAIL), "kim_user", PASSWORD, "모아킴", TERMS, TERMS);

		MvcTestResult login = mvc.post().uri(LOGIN).contentType(MediaType.APPLICATION_JSON)
			.content("{\"loginId\":\"kim_user\",\"password\":\"" + PASSWORD + "\"}").exchange();

		assertThat(login).hasStatus(200);
		Object signedUpId = JsonPath.read(body(me(accessToken(signUp))), "$.id");
		assertThat(me(accessToken(login))).bodyJson().extractingPath("$.id").isEqualTo(signedUpId);
	}

	@Test
	@DisplayName("US1-AC6 가입한 회원의 약관 동의 기록(종류마다 시각·버전)과 정규화한 회원 이메일이 남는다")
	void signUpKeepsAgreementsAndNormalizedEmail() {
		signUp(verifiedCookie("Kim.Moa@Example.COM"), "kim_user", PASSWORD, "모아킴", TERMS, TERMS);

		Long userId = jdbcTemplate.queryForObject("select id from tb_user where login_id = 'kim_user'", Long.class);
		assertThat(jdbcTemplate.queryForList("select terms_type, terms_version from tb_user_terms_agreement "
			+ "where user_id = ? and agreed_at is not null order by terms_type", userId))
			.containsExactly(Map.of("terms_type", "PRIVACY", "terms_version", TERMS),
				Map.of("terms_type", "SERVICE", "terms_version", TERMS));
		assertThat(jdbcTemplate.queryForObject("select email from tb_user_email where user_id = ? "
			+ "and verified_at is not null", String.class, userId)).isEqualTo("kim.moa@example.com");
	}

	@Test
	@DisplayName("US1-AC7 이미 쓰는 아이디(대소문자만 다른 것 포함)면 가입되지 않고 B508이다")
	void takenLoginIdIsRejected() {
		testUsers.create(3L, "Kim_User", "other1234", Role.USER);

		MvcTestResult result = signUp(verifiedCookie(EMAIL), "kim_user", PASSWORD, "모아킴", TERMS, TERMS);

		assertThat(result).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B508");
		assertThat(memberCount()).isEqualTo(1);
		assertThat(userEmailCount()).isZero();
	}

	@Test
	@DisplayName("US1-AC8 아이디·비밀번호 규칙에 맞지 않으면 가입되지 않고 어느 칸이 틀렸는지 V001로 알려 준다")
	void invalidFieldsAreRejected() {
		Cookie cookie = verifiedCookie(EMAIL);

		MvcTestResult badLoginId = signUp(cookie, "1moa", PASSWORD, "모아킴", TERMS, TERMS);
		MvcTestResult badPassword = signUp(cookie, "kim_user", "onlyletters", "모아킴", TERMS, TERMS);

		assertThat(badLoginId).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("V001");
		assertThat(badLoginId).bodyJson().extractingPath("$.errors[0].field").isEqualTo("loginId");
		assertThat(badPassword).hasStatus(400).bodyJson().extractingPath("$.errors[0].field").isEqualTo("password");
		assertThat(memberCount()).isZero();
	}

	@Test
	@DisplayName("US1-AC9 필수 약관 중 하나라도 동의하지 않으면 가입되지 않는다 (A017)")
	void missingTermsIsRejected() {
		MvcTestResult result = mvc.post().uri(BASE).cookie(verifiedCookie(EMAIL))
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"loginId\":\"kim_user\",\"password\":\"" + PASSWORD + "\",\"nickname\":\"모아킴\","
				+ "\"agreements\":[{\"type\":\"SERVICE\",\"version\":\"" + TERMS + "\"}]}")
			.exchange();

		assertThat(result).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("A017");
		assertThat(memberCount()).isZero();
	}

	@Test
	@DisplayName("US1-AC10 인증을 마치고 30분이 지났으면 가입되지 않고 A502다")
	void expiredVerificationIsRejected() {
		Cookie cookie = verifiedCookie(EMAIL);
		jdbcTemplate.update("update tb_email_verification set verified_at = date_sub(verified_at, interval 31 minute)");

		MvcTestResult result = signUp(cookie, "kim_user", PASSWORD, "모아킴", TERMS, TERMS);

		assertThat(result).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A502");
		assertThat(memberCount()).isZero();
	}

	@Test
	@DisplayName("US1-AC11 이메일 인증 없이 계정 만들기를 바로 보내면 거부되고 회원이 없다 (A502)")
	void signUpWithoutVerificationIsRejected() {
		MvcTestResult result = mvc.post().uri(BASE).contentType(MediaType.APPLICATION_JSON)
			.content(signUpBody("kim_user", PASSWORD, "모아킴", TERMS, TERMS)).exchange();

		assertThat(result).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A502");
		assertThat(memberCount()).isZero();
	}

	// ---------- US2 인증 코드의 만료·재발송·시도 제한 (US2-AC3 가입·재설정 합산은 재설정 API와 함께 US3에서 더한다) ----------

	@Test
	@DisplayName("US2-AC1 받은 지 10분이 지난 코드를 넣으면 인증되지 않고 B502다")
	void expiredCodeIsRejected() {
		requestCode(EMAIL);
		String code = waitForMail(EMAIL).code();
		jdbcTemplate.update("update tb_email_verification set expires_at = date_sub(now(), interval 1 second)");

		MvcTestResult result = verify(EMAIL, code);

		assertThat(result).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("B502");
		assertThat(result.getResponse().getCookie("email_signup")).isNull();
	}

	@Test
	@DisplayName("US2-AC2 받은 지 60초가 지나지 않아 다시 받으면 메일이 가지 않고 B504와 남은 초(retryAfterSeconds)를 준다")
	void resendTooSoonIsRejected() {
		requestCode(EMAIL);
		waitForMail(EMAIL);

		MvcTestResult result = requestCode(EMAIL);

		assertThat(result).hasStatus(429).bodyJson().extractingPath("$.code").isEqualTo("B504");
		assertThat(result).bodyJson().extractingPath("$.details.retryAfterSeconds").asNumber().satisfies(
			seconds -> assertThat(seconds.intValue()).isBetween(1, 60));
		pauseMillis(300);
		assertThat(mailSender.mails()).hasSize(1);
	}

	@Test
	@DisplayName("US2-AC3 같은 이메일로 1시간 안에 가입·재설정 코드를 합쳐 5번 받았으면 여섯째는 메일이 가지 않고 B505다")
	void hourlyLimitCountsSignupAndReset() {
		String[] paths = {EMAIL_CODES, "/api/v1/auth/password-reset/email-codes", EMAIL_CODES,
			"/api/v1/auth/password-reset/email-codes", EMAIL_CODES};
		for (String path : paths) {
			assertThat(mvc.post().uri(path).contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + EMAIL + "\"}").exchange()).hasStatus(202);
			// 다시 받기 간격(60초)만 지나게 한다. 다섯 번 모두 1시간 안이다
			jdbcTemplate
				.update("update tb_email_verification set created_at = date_sub(created_at, interval 61 second)");
		}
		waitForMail(EMAIL);
		pauseMillis(300);
		int mailsBefore = mailSender.mails().size();

		MvcTestResult sixth = requestCode(EMAIL);

		assertThat(sixth).hasStatus(429).bodyJson().extractingPath("$.code").isEqualTo("B505");
		pauseMillis(300);
		assertThat(mailSender.mails()).hasSize(mailsBefore);
	}

	@Test
	@DisplayName("US2-AC4 코드를 다시 받은 뒤 앞서 받은 코드를 넣으면 인증되지 않는다 (마지막 코드만 쓴다)")
	void previousCodeIsRevoked() {
		requestCode(EMAIL);
		String first = waitForMail(EMAIL).code();
		jdbcTemplate.update("update tb_email_verification set created_at = date_sub(created_at, interval 2 minute)");
		mailSender.clear();
		requestCode(EMAIL);
		String second = waitForMail(EMAIL).code();
		assumeFalse(first.equals(second), "두 코드가 우연히 같다");

		MvcTestResult result = verify(EMAIL, first);

		assertThat(result).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("B501");
		assertThat(verify(EMAIL, second)).hasStatus(200);
	}

	@Test
	@DisplayName("US2-AC5 틀린 코드를 5번 넣으면 다섯째부터 B503이고, 그 뒤에는 맞는 코드도 쓸 수 없다")
	void codeLocksAfterFiveMisses() {
		requestCode(EMAIL);
		String code = waitForMail(EMAIL).code();
		String wrong = code.equals("000000") ? "111111" : "000000";

		for (int attempt = 1; attempt <= 4; attempt++) {
			MvcTestResult miss = verify(EMAIL, wrong);
			assertThat(miss).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("B501");
			assertThat(miss).bodyJson().extractingPath("$.details.remainingAttempts").isEqualTo(5 - attempt);
		}
		MvcTestResult fifth = verify(EMAIL, wrong);
		MvcTestResult correct = verify(EMAIL, code);

		assertThat(fifth).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("B503");
		assertThat(correct).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("B503");
		assertThat(correct.getResponse().getCookie("email_signup")).isNull();
	}

	@Test
	@DisplayName("US2-AC6 맞는 코드로 한 번 인증한 뒤 같은 코드를 다시 넣으면 쓰이지 않는다")
	void verifiedCodeIsNotReused() {
		requestCode(EMAIL);
		String code = waitForMail(EMAIL).code();
		assertThat(verify(EMAIL, code)).hasStatus(200);

		MvcTestResult again = verify(EMAIL, code);

		assertThat(again).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("B501");
		assertThat(again.getResponse().getCookie("email_signup")).isNull();
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	@DisplayName("Edge 같은 이메일로 두 가입을 함께 보내면 회원은 하나만 생기고 다른 쪽은 B506이다. 로그에 이메일 원문·점유 해시가 없다 (T044)")
	void concurrentSignUpLeavesNoEmailInLog(CapturedOutput output) throws Exception {
		Cookie first = verifiedCookie(EMAIL);
		// 두 창에서 각각 코드를 맞힌 상태를 만든다. 다시 받기는 먼저 맞힌 행을 버리므로, 간격을 지나게 한 뒤 버려진 행을 되살린다
		jdbcTemplate.update("update tb_email_verification set created_at = date_sub(created_at, interval 2 minute)");
		mailSender.clear();
		Cookie second = verifiedCookie(EMAIL);
		jdbcTemplate.update("update tb_email_verification set status = 'VERIFIED' where status = 'REVOKED'");
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<MvcTestResult> firstResult = executor.submit(() -> {
				start.await();
				return signUp(first, "kim_user", PASSWORD, "모아킴", TERMS, TERMS);
			});
			Future<MvcTestResult> secondResult = executor.submit(() -> {
				start.await();
				return signUp(second, "lee_user", PASSWORD, "모아리", TERMS, TERMS);
			});
			start.countDown();

			List<MvcTestResult> results = List.of(firstResult.get(), secondResult.get());
			assertThat(results).extracting(result -> result.getResponse().getStatus())
				.containsExactlyInAnyOrder(201, 409);
			assertThat(results).filteredOn(result -> result.getResponse().getStatus() == 409)
				.singleElement()
				.satisfies(result -> assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("B506"));
		} finally {
			executor.shutdownNow();
		}
		assertThat(memberCount()).isEqualTo(1);
		assertThat(output.getAll()).doesNotContain(EMAIL).doesNotContain(EmailNormalizer.sha256Hex(EMAIL));
	}

	// ---------- US5 소셜 회원 이메일로 가입하면 그 계정에 아이디·비밀번호를 더한다 (FR-025, 2026-12-04 연동) ----------

	@Test
	@DisplayName("US5-AC2 더할 수 있는 소셜 회원의 이메일로 코드를 받으면 새 이메일과 같은 202이고 가입 코드 메일이 간다")
	void socialMemberEmailGetsCode() {
		socialMember("google-sub-0001", EMAIL, "모아킴");
		MvcTestResult fresh = requestCode("new@example.com");

		MvcTestResult result = requestCode(EMAIL);

		assertThat(result).hasStatus(202);
		assertThat(body(result)).isEqualTo(body(fresh));
		OutboxMail mail = waitForMail(EMAIL);
		assertThat(mail.mail()).isEqualTo(AuthMail.SIGNUP_CODE);
		assertThat(mail.code()).matches("\\d{6}");
	}

	@Test
	@DisplayName("US5-AC6 회원 이메일, 관리자 잠금 소셜 회원, 이미 비밀번호가 있는 회원의 소셜 이메일이면 같은 202에 안내 메일이 간다")
	void unaddableEmailsGetNotice() {
		signUp(verifiedCookie("member@example.com"), "member_user", PASSWORD, "회원", TERMS, TERMS);
		long locked = socialMember("google-sub-0002", "locked@example.com", "잠긴회원");
		jdbcTemplate.update("update tb_user set locked_at = now(6) where id = ?", locked);
		long withPassword = socialMember("google-sub-0003", "social@example.com", "비번회원");
		jdbcTemplate.update("update tb_user set password = 'hash' where id = ?", withPassword);
		// 회원 이메일은 가입 때 코드를 받았다. 다시 받기 간격(60초)만 지나게 한다
		jdbcTemplate.update("update tb_email_verification set created_at = date_sub(created_at, interval 2 minute)");
		mailSender.clear();

		List<MvcTestResult> results = List.of(requestCode("member@example.com"), requestCode("locked@example.com"),
			requestCode("social@example.com"));

		assertThat(results).allSatisfy(result -> assertThat(result).hasStatus(202));
		for (String email : List.of("member@example.com", "locked@example.com", "social@example.com")) {
			OutboxMail mail = waitForMail(email);
			assertThat(mail.mail()).isEqualTo(AuthMail.ALREADY_REGISTERED);
			assertThat(mail.code()).isNull();
		}
	}

	@Test
	@DisplayName("US5-AC7 그 코드를 맞히면 다음 화면이 ADD_CREDENTIALS이고 그 계정의 닉네임·태그·제공자를 준다. 계정은 아직 그대로다")
	void verifyLeadsToAddCredentials() {
		long userId = socialMember("google-sub-0001", EMAIL, "모아킴");
		requestCode(EMAIL);

		MvcTestResult result = verify(EMAIL, waitForMail(EMAIL).code());

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.next").isEqualTo("ADD_CREDENTIALS");
		assertThat(result).bodyJson().extractingPath("$.nickname").isEqualTo("모아킴");
		assertThat(result).bodyJson().extractingPath("$.nicknameTag").asString().matches("\\d{4}");
		assertThat(result).bodyJson().extractingPath("$.providers").asArray().containsExactly("GOOGLE");
		assertThat(result.getResponse().getCookie("email_signup")).isNotNull();
		assertThat(jdbcTemplate.queryForObject("select password is null from tb_user where id = ?", Boolean.class,
			userId)).isTrue();
		assertThat(userEmailCount()).isZero();
	}

	@Test
	@DisplayName("US5-AC7 \"내 계정이 아니에요\"(DELETE /sign-up/ticket)면 가입 인증 쿠키만 지워지고 그 소셜 계정은 그대로다")
	void notMineDiscardsTicket() {
		long userId = socialMember("google-sub-0001", EMAIL, "모아킴");
		verifiedCookie(EMAIL);

		MvcTestResult discard = mvc.delete().uri(BASE + "/ticket").exchange();

		assertThat(discard).hasStatus(204);
		assertThat(discard.getResponse().getCookie("email_signup").getMaxAge()).isZero();
		assertThat(jdbcTemplate.queryForObject("select password is null from tb_user where id = ?", Boolean.class,
			userId)).isTrue();
		assertThat(userEmailCount()).isZero();
	}

	@Test
	@DisplayName("US5-AC8 아이디·비밀번호를 더하면 새 회원 없이 그 소셜 회원에 아이디·비밀번호·회원 이메일이 저장되고 로그인된다. "
		+ "닉네임·태그·약관·소셜 연결은 그대로다")
	void addCredentialsKeepsMember() {
		long userId = socialMember("google-sub-0001", EMAIL, "모아킴");
		String tag = jdbcTemplate.queryForObject("select nickname_tag from tb_user_profile where user_id = ?",
			String.class, userId);
		Integer membersBefore = memberCount();

		MvcTestResult result = addCredentials(verifiedCookie(EMAIL), "kim_user", PASSWORD);

		assertThat(result).hasStatus(200);
		assertThat(result.getResponse().getCookie("refresh_token")).isNotNull();
		assertThat(result.getResponse().getCookie("email_signup").getMaxAge()).isZero();
		assertThat(memberCount()).isEqualTo(membersBefore);
		MvcTestResult me = me(accessToken(result));
		assertThat(me).bodyJson().extractingPath("$.id").isEqualTo((int)userId);
		assertThat(me).bodyJson().extractingPath("$.loginId").isEqualTo("kim_user");
		assertThat(me).bodyJson().extractingPath("$.name").isEqualTo("모아킴");
		assertThat(jdbcTemplate.queryForObject("select email from tb_user_email where user_id = ?", String.class,
			userId)).isEqualTo(EMAIL);
		assertThat(jdbcTemplate.queryForObject("select nickname_tag from tb_user_profile where user_id = ?",
			String.class, userId)).isEqualTo(tag);
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_user_terms_agreement where user_id = ?",
			Integer.class, userId)).isEqualTo(2);
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_user_social_account where user_id = ?",
			Integer.class, userId)).isOne();
	}

	@Test
	@DisplayName("US5-AC9 더한 뒤 아이디·비밀번호 로그인과 소셜 로그인이 같은 계정이고, 비밀번호가 있으며 그 이메일로 재설정 코드를 받는다")
	void addedCredentialsLogIn() {
		long userId = socialMember("google-sub-0001", EMAIL, "모아킴");
		assertThat(addCredentials(verifiedCookie(EMAIL), "kim_user", PASSWORD)).hasStatus(200);
		jdbcTemplate.update("update tb_email_verification set created_at = date_sub(created_at, interval 2 minute)");
		mailSender.clear();

		MvcTestResult login = mvc.post().uri(LOGIN).contentType(MediaType.APPLICATION_JSON)
			.content("{\"loginId\":\"kim_user\",\"password\":\"" + PASSWORD + "\"}").exchange();
		MvcTestResult social = socialCallback("code-again", "google-sub-0001", EMAIL);
		MvcTestResult refreshed = mvc.post().uri("/api/v1/auth/token/refresh")
			.cookie(social.getResponse().getCookie("refresh_token")).exchange();
		MvcTestResult reset = mvc.post().uri("/api/v1/auth/password-reset/email-codes")
			.contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"" + EMAIL + "\"}").exchange();

		assertThat(login).hasStatus(200);
		assertThat(me(accessToken(login))).bodyJson().extractingPath("$.id").isEqualTo((int)userId);
		assertThat(me(accessToken(login))).bodyJson().extractingPath("$.hasPassword").isEqualTo(true);
		assertThat(me(accessToken(refreshed))).bodyJson().extractingPath("$.id").isEqualTo((int)userId);
		assertThat(reset).hasStatus(202);
		assertThat(waitForMail(EMAIL).mail()).isEqualTo(AuthMail.PASSWORD_RESET_CODE);
	}

	@Test
	@DisplayName("US5-AC10 이미 쓰는 아이디는 B508, 규칙 위반은 V001, 30분 지남·그사이 비밀번호 생김·관리자 잠금·탈퇴는 A502이고 "
		+ "계정이 바뀌지 않는다")
	void addCredentialsRejections() {
		long userId = socialMember("google-sub-0001", EMAIL, "모아킴");
		testUsers.create(3L, "Kim_User", "other1234", Role.USER);
		Cookie cookie = verifiedCookie(EMAIL);

		MvcTestResult taken = addCredentials(cookie, "kim_user", PASSWORD);
		MvcTestResult badPassword = addCredentials(cookie, "kim_new", "onlyletters");
		jdbcTemplate.update("update tb_user set password = 'hash' where id = ?", userId);
		MvcTestResult passwordAppeared = addCredentials(cookie, "kim_new", PASSWORD);
		jdbcTemplate.update("update tb_user set password = null, locked_at = now(6) where id = ?", userId);
		MvcTestResult locked = addCredentials(cookie, "kim_new", PASSWORD);
		jdbcTemplate.update("update tb_user set locked_at = null, withdrawn_at = now(6) where id = ?", userId);
		MvcTestResult withdrawn = addCredentials(cookie, "kim_new", PASSWORD);
		jdbcTemplate.update("update tb_user set withdrawn_at = null where id = ?", userId);
		jdbcTemplate.update("update tb_email_verification set verified_at = date_sub(verified_at, interval 31 minute)");
		MvcTestResult expired = addCredentials(cookie, "kim_new", PASSWORD);

		assertThat(taken).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B508");
		assertThat(badPassword).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("V001");
		assertThat(badPassword).bodyJson().extractingPath("$.errors[0].field").isEqualTo("password");
		assertThat(List.of(passwordAppeared, locked, withdrawn, expired)).allSatisfy(
			result -> assertThat(result).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A502"));
		assertThat(jdbcTemplate.queryForObject("select login_id from tb_user where id = ?", String.class, userId))
			.startsWith("s_");
		assertThat(userEmailCount()).isZero();
	}

	@Test
	@DisplayName("US5-AC11 닉네임을 \"지금 닉네임 그대로\"로 두면(닉네임 없음·공백뿐) 연동되고 닉네임·태그·닉네임 변경 기록은 그대로다")
	void addCredentialsKeepsNickname() {
		long userId = socialMember("google-sub-0001", EMAIL, "모아킴");
		String tag = nicknameTag(userId);

		MvcTestResult result = addCredentials(verifiedCookie(EMAIL), "kim_user", PASSWORD, "   ");

		assertThat(result).hasStatus(200);
		assertThat(me(accessToken(result))).bodyJson().extractingPath("$.name").isEqualTo("모아킴");
		assertThat(nicknameTag(userId)).isEqualTo(tag);
		assertThat(nicknameChangedAt(userId)).isNull();
		assertThat(jdbcTemplate.queryForObject("select login_id from tb_user where id = ?", String.class, userId))
			.isEqualTo("kim_user");
	}

	@Test
	@DisplayName("US5-AC12 \"새로 정하기\"는 009 규칙(V001)·변경 간격(B202, 코드 확인 응답에 다시 바꿀 수 있는 시각)을 따르고 "
		+ "실패하면 아이디·비밀번호도 저장되지 않는다. 바꾸면 닉네임 변경 한 번으로 센다")
	void addCredentialsChangesNickname() {
		long userId = socialMember("google-sub-0001", EMAIL, "모아킴");
		jdbcTemplate.update("update tb_user_profile set nickname_changed_at = now(6) where user_id = ?", userId);
		assertThat(requestCode(EMAIL)).hasStatus(202);
		MvcTestResult verified = verify(EMAIL, waitForMail(EMAIL).code());
		Cookie cookie = verified.getResponse().getCookie("email_signup");

		MvcTestResult tooSoon = addCredentials(cookie, "kim_user", PASSWORD, "새닉네임");
		jdbcTemplate.update("update tb_user_profile set nickname_changed_at = null where user_id = ?", userId);
		MvcTestResult invalid = addCredentials(cookie, "kim_user", PASSWORD, "관리자");
		assertThat(jdbcTemplate.queryForObject("select login_id from tb_user where id = ?", String.class, userId))
			.startsWith("s_");
		assertThat(userEmailCount()).isZero();
		MvcTestResult changed = addCredentials(cookie, "kim_user", PASSWORD, " 새닉네임 ");

		assertThat(verified).bodyJson().extractingPath("$.nicknameChangeableAt").asString().isNotBlank();
		assertThat(tooSoon).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B202");
		assertThat(invalid).hasStatus(400).bodyJson().extractingPath("$.errors[0].field").isEqualTo("nickname");
		assertThat(changed).hasStatus(200);
		String accessToken = accessToken(changed);
		assertThat(me(accessToken)).bodyJson().extractingPath("$.name").isEqualTo("새닉네임");
		assertThat(nicknameTag(userId)).matches("\\d{4}");
		assertThat(nicknameChangedAt(userId)).isNotNull();
		MvcTestResult again = mvc.put().uri("/api/v1/users/me/nickname")
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken).contentType(MediaType.APPLICATION_JSON)
			.content("{\"nickname\":\"또다른닉\"}").exchange();
		assertThat(again).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B202");
	}

	@Test
	@DisplayName("Edge (US5-AC12 롤백) 닉네임은 맞는데 아이디가 이미 쓰이면 B508이고 닉네임·아이디·회원 이메일 모두 바뀌지 않는다")
	void addCredentialsRollsBackNickname() {
		long userId = socialMember("google-sub-0001", EMAIL, "모아킴");
		String tag = nicknameTag(userId);
		testUsers.create(3L, "kim_user", "other1234", Role.USER);

		MvcTestResult taken = addCredentials(verifiedCookie(EMAIL), "kim_user", PASSWORD, "새닉네임");

		assertThat(taken).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B508");
		assertThat(jdbcTemplate.queryForObject("select name from tb_user where id = ?", String.class, userId))
			.isEqualTo("모아킴");
		assertThat(nicknameTag(userId)).isEqualTo(tag);
		assertThat(nicknameChangedAt(userId)).isNull();
		assertThat(jdbcTemplate.queryForObject("select login_id from tb_user where id = ?", String.class, userId))
			.startsWith("s_");
		assertThat(userEmailCount()).isZero();
	}

	@Test
	@DisplayName("Edge 더하기 쿠키(대상 회원 있음)로 새 가입을 보내면 A502이고 회원이 생기지 않는다")
	void addCookieCannotSignUp() {
		socialMember("google-sub-0001", EMAIL, "모아킴");
		Integer membersBefore = memberCount();

		MvcTestResult result = signUp(verifiedCookie(EMAIL), "kim_user", PASSWORD, "모아킴", TERMS, TERMS);

		assertThat(result).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A502");
		assertThat(memberCount()).isEqualTo(membersBefore);
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	@DisplayName("Edge 같은 소셜 회원에 두 쿠키로 함께 더하면 하나만 되고 다른 쪽은 A502다. 로그에 이메일 원문·점유 해시·비밀번호가 없다")
	void concurrentAddCredentialsAddsOnce(CapturedOutput output) throws Exception {
		long userId = socialMember("google-sub-0001", EMAIL, "모아킴");
		Cookie first = verifiedCookie(EMAIL);
		// 두 창에서 각각 코드를 맞힌 상태를 만든다 (concurrentSignUpLeavesNoEmailInLog와 같은 방법)
		jdbcTemplate.update("update tb_email_verification set created_at = date_sub(created_at, interval 2 minute)");
		mailSender.clear();
		Cookie second = verifiedCookie(EMAIL);
		jdbcTemplate.update("update tb_email_verification set status = 'VERIFIED' where status = 'REVOKED'");
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<MvcTestResult> firstResult = executor.submit(() -> {
				start.await();
				return addCredentials(first, "kim_user", PASSWORD);
			});
			Future<MvcTestResult> secondResult = executor.submit(() -> {
				start.await();
				return addCredentials(second, "lee_user", PASSWORD);
			});
			start.countDown();

			List<MvcTestResult> results = List.of(firstResult.get(), secondResult.get());
			assertThat(results).extracting(result -> result.getResponse().getStatus())
				.containsExactlyInAnyOrder(200, 401);
			assertThat(results).filteredOn(result -> result.getResponse().getStatus() == 401)
				.singleElement()
				.satisfies(result -> assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("A502"));
		} finally {
			executor.shutdownNow();
		}
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_user_email where user_id = ?", Integer.class,
			userId)).isOne();
		assertThat(output.getAll()).doesNotContain(EMAIL).doesNotContain(EmailNormalizer.sha256Hex(EMAIL))
			.doesNotContain(PASSWORD);
	}

	@Test
	@DisplayName("US5-AC1 다른 회원의 회원 이메일(대소문자·앞뒤 공백만 다름)로 코드를 받아도 새 이메일과 같은 202이고 코드 메일은 가지 않는다")
	void memberEmailLooksLikeNewEmail() {
		memberWithEmail(5L, "kim_member", EMAIL);
		MvcTestResult fresh = requestCode("new@example.com");

		MvcTestResult result = requestCode(" Kim@Example.COM ");

		assertThat(result).hasStatus(202);
		assertThat(body(result)).isEqualTo(body(fresh));
		assertThat(waitForMail(EMAIL).mail()).isEqualTo(AuthMail.ALREADY_REGISTERED);
	}

	@Test
	@DisplayName("US5-AC5 코드를 맞힌 뒤 그사이 같은 이메일로 회원 이메일 가입이 생기면 B506, 소셜 가입이 생기면 B507이고 회원이 늘지 않는다")
	void emailTakenMeanwhileIsRejected() {
		Cookie memberLater = verifiedCookie(EMAIL);
		Cookie socialLater = verifiedCookie("lee@example.com");
		memberWithEmail(5L, "kim_member", EMAIL);
		socialMember("google-sub-0001", "lee@example.com", "모아리");
		Integer membersBefore = memberCount();

		MvcTestResult member = signUp(memberLater, "kim_user", PASSWORD, "모아킴", TERMS, TERMS);
		MvcTestResult social = signUp(socialLater, "lee_user", PASSWORD, "모아리새", TERMS, TERMS);

		assertThat(member).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B506");
		assertThat(social).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B507");
		assertThat(memberCount()).isEqualTo(membersBefore);
	}

	@Test
	@DisplayName("SC-002 같은 이메일로 이메일 가입과 구글 가입을 함께 보내면 회원은 하나만 생기고 다른 쪽은 409다")
	void concurrentEmailAndSocialSignUpCreatesOneMember() throws Exception {
		Cookie email = verifiedCookie(EMAIL);
		Cookie social = socialCallback("code-1", "google-sub-0001", EMAIL).getResponse().getCookie("oauth_signup");
		assertThat(social).isNotNull();
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<Integer> emailStatus = executor.submit(() -> {
				start.await();
				return signUp(email, "kim_user", PASSWORD, "모아킴", TERMS, TERMS).getResponse().getStatus();
			});
			Future<Integer> socialStatus = executor.submit(() -> {
				start.await();
				return mvc.post().uri(OAUTH + "/sign-up").cookie(social).contentType(MediaType.APPLICATION_JSON)
					.content("{\"nickname\":\"모아리\",\"agreements\":[{\"type\":\"SERVICE\",\"version\":\"" + TERMS
						+ "\"},{\"type\":\"PRIVACY\",\"version\":\"" + TERMS + "\"}]}")
					.exchange().getResponse().getStatus();
			});
			start.countDown();

			// 2026-12-05: containsOnly는 "셋 다 있어야 함"이라 뜻과 달랐다(이번 PR에서 쓴 표현 오류, 사용자 승인). 셋 중에서만, 409는 하나
			List<Integer> statuses = List.of(emailStatus.get(), socialStatus.get());
			assertThat(statuses).isSubsetOf(201, 200, 409);
			assertThat(statuses).filteredOn(status -> status == 409).hasSize(1);
		} finally {
			executor.shutdownNow();
		}
		assertThat(memberCount()).isEqualTo(1);
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_email_claim where email_hash = ?",
			Integer.class, EmailNormalizer.sha256Hex(EMAIL))).isOne();
	}

	@Test
	@DisplayName("R5 test 프로필에서는 로컬 메일 우편함(GET /api/local/mail-outbox)이 열리지 않는다 (T055)")
	void localOutboxIsClosedInTest() {
		requestCode(EMAIL);
		waitForMail(EMAIL);

		MvcTestResult result = mvc.get().uri("/api/local/mail-outbox").exchange();

		assertThat(result.getResponse().getStatus()).isIn(401, 403, 404);
		assertThat(body(result)).doesNotContain(EMAIL);
	}

	/** 019 가입을 마친 회원과 같은 행: 비밀번호, 회원 이메일, 이메일 점유 */
	private void memberWithEmail(Long id, String loginId, String email) {
		testUsers.create(id, loginId, PASSWORD, Role.USER);
		jdbcTemplate.update("insert into tb_user_email (user_id, email, verified_at, created_at, updated_at) "
			+ "values (?, ?, now(6), now(6), now(6))", id, email);
		jdbcTemplate.update("insert into tb_email_claim (email_hash, user_id, created_at) values (?, ?, now(6))",
			EmailNormalizer.sha256Hex(email), id);
	}

	/** moa 2026-12-12: 닉네임을 함께 보낸다 (US5-AC11·AC12) */
	private MvcTestResult addCredentials(Cookie cookie, String loginId, String password, String nickname) {
		return mvc.post().uri(BASE + "/credentials").cookie(cookie).contentType(MediaType.APPLICATION_JSON)
			.content("{\"loginId\":\"" + loginId + "\",\"password\":\"" + password + "\",\"nickname\":\"" + nickname
				+ "\"}")
			.exchange();
	}

	private String nicknameTag(long userId) {
		return jdbcTemplate.queryForObject("select nickname_tag from tb_user_profile where user_id = ?", String.class,
			userId);
	}

	private LocalDateTime nicknameChangedAt(long userId) {
		return jdbcTemplate.queryForObject("select nickname_changed_at from tb_user_profile where user_id = ?",
			LocalDateTime.class, userId);
	}

	private MvcTestResult addCredentials(Cookie cookie, String loginId, String password) {
		return mvc.post().uri(BASE + "/credentials").cookie(cookie).contentType(MediaType.APPLICATION_JSON)
			.content("{\"loginId\":\"" + loginId + "\",\"password\":\"" + password + "\"}").exchange();
	}

	/** 구글로 처음 가입한 소셜 회원(비밀번호 없음). 회원 ID */
	private long socialMember(String subject, String email, String nickname) {
		Cookie signup = socialCallback("code-" + subject, subject, email).getResponse().getCookie("oauth_signup");
		MvcTestResult signedUp = mvc.post().uri(OAUTH + "/sign-up").cookie(signup)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"nickname\":\"" + nickname + "\",\"agreements\":[{\"type\":\"SERVICE\",\"version\":\"" + TERMS
				+ "\"},{\"type\":\"PRIVACY\",\"version\":\"" + TERMS + "\"}]}")
			.exchange();
		assertThat(signedUp).hasStatus(200);
		Number id = JsonPath.read(body(me(accessToken(signedUp))), "$.id");
		return id.longValue();
	}

	private MvcTestResult socialCallback(String code, String subject, String email) {
		provider.register(code, subject, email, true, "Provider Name");
		MvcTestResult authorize = mvc.get().uri(OAUTH + "/google/authorize").exchange();
		String state = UriComponentsBuilder.fromUriString(authorize.getResponse().getHeader(HttpHeaders.LOCATION))
			.build().getQueryParams().getFirst("state");
		MvcTestResult callback = mvc.get().uri(OAUTH + "/google/callback?code={code}&state={state}", code, state)
			.cookie(authorize.getResponse().getCookie("oauth_state")).exchange();
		assertThat(callback).hasStatus(302);
		return callback;
	}

	private MvcTestResult requestCode(String email) {
		return mvc.post().uri(EMAIL_CODES).contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"" + email + "\"}").exchange();
	}

	private MvcTestResult verify(String email, String code) {
		return mvc.post().uri(VERIFY).contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"" + email + "\",\"code\":\"" + code + "\"}").exchange();
	}

	/** 코드 받기부터 확인까지 하고 가입 쿠키를 돌려준다 */
	private Cookie verifiedCookie(String email) {
		assertThat(requestCode(email)).hasStatus(202);
		MvcTestResult verified = verify(email, waitForMail(email.toLowerCase()).code());
		assertThat(verified).hasStatus(200);
		return verified.getResponse().getCookie("email_signup");
	}

	private MvcTestResult signUp(Cookie cookie, String loginId, String password, String nickname,
		String serviceVersion, String privacyVersion) {
		return mvc.post().uri(BASE).cookie(cookie).contentType(MediaType.APPLICATION_JSON)
			.content(signUpBody(loginId, password, nickname, serviceVersion, privacyVersion)).exchange();
	}

	private static String signUpBody(String loginId, String password, String nickname, String serviceVersion,
		String privacyVersion) {
		return "{\"loginId\":\"" + loginId + "\",\"password\":\"" + password + "\",\"nickname\":\"" + nickname
			+ "\",\"agreements\":[{\"type\":\"SERVICE\",\"version\":\"" + serviceVersion
			+ "\"},{\"type\":\"PRIVACY\",\"version\":\"" + privacyVersion + "\"}]}";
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
			pause();
		}
		throw new AssertionError("메일이 오지 않았습니다");
	}

	/** 비동기 메일이 더 오지 않는지 볼 때 잠깐 기다린다 */
	private static void pauseMillis(long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(ex);
		}
	}

	private static void pause() {
		try {
			Thread.sleep(20);
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(ex);
		}
	}

	private MvcTestResult me(String accessToken) {
		return mvc.get().uri(ME).header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken).exchange();
	}

	private String accessToken(MvcTestResult result) {
		return JsonPath.read(body(result), "$.accessToken");
	}

	private static String body(MvcTestResult result) {
		try {
			return result.getResponse().getContentAsString();
		} catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}

	/** system(1)을 뺀 회원 수 */
	private Integer memberCount() {
		return jdbcTemplate.queryForObject("select count(*) from tb_user where id <> 1", Integer.class);
	}

	private Integer userEmailCount() {
		return jdbcTemplate.queryForObject("select count(*) from tb_user_email", Integer.class);
	}
}
