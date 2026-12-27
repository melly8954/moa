package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

import java.io.UnsupportedEncodingException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.util.UriComponentsBuilder;

import com.jayway.jsonpath.JsonPath;
import com.moa.api.application.v1.user.MemberPurgeApplication;
import com.moa.api.service.user.EmailNormalizer;
import com.moa.common.mail.AccountNotice;
import com.moa.common.mail.AuthMail;
import com.moa.common.mail.AuthMailSender;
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
 * 관리자가 지운 회원에게 알리고 복구한다 (specs/018-member-withdrawal US5, FR-023~FR-029, research R14~R18, tasks T078).
 * 메일은 test 프로필의 가짜 발송기 우편함에서 읽는다. 운영 이메일은 이 클래스에서 정한다. 메일 실패는 발송기를 스파이로 감싸 만든다.
 */
@TestPropertySource(properties = "app.mail.support-address=help@moa.example")
class AdminDeletionNoticeAcceptanceTest extends AcceptanceTest {

	private static final String USERS = "/api/v1/admin/users";
	private static final String LOGIN = "/api/v1/auth/login";
	private static final String OAUTH = "/api/v1/auth/oauth/google";
	private static final long MEMBER_ID = 10L;
	private static final long OTHER_ID = 11L;
	private static final long ADMIN_ACCOUNT_ID = 20L;
	private static final String LOGIN_ID = "kim_user";
	private static final String PASSWORD = "moa12345";
	private static final String EMAIL = "kim@example.com";
	private static final String OTHER_EMAIL = "park@example.com";
	private static final String SOCIAL_EMAIL = "lee@example.com";
	private static final String REASON = "운영 정책 위반";
	private static final String SUPPORT = "help@moa.example";
	private static final DateTimeFormatter NOTICE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
	private static final long MAIL_WAIT_MILLIS = 5_000;
	private static final long NO_MAIL_WAIT_MILLIS = 500;

	@Autowired
	private TestUsers testUsers;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private DatabaseCleaner databaseCleaner;

	/** test 프로필의 발송기는 FakeAuthMailSender다. 스파이로 감싸 메일 실패를 만든다(US5-AC5). 우편함은 outbox()로 읽는다 */
	@MockitoSpyBean
	private AuthMailSender authMailSender;

	@Autowired
	private FakeOAuthProviderClient provider;

	@Autowired
	private MemberPurgeApplication memberPurgeApplication;

	private String admin;

	@Autowired
	private ForbiddenWordSeed forbiddenWordSeed;

	@BeforeEach
	void setUp() {
		databaseCleaner.clean();
		// 금칙어 처음 목록 (025). DatabaseCleaner가 지우므로 되돌린다
		forbiddenWordSeed.restore();
		outbox().clear();
		testUsers.create(1L, "system", null, Role.USER);
		admin = superAdmin();
		basicMember(MEMBER_ID, LOGIN_ID, EMAIL);
		basicMember(OTHER_ID, "park_user", OTHER_EMAIL);
		testUsers.create(ADMIN_ACCOUNT_ID, "ops_admin", "admin1234!", Role.ADMIN);
	}

	@AfterEach
	void reset() {
		Mockito.reset(authMailSender);
		provider.reset();
	}

	@Test
	@DisplayName("US5-AC1 사유가 비었거나 2자 미만·200자 초과면 V001(칸 reason)로 막히고 지워지지 않는다")
	void reasonIsRequired() {
		List<MvcTestResult> results = List.of(delete(MEMBER_ID, null), delete(MEMBER_ID, " "), delete(MEMBER_ID, "가"),
			delete(MEMBER_ID, "가".repeat(201)), bulkDelete("[" + MEMBER_ID + "]", " 가 "));

		assertThat(results).allSatisfy(result -> {
			assertThat(result).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("V001");
			assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("reason");
		});
		assertThat(deletedAt(MEMBER_ID)).isNull();
	}

	@Test
	@DisplayName("US5-AC2 회원 이메일이 있는 회원을 지우면 그 이메일로 사유·처리 시각·완전 삭제 예정일(한국 시각)·운영 이메일이 든 메일이 간다")
	void memberEmailGetsNotice() {
		assertThat(delete(MEMBER_ID, REASON)).hasStatus(204);

		OutboxMail mail = waitForMail(EMAIL);
		LocalDateTime deletedAt = deletedAt(MEMBER_ID);
		assertThat(mail.mail()).isEqualTo(AuthMail.ACCOUNT_DELETED_BY_ADMIN);
		assertThat(mail.body()).contains("사유: " + REASON)
			.contains("처리 시각: " + seoul(deletedAt))
			.contains("완전 삭제 예정일: " + seoul(deletedAt.plusDays(30)))
			.contains(SUPPORT);
		assertThat(jdbcTemplate.queryForObject("select deleted_reason from tb_user where id = ?", String.class,
			MEMBER_ID)).isEqualTo(REASON);
	}

	@Test
	@DisplayName("US5-AC3 회원 이메일이 없는 소셜 회원을 지우면 연결된 소셜 계정의 이메일로 같은 메일이 간다")
	void socialEmailGetsNotice() {
		long socialId = socialMember("google-sub-0001", SOCIAL_EMAIL);

		assertThat(get(socialId)).bodyJson().extractingPath("$.noticeChannel").isEqualTo("SOCIAL_EMAIL");
		assertThat(delete(socialId, REASON)).hasStatus(204);

		assertThat(waitForMail(SOCIAL_EMAIL).mail()).isEqualTo(AuthMail.ACCOUNT_DELETED_BY_ADMIN);
	}

	@Test
	@DisplayName("US5-AC4 보낼 주소가 없는 계정은 하나 조회의 noticeChannel이 NONE이고 지워도 메일이 가지 않는다")
	void noAddressSendsNothing() {
		assertThat(get(MEMBER_ID)).bodyJson().extractingPath("$.noticeChannel").isEqualTo("MEMBER_EMAIL");
		assertThat(get(ADMIN_ACCOUNT_ID)).bodyJson().extractingPath("$.noticeChannel").isEqualTo("NONE");

		assertThat(delete(ADMIN_ACCOUNT_ID, REASON)).hasStatus(204);

		pauseMillis(NO_MAIL_WAIT_MILLIS);
		assertThat(outbox().mails()).isEmpty();
		assertThat(deletedAt(ADMIN_ACCOUNT_ID)).isNotNull();
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	@DisplayName("US5-AC5 알림 메일을 보내지 못해도 지우기는 남고, 로그에 이메일 원문·사유가 없다")
	void mailFailureKeepsDeletion(CapturedOutput output) {
		doThrow(new IllegalStateException("smtp down " + EMAIL)).when(authMailSender)
			.sendNotice(anyString(), any(AuthMail.class), any(AccountNotice.class));

		assertThat(delete(MEMBER_ID, REASON)).hasStatus(204);

		pauseMillis(NO_MAIL_WAIT_MILLIS);
		assertThat(deletedAt(MEMBER_ID)).isNotNull();
		assertThat(output.getAll()).contains("계정 알림 메일을 보내지 못했습니다").doesNotContain(EMAIL)
			.doesNotContain(REASON).doesNotContain(EmailNormalizer.sha256Hex(EMAIL));
	}

	@Test
	@DisplayName("US5-AC6 \"삭제된 계정\" 보기에 지운 시각·사유·완전 삭제 예정일·복구 가능이 보이고 기본 목록에는 없다")
	void deletedViewShowsReason() {
		delete(MEMBER_ID, REASON);

		MvcTestResult deleted = mvc.get().uri(USERS + "?deleted=true").header(HttpHeaders.AUTHORIZATION, admin)
			.exchange();
		MvcTestResult active = mvc.get().uri(USERS).header(HttpHeaders.AUTHORIZATION, admin).exchange();

		assertThat(deleted).hasStatus(200);
		assertThat(deleted).bodyJson().extractingPath("$.content[*].id").asArray().containsExactly((int)MEMBER_ID);
		assertThat(deleted).bodyJson().extractingPath("$.content[0].deletedReason").isEqualTo(REASON);
		assertThat(deleted).bodyJson().extractingPath("$.content[0].deletedAt").asString().isNotBlank();
		assertThat(deleted).bodyJson().extractingPath("$.content[0].purgeAt").asString().isNotBlank();
		assertThat(deleted).bodyJson().extractingPath("$.content[0].restorable").isEqualTo(true);
		assertThat(active).bodyJson().extractingPath("$.content[*].id").asArray().doesNotContain((int)MEMBER_ID);
	}

	@Test
	@DisplayName("US5-AC7 지운 지 30일 안의 회원을 복구하면 다시 로그인되고 사유가 지워지며 복구 메일이 간다")
	void restoreBringsMemberBack() {
		delete(MEMBER_ID, REASON);
		waitForMail(EMAIL);
		outbox().clear();

		MvcTestResult restored = restore(MEMBER_ID);

		assertThat(restored).hasStatus(200);
		assertThat(restored).bodyJson().extractingPath("$.deletedReason").isNull();
		assertThat(login(LOGIN_ID, PASSWORD)).hasStatus(200);
		assertThat(jdbcTemplate.queryForObject("select deleted_reason is null and deleted_at is null from tb_user "
			+ "where id = ?", Boolean.class, MEMBER_ID)).isTrue();
		OutboxMail mail = waitForMail(EMAIL);
		assertThat(mail.mail()).isEqualTo(AuthMail.ACCOUNT_RESTORED_BY_ADMIN);
		assertThat(mail.body()).contains(SUPPORT);
	}

	@Test
	@DisplayName("US5-AC8 지운 회원의 아이디로 새 계정이 만들어졌으면 복구되지 않고 B508이다")
	void restoreBlockedByNewAccount() {
		delete(MEMBER_ID, REASON);
		assertThat(
			mvc.post().uri(USERS).header(HttpHeaders.AUTHORIZATION, admin).contentType(MediaType.APPLICATION_JSON)
				.content("{\"loginId\":\"" + LOGIN_ID + "\",\"name\":\"새 계정\",\"role\":\"ADMIN\"}").exchange())
			.hasStatus(201);

		MvcTestResult restored = restore(MEMBER_ID);

		assertThat(restored).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B508");
		assertThat(deletedAt(MEMBER_ID)).isNotNull();
	}

	@Test
	@DisplayName("US5-AC9 지운 지 30일이 지났거나 관리자 계정이면 B401, 파기된 계정은 R001이고 삭제된 계정 보기에 없다")
	void restoreNotAvailable() {
		delete(MEMBER_ID, REASON);
		delete(OTHER_ID, REASON);
		delete(ADMIN_ACCOUNT_ID, REASON);
		jdbcTemplate.update("update tb_user set deleted_at = ? where id = ?", LocalDateTime.now().minusDays(31),
			OTHER_ID);
		assertThat(memberPurgeApplication.purgeDue()).isOne();
		// 30일이 지났지만 아직 파기 전 (정리기가 아직 돌지 않음)
		jdbcTemplate.update("update tb_user set deleted_at = ? where id = ?", LocalDateTime.now().minusDays(31),
			MEMBER_ID);

		MvcTestResult expired = restore(MEMBER_ID);
		MvcTestResult adminAccount = restore(ADMIN_ACCOUNT_ID);
		MvcTestResult purged = restore(OTHER_ID);

		assertThat(expired).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B401");
		assertThat(adminAccount).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("B401");
		assertThat(purged).hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("R001");
		assertThat(mvc.get().uri(USERS + "?deleted=true").header(HttpHeaders.AUTHORIZATION, admin).exchange())
			.bodyJson().extractingPath("$.content[*].id").asArray().doesNotContain((int)OTHER_ID);
	}

	@Test
	@DisplayName("US5-AC10 지운 회원이 맞는 비밀번호로 로그인하면 A404와 운영 이메일, 틀리면 A006이고 실패 기록은 남지 않는다")
	void deletedMemberLoginNotice() {
		delete(MEMBER_ID, REASON);

		MvcTestResult wrong = login(LOGIN_ID, "wrong1234");
		MvcTestResult correct = login(LOGIN_ID, PASSWORD);

		assertThat(wrong).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A006");
		assertThat(correct).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A404");
		assertThat(correct).bodyJson().extractingPath("$.details.supportEmail").isEqualTo(SUPPORT);
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_login_failure where login_key = ?",
			Integer.class, LOGIN_ID)).isZero();
	}

	@Test
	@DisplayName("US5-AC11 지운 소셜 회원이 연결된 소셜 계정으로 로그인하면 emailInUse가 아니라 deletedByAdmin이고 새 회원이 없다")
	void deletedSocialMemberLoginNotice() {
		long socialId = socialMember("google-sub-0001", SOCIAL_EMAIL);
		delete(socialId, REASON);
		Integer members = memberCount();

		MvcTestResult callback = callback("code-again", "google-sub-0001", SOCIAL_EMAIL);

		assertThat(location(callback)).isEqualTo("/sign-in?oauthError=deletedByAdmin");
		assertThat(callback.getResponse().getCookie("oauth_signup")).isNull();
		assertThat(memberCount()).isEqualTo(members);
	}

	@Test
	@DisplayName("US5-AC12 지운 계정의 아이디·비밀번호 로그인과 소셜 로그인은 접속 이력에 A404로 남는다")
	void loginHistoryRecordsA404() {
		long socialId = socialMember("google-sub-0001", SOCIAL_EMAIL);
		String socialLoginId = jdbcTemplate.queryForObject("select login_id from tb_user where id = ?", String.class,
			socialId);
		delete(MEMBER_ID, REASON);
		delete(socialId, REASON);

		login(LOGIN_ID, PASSWORD);
		callback("code-again", "google-sub-0001", SOCIAL_EMAIL);

		assertThat(jdbcTemplate.queryForList("select login_id from tb_login_history where failure_code = 'A404' "
			+ "order by id", String.class)).containsExactly(LOGIN_ID, socialLoginId);
	}

	@Test
	@DisplayName("US5-AC13 한꺼번에 지우면 모두 같은 사유로 지워지고 회원마다 알림 메일이 간다")
	void bulkDeleteNotifiesEach() {
		assertThat(bulkDelete("[" + MEMBER_ID + "," + OTHER_ID + "]", REASON)).hasStatus(204);

		assertThat(jdbcTemplate.queryForList("select deleted_reason from tb_user where id in (?, ?)", String.class,
			MEMBER_ID, OTHER_ID)).containsOnly(REASON).hasSize(2);
		assertThat(waitForMail(EMAIL).mail()).isEqualTo(AuthMail.ACCOUNT_DELETED_BY_ADMIN);
		assertThat(waitForMail(OTHER_EMAIL).mail()).isEqualTo(AuthMail.ACCOUNT_DELETED_BY_ADMIN);
	}

	@Test
	@DisplayName("Edge 같은 회원을 둘이 함께 지우면 한 번만 지워지고 메일도 하나다")
	void concurrentDeleteOnce() throws Exception {
		List<Integer> statuses = runTogether(() -> delete(MEMBER_ID, REASON), () -> delete(MEMBER_ID, "다른 사유"));

		assertThat(statuses).containsExactlyInAnyOrder(204, 404);
		waitForMail(EMAIL);
		pauseMillis(NO_MAIL_WAIT_MILLIS);
		assertThat(outbox().mails()).hasSize(1);
	}

	@Test
	@DisplayName("Edge 같은 회원을 둘이 함께 복구하면 한 번만 복구되고 복구 메일도 하나다")
	void concurrentRestoreOnce() throws Exception {
		delete(MEMBER_ID, REASON);
		waitForMail(EMAIL);
		outbox().clear();

		List<Integer> statuses = runTogether(() -> restore(MEMBER_ID), () -> restore(MEMBER_ID));

		assertThat(statuses).containsExactlyInAnyOrder(200, 404);
		waitForMail(EMAIL);
		pauseMillis(NO_MAIL_WAIT_MILLIS);
		assertThat(outbox().mails()).hasSize(1);
	}

	@Test
	@DisplayName("Edge 복구한 회원은 지운 때부터 30일이 지나도 파기되지 않는다 (복구와 파기)")
	void restoredMemberIsNotPurged() {
		delete(MEMBER_ID, REASON);
		jdbcTemplate.update("update tb_user set deleted_at = ? where id = ?", LocalDateTime.now().minusDays(29),
			MEMBER_ID);
		assertThat(restore(MEMBER_ID)).hasStatus(200);

		assertThat(memberPurgeApplication.purgeDue()).isZero();
		assertThat(login(LOGIN_ID, PASSWORD)).hasStatus(200);
	}

	@Test
	@DisplayName("D7 지운 회원과 같은 이메일의 다른 소셜 계정으로 처음 로그인하면 지금처럼 emailInUse다")
	void otherSocialAccountWithSameEmail() {
		delete(MEMBER_ID, REASON);

		MvcTestResult callback = callback("code-1", "google-sub-9999", EMAIL);

		assertThat(location(callback)).isEqualTo("/sign-in?oauthError=emailInUse");
	}

	// ---------- 도우미 ----------

	// ---------- 2026-12-13 계정 안내 메일 문구 (US5-AC14·AC15, tasks T088) ----------

	@Test
	@DisplayName("US5-AC14 관리자가 지운 지 30일 안의 회원 이메일로 가입 코드를 받으면 응답은 새 이메일과 같고, 완전 삭제 예정일과 "
		+ "문의하면 복구할 수 있다는 안내(사유 없음)가 가며, 30일이 지났으면 이미 가입된 이메일 안내다")
	void signupCodeForDeletedMemberEmail() {
		long socialId = socialMember("google-sub-0001", SOCIAL_EMAIL);
		delete(MEMBER_ID, REASON);
		delete(socialId, REASON);
		delete(OTHER_ID, REASON);
		jdbcTemplate.update("update tb_user set deleted_at = date_sub(now(6), interval 31 day) where id = ?", OTHER_ID);
		// 지우기 알림 셋이 다 온 뒤에 비운다 (늦게 온 지우기 알림을 가입 안내로 잘못 읽지 않게)
		waitForMail(EMAIL);
		waitForMail(SOCIAL_EMAIL);
		waitForMail(OTHER_EMAIL);
		outbox().clear();
		LocalDateTime deletedAt = deletedAt(MEMBER_ID);

		MvcTestResult fresh = requestSignupCode("new@example.com");
		MvcTestResult member = requestSignupCode(EMAIL);
		MvcTestResult social = requestSignupCode(SOCIAL_EMAIL);
		MvcTestResult expired = requestSignupCode(OTHER_EMAIL);

		assertThat(List.of(member, social, expired)).allSatisfy(result -> {
			assertThat(result).hasStatus(202);
			assertThat(body(result)).isEqualTo(body(fresh));
		});
		OutboxMail mail = waitForMail(EMAIL);
		assertThat(mail.mail()).isEqualTo(AuthMail.SIGNUP_BLOCKED_DELETED_BY_ADMIN);
		assertThat(mail.code()).isNull();
		assertThat(mail.body()).contains("관리자에 의해 삭제")
			.contains("완전 삭제 예정일: " + seoul(deletedAt.plusDays(30)))
			.contains("문의하면 계정을 복구할 수 있습니다")
			.contains("문의: " + SUPPORT)
			.doesNotContain(REASON);
		assertThat(waitForMail(SOCIAL_EMAIL).mail()).isEqualTo(AuthMail.SIGNUP_BLOCKED_DELETED_BY_ADMIN);
		assertThat(waitForMail(OTHER_EMAIL).mail()).isEqualTo(AuthMail.ALREADY_REGISTERED);
		assertThat(jdbcTemplate.queryForList("select mail_kind from tb_email_verification", String.class))
			.containsExactlyInAnyOrder("CODE", "DELETED_BY_ADMIN", "DELETED_BY_ADMIN", "ALREADY_REGISTERED");
	}

	@Test
	@DisplayName("US5-AC15 잠긴 채 지운 회원은 삭제된 계정 목록에 잠김으로 보이고, unlock으로 복구하면 잠금도 풀려 로그인되며 "
		+ "\"로그인할 수 있다\" 메일이, 본문 없이 복구하면 잠금이 남아 A007이고 \"아직 로그인이 제한돼 있다\" 메일이 간다")
	void restoreLockedMember() {
		jdbcTemplate.update("update tb_user set locked_at = now(6) where id in (?, ?)", MEMBER_ID, OTHER_ID);
		delete(MEMBER_ID, REASON);
		delete(OTHER_ID, REASON);
		waitForMail(EMAIL);
		waitForMail(OTHER_EMAIL);
		outbox().clear();

		MvcTestResult deleted = mvc.get().uri(USERS + "?deleted=true").header(HttpHeaders.AUTHORIZATION, admin)
			.exchange();
		MvcTestResult unlocked = mvc.post().uri(USERS + "/" + MEMBER_ID + "/restore")
			.header(HttpHeaders.AUTHORIZATION, admin).contentType(MediaType.APPLICATION_JSON)
			.content("{\"unlock\":true}").exchange();
		MvcTestResult stillLocked = restore(OTHER_ID);

		assertThat(deleted).bodyJson().extractingPath("$.content[*].locked").asArray().containsExactly(true, true);
		assertThat(unlocked).hasStatus(200).bodyJson().extractingPath("$.locked").isEqualTo(false);
		assertThat(login(LOGIN_ID, PASSWORD)).hasStatus(200);
		OutboxMail unlockedMail = waitForMail(EMAIL);
		assertThat(unlockedMail.mail()).isEqualTo(AuthMail.ACCOUNT_RESTORED_BY_ADMIN);
		assertThat(unlockedMail.body()).contains("이제 전처럼 로그인할 수 있습니다");
		assertThat(stillLocked).hasStatus(200).bodyJson().extractingPath("$.locked").isEqualTo(true);
		assertThat(login("park_user", PASSWORD)).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A007");
		OutboxMail lockedMail = waitForMail(OTHER_EMAIL);
		assertThat(lockedMail.mail()).isEqualTo(AuthMail.ACCOUNT_RESTORED_STILL_LOCKED);
		assertThat(lockedMail.body()).contains("계정은 복구됐지만 아직 로그인이 제한돼 있습니다")
			.doesNotContain("로그인할 수 있습니다");
	}

	private FakeAuthMailSender outbox() {
		return (FakeAuthMailSender)authMailSender;
	}

	/** 019 가입을 마친 회원과 같은 행: 비밀번호, 회원 이메일, 이메일 점유 */
	private void basicMember(long id, String loginId, String email) {
		testUsers.create(id, loginId, PASSWORD, Role.USER);
		jdbcTemplate.update("insert into tb_user_email (user_id, email, verified_at, created_at, updated_at) "
			+ "values (?, ?, now(6), now(6), now(6))", id, email);
		jdbcTemplate.update("insert into tb_email_claim (email_hash, user_id, created_at) values (?, ?, now(6))",
			EmailNormalizer.sha256Hex(email), id);
	}

	private MvcTestResult delete(long id, String reason) {
		String body = reason == null ? "{}" : "{\"reason\":\"" + reason + "\"}";
		return mvc.delete().uri(USERS + "/" + id).header(HttpHeaders.AUTHORIZATION, admin)
			.contentType(MediaType.APPLICATION_JSON).content(body).exchange();
	}

	private MvcTestResult bulkDelete(String ids, String reason) {
		return mvc.post().uri(USERS + "/bulk-delete").header(HttpHeaders.AUTHORIZATION, admin)
			.contentType(MediaType.APPLICATION_JSON).content("{\"ids\":" + ids + ",\"reason\":\"" + reason + "\"}")
			.exchange();
	}

	private MvcTestResult restore(long id) {
		return mvc.post().uri(USERS + "/" + id + "/restore").header(HttpHeaders.AUTHORIZATION, admin).exchange();
	}

	private MvcTestResult requestSignupCode(String email) {
		return mvc.post().uri("/api/v1/auth/sign-up/email-codes").contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"" + email + "\"}").exchange();
	}

	private MvcTestResult get(long id) {
		return mvc.get().uri(USERS + "/" + id).header(HttpHeaders.AUTHORIZATION, admin).exchange();
	}

	private MvcTestResult login(String loginId, String password) {
		return mvc.post().uri(LOGIN).contentType(MediaType.APPLICATION_JSON)
			.content("{\"loginId\":\"" + loginId + "\",\"password\":\"" + password + "\"}").exchange();
	}

	/** 구글로 처음 가입한 소셜 회원(회원 이메일 없음). 회원 ID */
	private long socialMember(String subject, String email) {
		Cookie signup = callback("code-" + subject, subject, email).getResponse().getCookie("oauth_signup");
		MvcTestResult signedUp = mvc.post().uri("/api/v1/auth/oauth/sign-up").cookie(signup)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"nickname\":\"소셜회원\",\"agreements\":[{\"type\":\"SERVICE\",\"version\":\"draft\"},"
				+ "{\"type\":\"PRIVACY\",\"version\":\"draft\"}]}")
			.exchange();
		assertThat(signedUp).hasStatus(200);
		Number id = JsonPath.read(body(mvc.get().uri("/api/v1/users/me")
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + JsonPath.read(body(signedUp), "$.accessToken")).exchange()),
			"$.id");
		return id.longValue();
	}

	private MvcTestResult callback(String code, String subject, String email) {
		provider.register(code, subject, email, true, "Provider Name");
		MvcTestResult authorize = mvc.get().uri(OAUTH + "/authorize").exchange();
		String state = UriComponentsBuilder.fromUriString(location(authorize)).build().getQueryParams()
			.getFirst("state");
		MvcTestResult callback = mvc.get().uri(OAUTH + "/callback?code={code}&state={state}", code, state)
			.cookie(authorize.getResponse().getCookie("oauth_state")).exchange();
		assertThat(callback).hasStatus(302);
		return callback;
	}

	private List<Integer> runTogether(java.util.concurrent.Callable<MvcTestResult> first,
		java.util.concurrent.Callable<MvcTestResult> second) throws Exception {
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			List<Future<MvcTestResult>> futures = new ArrayList<>();
			for (java.util.concurrent.Callable<MvcTestResult> task : List.of(first, second)) {
				futures.add(executor.submit(() -> {
					start.await();
					return task.call();
				}));
			}
			start.countDown();
			List<Integer> statuses = new ArrayList<>();
			for (Future<MvcTestResult> future : futures) {
				statuses.add(future.get().getResponse().getStatus());
			}
			return statuses;
		} finally {
			executor.shutdownNow();
		}
	}

	private LocalDateTime deletedAt(long id) {
		return jdbcTemplate.queryForObject("select deleted_at from tb_user where id = ?", LocalDateTime.class, id);
	}

	/** system(1)을 뺀 회원 수 */
	private Integer memberCount() {
		return jdbcTemplate.queryForObject("select count(*) from tb_user where id <> 1", Integer.class);
	}

	private static String seoul(LocalDateTime time) {
		return time.atZone(ZoneId.systemDefault()).withZoneSameInstant(ZoneId.of("Asia/Seoul")).format(NOTICE_TIME);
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

	private static String location(MvcTestResult result) {
		return result.getResponse().getHeader(HttpHeaders.LOCATION);
	}

	private static String body(MvcTestResult result) {
		try {
			return result.getResponse().getContentAsString();
		} catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
