package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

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
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.util.UriComponentsBuilder;

import com.jayway.jsonpath.JsonPath;
import com.moa.api.service.user.EmailNormalizer;
import com.moa.common.mail.AuthMail;
import com.moa.common.mail.FakeAuthMailSender.OutboxMail;
import com.moa.common.security.Role;
import com.moa.support.FakeNaverOAuthProviderClient;
import com.moa.support.ForbiddenWordSeed;

import jakarta.servlet.http.Cookie;

/**
 * 네이버 로그인 (specs/022-naver-login, tasks T038 "AC와 테스트"). 제공자는 FakeNaverOAuthProviderClient로 바꾼다.
 * 가짜 네이버는 기본이 꺼져 있고 이 테스트에서만 켠다(다른 테스트의 제공자 목록이 바뀌지 않게).
 * 브라우저 흐름은 authorize → callback(oauth_email) → GET·POST email-code → verify(oauth_signup 또는 oauth_link) →
 * sign-up 또는 link/verified 순서로 쿠키를 이어 붙여 흉내 낸다. 메일은 가짜 발송기 우편함에서 코드를 읽는다.
 * 정지·관리자 삭제는 021 공통 준비(관리자 API)를 쓴다. 화면 문구는 프론트 테스트(naver-login.dom.test.tsx)가 본다.
 */
class NaverLoginAcceptanceTest extends SuspensionAcceptanceSupport {

	private static final String AUTH = "/api/v1/auth/oauth";
	private static final String NAVER = AUTH + "/naver";
	private static final String EMAIL_CODE = AUTH + "/email-code";
	private static final String EMAIL_CODE_VERIFY = EMAIL_CODE + "/verify";
	private static final String LINK = AUTH + "/link";
	private static final String LINK_VERIFIED = LINK + "/verified";
	private static final String SIGN_UP = AUTH + "/sign-up";
	private static final String ACCOUNTS = "/api/v1/users/me/social-accounts";
	private static final String EMAIL_SIGNUP_CODES = "/api/v1/auth/sign-up/email-codes";
	private static final String VERIFY_EMAIL_PATH = "/sign-in/verify-email";
	private static final String NEW_EMAIL = "lee@example.com";
	private static final String SUBJECT = "naver-subject-0001";
	private static final String MEMBER_TAG = "0421";

	@Autowired
	private FakeNaverOAuthProviderClient naver;

	@Autowired
	private ForbiddenWordSeed forbiddenWordSeed;

	@BeforeEach
	void enableNaver() {
		// 금칙어 처음 목록 (025). DatabaseCleaner가 지우므로 되돌린다
		forbiddenWordSeed.restore();
		naver.setEnabled(true);
		// 코드 연동 안내의 닉네임 태그 (US3-AC2). 기본 회원(kim_user)에 프로필을 둔다
		jdbcTemplate.update("insert into tb_user_profile (user_id, nickname_key, nickname_tag, created_at, updated_at) "
			+ "values (?, ?, ?, now(6), now(6))", MEMBER_ID, LOGIN_ID, MEMBER_TAG);
	}

	@AfterEach
	void resetNaver() {
		naver.reset();
	}

	// ---------- US1 네이버로 가입한다 ----------

	@Test
	@DisplayName("US1-AC1 네이버 설정이 있으면 제공자 목록에 naver가 구글 뒤에 있고, 없으면 빠지며 시작하면 설정 없음 안내다")
	void providersIncludeNaver() {
		assertThat(mvc.get().uri(AUTH + "/providers")).hasStatus(200).bodyJson().extractingPath("$.providers")
			.asArray().containsExactly("google", "naver");

		naver.setEnabled(false);

		assertThat(mvc.get().uri(AUTH + "/providers")).bodyJson().extractingPath("$.providers").asArray()
			.containsExactly("google");
		assertThat(location(mvc.get().uri(NAVER + "/authorize").exchange())).isEqualTo("/sign-in?oauthError=disabled");
	}

	@Test
	@DisplayName("US1-AC2 처음 들어온 네이버는 이메일 확인 화면으로 가고, 코드를 받으면 SOCIAL_EMAIL_CODE 메일이 간다. "
		+ "회원·연결·점유는 아직 없다")
	void firstNaverLoginGoesToEmailCheck() {
		Integer members = memberCount();

		MvcTestResult callback = callback("code-1", SUBJECT, " Lee@Example.com ", "/notices");

		assertThat(location(callback)).isEqualTo(VERIFY_EMAIL_PATH + "?next=/notices");
		Cookie email = emailCookie(callback);
		assertThat(callback.getResponse().getCookie("oauth_signup")).isNull();
		assertThat(callback.getResponse().getCookie("oauth_link")).isNull();
		assertThat(callback.getResponse().getCookie("refresh_token")).isNull();
		MvcTestResult pending = mvc.get().uri(EMAIL_CODE).cookie(email).exchange();
		assertThat(pending).hasStatus(200);
		assertThat(pending).bodyJson().extractingPath("$.email").isEqualTo(NEW_EMAIL);
		assertThat(pending).bodyJson().extractingPath("$.provider").isEqualTo("NAVER");
		assertThat(pending).bodyJson().extractingPath("$.next").isNull();
		MvcTestResult requested = requestCode(email);
		assertThat(requested).hasStatus(202);
		assertThat(requested).bodyJson().extractingPath("$.expiresInSeconds").isEqualTo(600);
		OutboxMail mail = waitForMail(NEW_EMAIL, AuthMail.SOCIAL_EMAIL_CODE);
		assertThat(mail.mail()).isEqualTo(AuthMail.SOCIAL_EMAIL_CODE);
		assertThat(mail.code()).matches("\\d{6}");
		assertThat(memberCount()).isEqualTo(members);
		assertThat(naverLinkCount()).isZero();
		assertThat(claimOwner(NEW_EMAIL)).isNull();
	}

	@Test
	@DisplayName("US1-AC3 맞는 코드를 넣으면 next=SIGN_UP이고 이메일 확인 대기가 지워지며 가입 대기(30분)를 받는다")
	void correctCodeLeadsToSignUp() {
		Cookie email = emailCookie(callback("code-1", SUBJECT, NEW_EMAIL, null));
		requestCode(email);

		MvcTestResult verified = verifyCode(email, waitForMail(NEW_EMAIL, AuthMail.SOCIAL_EMAIL_CODE).code());

		assertThat(verified).hasStatus(200);
		assertThat(verified).bodyJson().extractingPath("$.next").isEqualTo("SIGN_UP");
		assertThat(verified.getResponse().getCookie("oauth_email").getMaxAge()).isZero();
		Cookie signup = verified.getResponse().getCookie("oauth_signup");
		assertThat(signup).isNotNull();
		assertThat(signup.getMaxAge()).isEqualTo(1800);
		assertThat(verified.getResponse().getCookie("oauth_link")).isNull();
	}

	@Test
	@DisplayName("US1-AC4 닉네임·약관을 마치면 비밀번호 없는 회원이 생기고 로그인된다. 연결은 확인된 이메일이고 그 이메일을 점유한다")
	void signUpCreatesNaverMember() {
		MvcTestResult signedUp = signUp(verifiedSignupCookie(SUBJECT, NEW_EMAIL), "네이버킴");

		assertThat(signedUp).hasStatus(200);
		assertThat(signedUp.getResponse().getCookie("refresh_token")).isNotNull();
		long userId = meId(signedUp);
		assertThat(jdbcTemplate.queryForObject("select password is null from tb_user where id = ?", Boolean.class,
			userId)).isTrue();
		assertThat(jdbcTemplate.queryForObject("select concat(user_id, ':', email, ':', email_verified) "
			+ "from tb_user_social_account where provider = 'NAVER' and subject = ?", String.class, SUBJECT))
			.isEqualTo(userId + ":" + NEW_EMAIL + ":1");
		assertThat(claimOwner(NEW_EMAIL)).isEqualTo(userId);
	}

	@Test
	@DisplayName("US1-AC5 틀린 코드는 B501(남은 횟수), 다섯 번 틀리면 B503(맞는 코드도), 시간이 지난 코드는 B502다")
	void wrongAndExpiredCodes() {
		Cookie email = emailCookie(callback("code-1", SUBJECT, NEW_EMAIL, null));
		requestCode(email);
		String code = waitForMail(NEW_EMAIL, AuthMail.SOCIAL_EMAIL_CODE).code();
		String wrong = code.equals("000000") ? "111111" : "000000";

		for (int attempt = 1; attempt <= 4; attempt++) {
			MvcTestResult miss = verifyCode(email, wrong);
			assertThat(miss).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("B501");
			assertThat(miss).bodyJson().extractingPath("$.details.remainingAttempts").isEqualTo(5 - attempt);
		}
		assertThat(verifyCode(email, wrong)).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("B503");
		assertThat(verifyCode(email, code)).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("B503");

		passResendInterval();
		outbox().clear();
		requestCode(email);
		String second = waitForMail(NEW_EMAIL, AuthMail.SOCIAL_EMAIL_CODE).code();
		jdbcTemplate.update("update tb_email_verification set expires_at = date_sub(now(), interval 1 second)");
		MvcTestResult expired = verifyCode(email, second);

		assertThat(expired).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("B502");
		assertThat(expired.getResponse().getCookie("oauth_signup")).isNull();
		assertThat(naverLinkCount()).isZero();
	}

	@Test
	@DisplayName("US1-AC5 60초 안에 다시 받으면 B504(남은 초), 019 가입 코드와 합쳐 1시간에 5번을 넘으면 B505이고 메일이 가지 않는다")
	void resendLimitsAreSharedWith019() {
		Cookie email = emailCookie(callback("code-1", SUBJECT, NEW_EMAIL, null));
		assertThat(requestCode(email)).hasStatus(202);
		waitForMail(NEW_EMAIL, AuthMail.SOCIAL_EMAIL_CODE);

		MvcTestResult tooSoon = requestCode(email);

		assertThat(tooSoon).hasStatus(429).bodyJson().extractingPath("$.code").isEqualTo("B504");
		assertThat(tooSoon).bodyJson().extractingPath("$.details.retryAfterSeconds").asNumber()
			.satisfies(seconds -> assertThat(seconds.intValue()).isBetween(1, 60));

		// 네이버 1번 + 019 가입 3번 + 네이버 1번 = 5번 (다시 받기 간격만 지나게 한다. 모두 1시간 안이다)
		for (int sent = 0; sent < 3; sent++) {
			passResendInterval();
			assertThat(mvc.post().uri(EMAIL_SIGNUP_CODES).contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + NEW_EMAIL + "\"}").exchange()).hasStatus(202);
		}
		passResendInterval();
		assertThat(requestCode(email)).hasStatus(202);
		passResendInterval();
		pauseMillis(300);
		int mailsBefore = outbox().mails().size();

		MvcTestResult sixth = requestCode(email);

		assertThat(sixth).hasStatus(429).bodyJson().extractingPath("$.code").isEqualTo("B505");
		pauseMillis(300);
		assertThat(outbox().mails()).hasSize(mailsBefore);
	}

	@Test
	@DisplayName("US1-AC6 이메일을 확인하기 전에 떠나면 회원·연결이 없고, 다시 네이버로 들어오면 이메일 확인부터 한다")
	void leavingBeforeCheckCreatesNothing() {
		Integer members = memberCount();
		requestCode(emailCookie(callback("code-1", SUBJECT, NEW_EMAIL, null)));

		MvcTestResult again = callback("code-2", SUBJECT, NEW_EMAIL, null);

		assertThat(location(again)).isEqualTo(VERIFY_EMAIL_PATH);
		assertThat(again.getResponse().getCookie("oauth_signup")).isNull();
		assertThat(memberCount()).isEqualTo(members);
		assertThat(naverLinkCount()).isZero();
	}

	@Test
	@DisplayName("US1-AC8 같은 네이버 계정으로 코드를 맞힌 가입 대기가 남아 있으면 다시 들어와도 코드 없이 next=SIGN_UP, "
		+ "다른 네이버 계정이면 아니다")
	void verifiedSignupContinues() {
		Cookie signup = verifiedSignupCookie(SUBJECT, NEW_EMAIL);
		outbox().clear();

		Cookie sameEmail = emailCookie(callback("code-2", SUBJECT, NEW_EMAIL, null));
		Cookie otherEmail = emailCookie(callback("code-3", "naver-subject-0002", "choi@example.com", null));
		MvcTestResult same = mvc.get().uri(EMAIL_CODE).cookie(sameEmail, signup).exchange();
		MvcTestResult other = mvc.get().uri(EMAIL_CODE).cookie(otherEmail, signup).exchange();

		assertThat(same).hasStatus(200).bodyJson().extractingPath("$.next").isEqualTo("SIGN_UP");
		assertThat(other).hasStatus(200).bodyJson().extractingPath("$.next").isNull();
		pauseMillis(300);
		assertThat(outbox().mails()).isEmpty();
	}

	// ---------- US2 다시 로그인한다 ----------

	@Test
	@DisplayName("US2-AC1 연결된 네이버로 다시 들어오면 코드 메일 없이 같은 회원으로 로그인한다")
	void linkedNaverLogsInDirectly() {
		long userId = naverMember(SUBJECT, NEW_EMAIL);
		outbox().clear();

		MvcTestResult again = callback("code-again", SUBJECT, NEW_EMAIL, "/notices");

		assertThat(location(again)).isEqualTo("/auth/oauth/done?next=/notices");
		assertThat(refreshedUserId(again)).isEqualTo(userId);
		assertThat(again.getResponse().getCookie("oauth_email")).isNull();
		pauseMillis(300);
		assertThat(outbox().mails()).isEmpty();
	}

	@Test
	@DisplayName("US2-AC2 네이버 이메일이 바뀌어도 같은 회원으로 로그인하고, 저장된 이메일과 점유는 그대로다")
	void changedEmailKeepsMember() {
		long userId = naverMember(SUBJECT, NEW_EMAIL);

		MvcTestResult again = callback("code-again", SUBJECT, "changed@example.com", null);

		assertThat(location(again)).isEqualTo("/auth/oauth/done");
		assertThat(refreshedUserId(again)).isEqualTo(userId);
		assertThat(jdbcTemplate.queryForObject("select email from tb_user_social_account where subject = ?",
			String.class, SUBJECT)).isEqualTo(NEW_EMAIL);
		assertThat(claimOwner(NEW_EMAIL)).isEqualTo(userId);
		assertThat(claimOwner("changed@example.com")).isNull();
	}

	@Test
	@DisplayName("US2-AC3 탈퇴 유예·관리자 삭제·접속 차단 정지·관리자 잠금인 네이버 회원은 구글과 같은 안내로 간다")
	void blockedMembersGetSameNotices() {
		long withdrawn = naverMember("naver-subject-0011", "w@example.com");
		long deleted = naverMember("naver-subject-0012", "d@example.com");
		long suspended = naverMember("naver-subject-0013", "s@example.com");
		long locked = naverMember("naver-subject-0014", "l@example.com");
		jdbcTemplate.update("update tb_user set withdrawn_at = now(6) where id = ?", withdrawn);
		assertThat(adminDelete(deleted, REASON)).hasStatus2xxSuccessful();
		assertThat(suspend(suspended, "ACCESS_BLOCKED", "DAYS_30", REASON)).hasStatus2xxSuccessful();
		jdbcTemplate.update("update tb_user set locked_at = now(6) where id = ?", locked);
		Integer members = memberCount();

		assertThat(location(callback("c-11", "naver-subject-0011", "w@example.com", null)))
			.startsWith("/sign-in/recover");
		assertThat(location(callback("c-12", "naver-subject-0012", "d@example.com", null)))
			.isEqualTo("/sign-in?oauthError=deletedByAdmin");
		assertThat(location(callback("c-13", "naver-subject-0013", "s@example.com", null)))
			.startsWith("/sign-in?oauthError=suspended&suspendedUntil=");
		assertThat(location(callback("c-14", "naver-subject-0014", "l@example.com", null)))
			.isEqualTo("/sign-in?oauthError=locked");
		assertThat(memberCount()).isEqualTo(members);
	}

	// ---------- US3 이미 가입한 이메일: 코드로 연동 ----------

	@Test
	@DisplayName("US3-AC1 이미 쓰는 이메일과 새 이메일의 콜백·화면 값·코드 받기 응답이 같고 둘 다 코드 메일이다")
	void ownedAndNewEmailsLookAlike() {
		MvcTestResult ownedCallback = callback("code-1", SUBJECT, EMAIL, null);
		MvcTestResult newCallback = callback("code-2", "naver-subject-0002", NEW_EMAIL, null);
		Cookie owned = emailCookie(ownedCallback);
		Cookie fresh = emailCookie(newCallback);

		assertThat(location(ownedCallback)).isEqualTo(location(newCallback)).isEqualTo(VERIFY_EMAIL_PATH);
		MvcTestResult ownedPending = mvc.get().uri(EMAIL_CODE).cookie(owned).exchange();
		MvcTestResult newPending = mvc.get().uri(EMAIL_CODE).cookie(fresh).exchange();
		assertThat(body(ownedPending).replace(EMAIL, "*")).isEqualTo(body(newPending).replace(NEW_EMAIL, "*"));
		MvcTestResult ownedRequested = requestCode(owned);
		MvcTestResult newRequested = requestCode(fresh);
		assertThat(ownedRequested.getResponse().getStatus()).isEqualTo(newRequested.getResponse().getStatus())
			.isEqualTo(202);
		assertThat(body(ownedRequested)).isEqualTo(body(newRequested));
		assertThat(waitForMail(EMAIL).mail()).isEqualTo(AuthMail.SOCIAL_EMAIL_CODE);
		assertThat(waitForMail(NEW_EMAIL).mail()).isEqualTo(AuthMail.SOCIAL_EMAIL_CODE);
	}

	@Test
	@DisplayName("US3-AC2 이미 쓰는 이메일의 코드를 맞히면 next=LINK이고 연동 화면에 그 계정의 닉네임·태그가 보인다. "
		+ "아이디·이메일은 보이지 않고 아직 연결은 없다")
	void ownedEmailLeadsToCodeLink() {
		MvcTestResult verified = verifiedCodeFor(SUBJECT, EMAIL);

		assertThat(verified).hasStatus(200).bodyJson().extractingPath("$.next").isEqualTo("LINK");
		assertThat(verified.getResponse().getCookie("oauth_signup")).isNull();
		MvcTestResult pending = mvc.get().uri(LINK).cookie(linkCookie(verified)).exchange();
		assertThat(pending).hasStatus(200);
		assertThat(pending).bodyJson().extractingPath("$.provider").isEqualTo("NAVER");
		assertThat(pending).bodyJson().extractingPath("$.method").isEqualTo("CODE");
		assertThat(pending).bodyJson().extractingPath("$.nickname").isEqualTo(LOGIN_ID);
		assertThat(pending).bodyJson().extractingPath("$.tag").isEqualTo(MEMBER_TAG);
		assertThat(pending).bodyJson().extractingPath("$.loginId").isNull();
		assertThat(body(pending)).doesNotContain(EMAIL);
		assertThat(naverLinkCount()).isZero();
	}

	@Test
	@DisplayName("US3-AC3 연동하고 로그인하면 그 회원으로 로그인하고 네이버가 확인된 이메일로 연결된다. "
		+ "비밀번호·회원 이메일·구글 연결은 그대로다 (기본 회원, 구글 회원)")
	void codeLinkLogsIn() {
		MvcTestResult linked = mvc.post().uri(LINK_VERIFIED).cookie(linkCookie(verifiedCodeFor(SUBJECT, EMAIL)))
			.exchange();

		assertThat(linked).hasStatus(200);
		assertThat(linked.getResponse().getCookie("refresh_token")).isNotNull();
		assertThat(linked.getResponse().getCookie("oauth_link").getMaxAge()).isZero();
		assertThat(meId(linked)).isEqualTo(MEMBER_ID);
		assertThat(naverRow(SUBJECT)).isEqualTo(MEMBER_ID + ":" + EMAIL + ":1");
		assertThat(login(LOGIN_ID, PASSWORD)).hasStatus(200);
		assertThat(jdbcTemplate.queryForObject("select email from tb_user_email where user_id = ?", String.class,
			MEMBER_ID)).isEqualTo(EMAIL);

		long googleMember = socialMember("google-sub-0001", NEW_EMAIL);
		MvcTestResult googleLinked = mvc.post().uri(LINK_VERIFIED)
			.cookie(linkCookie(verifiedCodeFor("naver-subject-0002", NEW_EMAIL))).exchange();

		assertThat(googleLinked).hasStatus(200);
		assertThat(meId(googleLinked)).isEqualTo(googleMember);
		assertThat(jdbcTemplate.queryForList("select concat(provider, ':', email) from tb_user_social_account "
			+ "where user_id = ? order by provider", String.class, googleMember))
			.containsExactly("GOOGLE:" + NEW_EMAIL, "NAVER:" + NEW_EMAIL);
		assertThat(jdbcTemplate.queryForObject("select password is null from tb_user where id = ?", Boolean.class,
			googleMember)).isTrue();
	}

	@Test
	@DisplayName("US3-AC4 코드로 연동한 뒤 그 네이버로 다시 들어오면 이메일 확인 없이 바로 로그인한다")
	void codeLinkedLogsInDirectly() {
		assertThat(mvc.post().uri(LINK_VERIFIED).cookie(linkCookie(verifiedCodeFor(SUBJECT, EMAIL))).exchange())
			.hasStatus(200);

		MvcTestResult again = callback("code-again", SUBJECT, EMAIL, null);

		assertThat(location(again)).isEqualTo("/auth/oauth/done");
		assertThat(refreshedUserId(again)).isEqualTo(MEMBER_ID);
	}

	@Test
	@DisplayName("US3-AC5 \"내 계정이 아니에요\"(DELETE /link) 뒤에는 연동할 수 없고(A009) 바뀐 것이 없다")
	void notMineDiscardsCodeLink() {
		Cookie link = linkCookie(verifiedCodeFor(SUBJECT, EMAIL));

		MvcTestResult discarded = mvc.delete().uri(LINK).cookie(link).exchange();
		MvcTestResult after = mvc.post().uri(LINK_VERIFIED).cookie(discarded.getResponse().getCookie("oauth_link"))
			.exchange();

		assertThat(discarded).hasStatus(204);
		assertThat(discarded.getResponse().getCookie("oauth_link").getMaxAge()).isZero();
		assertThat(after).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("A009");
		assertThat(naverLinkCount()).isZero();
	}

	@Test
	@DisplayName("US3-AC6 이메일 주인이 관리자 계정·관리자 잠금·탈퇴 유예·관리자 삭제 유예·이미 네이버 연결이면 코드를 맞혀도 "
		+ "같은 A015이고 연동 대기가 없다")
	void ineligibleOwnersAreRejectedAlike() {
		ownedMember(30L, "ops_owner", Role.ADMIN, "admin@example.com");
		ownedMember(31L, "locked_owner", Role.USER, "locked@example.com");
		jdbcTemplate.update("update tb_user set locked_at = now(6) where id = 31");
		ownedMember(32L, "gone_owner", Role.USER, "gone@example.com");
		jdbcTemplate.update("update tb_user set withdrawn_at = now(6) where id = 32");
		ownedMember(33L, "deleted_owner", Role.USER, "deleted@example.com");
		assertThat(adminDelete(33L, REASON)).hasStatus2xxSuccessful();
		ownedMember(34L, "naver_owner", Role.USER, "linked@example.com");
		jdbcTemplate.update("insert into tb_user_social_account (user_id, provider, subject, email, display_name, "
			+ "created_at) values (34, 'NAVER', 'naver-subject-0034', 'linked@example.com', null, now(6))");

		List<MvcTestResult> results = List.of(verifiedCodeFor("naver-subject-0030", "admin@example.com"),
			verifiedCodeFor("naver-subject-0031", "locked@example.com"),
			verifiedCodeFor("naver-subject-0032", "gone@example.com"),
			verifiedCodeFor("naver-subject-0033", "deleted@example.com"),
			verifiedCodeFor("naver-subject-0035", "linked@example.com"));

		assertThat(results).allSatisfy(result -> {
			assertThat(result).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("A015");
			assertThat(result.getResponse().getCookie("oauth_link")).isNull();
			assertThat(result.getResponse().getCookie("oauth_signup")).isNull();
		});
		assertThat(naverLinkCount()).isOne();
	}

	@Test
	@DisplayName("US3-AC7 이메일 주인이 읽기 전용 정지면 A406(until), 접속 차단 정지면 A405이고 연동 대기가 없다")
	void suspendedOwnersAreRejected() {
		assertThat(suspend(MEMBER_ID, "READ_ONLY", "DAYS_30", REASON)).hasStatus2xxSuccessful();
		assertThat(suspend(OTHER_ID, "ACCESS_BLOCKED", "DAYS_30", REASON)).hasStatus2xxSuccessful();

		MvcTestResult readOnly = verifiedCodeFor(SUBJECT, EMAIL);
		MvcTestResult blocked = verifiedCodeFor("naver-subject-0002", OTHER_EMAIL);

		assertThat(readOnly).hasStatus(403).bodyJson().extractingPath("$.code").isEqualTo("A406");
		assertThat(readOnly).bodyJson().extractingPath("$.details.until").asString().isNotBlank();
		assertThat(blocked).hasStatus(401).bodyJson().extractingPath("$.code").isEqualTo("A405");
		assertThat(List.of(readOnly, blocked))
			.allSatisfy(result -> assertThat(result.getResponse().getCookie("oauth_link")).isNull());
		assertThat(naverLinkCount()).isZero();
	}

	@Test
	@DisplayName("US3-AC8 연동 대기가 없거나 위조면 A009, 그사이 계정이 잠기면 A015, 그 네이버가 그사이 다른 회원에 연결되면 "
		+ "A012이고 연결되지 않는다")
	void staleCodeLinkIsRejected() {
		Cookie link = linkCookie(verifiedCodeFor(SUBJECT, EMAIL));

		MvcTestResult noCookie = mvc.post().uri(LINK_VERIFIED).exchange();
		MvcTestResult forged = mvc.post().uri(LINK_VERIFIED).cookie(new Cookie("oauth_link", "forged")).exchange();
		MvcTestResult password = mvc.post().uri(LINK).cookie(link).contentType(MediaType.APPLICATION_JSON)
			.content("{\"password\":\"" + PASSWORD + "\"}").exchange();
		jdbcTemplate.update("update tb_user set locked_at = now(6) where id = ?", MEMBER_ID);
		MvcTestResult locked = mvc.post().uri(LINK_VERIFIED).cookie(link).exchange();
		jdbcTemplate.update("update tb_user set locked_at = null where id = ?", MEMBER_ID);
		jdbcTemplate.update("insert into tb_user_social_account (user_id, provider, subject, email, display_name, "
			+ "created_at) values (?, 'NAVER', ?, 'park@example.com', null, now(6))", OTHER_ID, SUBJECT);
		MvcTestResult linkedElsewhere = mvc.post().uri(LINK_VERIFIED).cookie(link).exchange();

		assertThat(noCookie).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("A009");
		assertThat(forged).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("A009");
		assertThat(password).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("A009");
		assertThat(locked).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("A015");
		assertThat(linkedElsewhere).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("A012");
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_user_social_account where user_id = ?",
			Integer.class, MEMBER_ID)).isZero();
		assertThat(List.of(locked, linkedElsewhere))
			.allSatisfy(result -> assertThat(result.getResponse().getCookie("refresh_token")).isNull());
	}

	@Test
	@DisplayName("US3-AC9 코드로 연동하면 접속 이력에 그 회원 아이디의 성공이 남고, 콜백·코드 확인 때는 남지 않는다")
	void codeLinkRecordsLoginHistory() {
		Cookie link = linkCookie(verifiedCodeFor(SUBJECT, EMAIL));
		Integer beforeLink = count("select count(*) from tb_login_history");

		mvc.post().uri(LINK_VERIFIED).cookie(link).exchange();

		assertThat(beforeLink).isZero();
		assertThat(jdbcTemplate.queryForList("select concat(login_id, ':', success, ':', coalesce(user_id, '')) "
			+ "from tb_login_history order by id", String.class)).containsExactly(LOGIN_ID + ":1:" + MEMBER_ID);
	}

	// ---------- US4 이메일 미동의·실패 안내 ----------

	@Test
	@DisplayName("US4-AC1 이메일을 주지 않거나 이메일 모양이 아니면 emailConsent 안내로 가고 A014 실패 이력이 남는다. 메일·회원이 없다")
	void missingEmailAsksForConsent() {
		Integer members = memberCount();

		MvcTestResult missing = callback("code-1", SUBJECT, null, null);
		MvcTestResult malformed = callback("code-2", "naver-subject-0002", "not-an-email", null);

		assertThat(List.of(missing, malformed)).allSatisfy(result -> {
			assertThat(location(result)).isEqualTo("/sign-in?oauthError=emailConsent&provider=naver");
			assertThat(result.getResponse().getCookie("oauth_email")).isNull();
		});
		assertThat(jdbcTemplate.queryForList("select concat(login_id, ':', success, ':', failure_code) "
			+ "from tb_login_history order by id", String.class))
			.containsExactly("naver:naver-su:0:A014", "naver:naver-su:0:A014");
		assertThat(memberCount()).isEqualTo(members);
		pauseMillis(300);
		assertThat(outbox().mails()).isEmpty();
	}

	@Test
	@DisplayName("US4-AC2 \"다시 동의하기\"(reprompt=true)로 시작하면 네이버 인가 주소에 재동의 요청이 붙는다")
	void repromptAsksAgain() {
		MvcTestResult reprompt = mvc.get().uri(NAVER + "/authorize?reprompt=true").exchange();

		assertThat(location(reprompt)).startsWith(FakeNaverOAuthProviderClient.AUTHORIZATION_ENDPOINT)
			.contains("auth_type=reprompt");
		assertThat(naver.lastReprompt()).isTrue();
		assertThat(location(mvc.get().uri(NAVER + "/authorize").exchange())).doesNotContain("auth_type");
	}

	@Test
	@DisplayName("US4-AC3 이미 연결된 네이버는 이메일을 주지 않아도 로그인한다")
	void linkedNaverWithoutEmailLogsIn() {
		long userId = naverMember(SUBJECT, NEW_EMAIL);

		MvcTestResult again = callback("code-again", SUBJECT, null, null);

		assertThat(location(again)).isEqualTo("/auth/oauth/done");
		assertThat(refreshedUserId(again)).isEqualTo(userId);
	}

	@Test
	@DisplayName("US4-AC4 네이버에서 취소하면 로그인 화면, state 불일치·교환 실패는 failed, 설정이 꺼지면 disabled다")
	void failuresGoToNotices() {
		Authorized authorized = authorize();
		MvcTestResult cancelled = mvc.get().uri(NAVER + "/callback?error=access_denied&state={state}",
			authorized.state()).cookie(authorized.cookie()).exchange();
		naver.register("code-1", SUBJECT, NEW_EMAIL);
		Authorized second = authorize();
		MvcTestResult forged = mvc.get().uri(NAVER + "/callback?code=code-1&state=forged").cookie(second.cookie())
			.exchange();
		Authorized third = authorize();
		MvcTestResult badCode = mvc.get().uri(NAVER + "/callback?code=unknown&state={state}", third.state())
			.cookie(third.cookie()).exchange();
		naver.setEnabled(false);
		MvcTestResult disabled = mvc.get().uri(NAVER + "/authorize").exchange();

		assertThat(location(cancelled)).isEqualTo("/sign-in");
		assertThat(location(forged)).isEqualTo("/sign-in?oauthError=failed");
		assertThat(location(badCode)).isEqualTo("/sign-in?oauthError=failed");
		assertThat(location(disabled)).isEqualTo("/sign-in?oauthError=disabled");
		assertThat(naverLinkCount()).isZero();
	}

	// ---------- US5 계정 관리 탭에서 연결 ----------

	@Test
	@DisplayName("US5-AC1 계정 관리 탭에서 네이버를 연결하면 코드 없이 연결된다. 그 이메일을 점유하지 않는다")
	void connectFromSettings() {
		MvcTestResult callback = connectCallback(MEMBER_ID, "code-1", SUBJECT, NEW_EMAIL);

		assertThat(location(callback)).isEqualTo("/settings?socialLink=confirm&provider=naver");
		MvcTestResult completed = complete(MEMBER_ID, connectCookie(callback));

		assertThat(completed).hasStatus(200);
		assertThat(completed).bodyJson().extractingPath("$.accounts[*].provider").asArray().containsExactly("NAVER");
		assertThat(claimOwner(NEW_EMAIL)).isNull();
		pauseMillis(300);
		assertThat(outbox().mails()).isEmpty();
	}

	@Test
	@DisplayName("US5-AC2 다른 회원이 쓰는 이메일의 네이버도 연결되지만 확인되지 않은 이메일이라 점유가 그대로이고 "
		+ "알림 주소로 쓰이지 않는다")
	void connectWithOthersEmailIsUnverified() {
		testUsers.create(12L, "choi_user", PASSWORD, Role.USER);

		MvcTestResult callback = connectCallback(12L, "code-1", SUBJECT, OTHER_EMAIL);
		MvcTestResult completed = complete(12L, connectCookie(callback));

		assertThat(location(callback)).isEqualTo("/settings?socialLink=confirm&provider=naver");
		assertThat(completed).hasStatus(200);
		assertThat(naverRow(SUBJECT)).isEqualTo("12:" + OTHER_EMAIL + ":0");
		assertThat(claimOwner(OTHER_EMAIL)).isEqualTo(OTHER_ID);
		assertThat(adminGet(12L)).bodyJson().extractingPath("$.noticeChannel").isEqualTo("NONE");
	}

	@Test
	@DisplayName("US5-AC3 내가 쓰는 이메일과 같은 네이버를 연결하면 확인된 이메일로 연결된다")
	void connectWithOwnEmailIsVerified() {
		complete(MEMBER_ID, connectCookie(connectCallback(MEMBER_ID, "code-1", SUBJECT, " Kim@Example.com ")));

		assertThat(naverRow(SUBJECT)).isEqualTo(MEMBER_ID + ":" + EMAIL + ":1");
		assertThat(claimOwner(EMAIL)).isEqualTo(MEMBER_ID);
	}

	@Test
	@DisplayName("US5-AC4 다른 회원에 연결된 네이버는 inUse, 관리자 계정은 A010, 읽기 전용 정지 중에는 A406으로 막힌다")
	void connectRestrictions() {
		jdbcTemplate.update("insert into tb_user_social_account (user_id, provider, subject, email, display_name, "
			+ "created_at) values (?, 'NAVER', ?, null, null, now(6))", OTHER_ID, SUBJECT);

		MvcTestResult inUse = connectCallback(MEMBER_ID, "code-1", SUBJECT, NEW_EMAIL);
		MvcTestResult admin = start(ADMIN_ACCOUNT_ID);
		assertThat(suspend(MEMBER_ID, "READ_ONLY", "DAYS_30", REASON)).hasStatus2xxSuccessful();
		MvcTestResult readOnly = start(MEMBER_ID);

		assertThat(location(inUse)).isEqualTo("/settings?socialLink=inUse&provider=naver");
		assertThat(admin).hasStatus(403).bodyJson().extractingPath("$.code").isEqualTo("A010");
		assertThat(readOnly).hasStatus(403).bodyJson().extractingPath("$.code").isEqualTo("A406");
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_user_social_account where user_id = ?",
			Integer.class, MEMBER_ID)).isZero();
	}

	@Test
	@DisplayName("US5-AC5 이메일을 주지 않은 네이버도 계정 관리 탭에서 연결된다")
	void connectWithoutEmail() {
		MvcTestResult callback = connectCallback(MEMBER_ID, "code-1", SUBJECT, null);
		MvcTestResult completed = complete(MEMBER_ID, connectCookie(callback));

		assertThat(completed).hasStatus(200);
		assertThat(jdbcTemplate.queryForObject("select email is null from tb_user_social_account where subject = ?",
			Boolean.class, SUBJECT)).isTrue();
	}

	@Test
	@DisplayName("US5-AC6 비밀번호 없는 네이버 회원의 하나뿐인 연결은 A013으로 해제되지 않고, 비밀번호 회원은 해제되며 "
		+ "해제 뒤 그 네이버로 들어오면 이메일 확인 화면이다")
	void disconnectNaver() {
		long naverOnly = naverMember("naver-subject-0002", NEW_EMAIL);
		complete(MEMBER_ID, connectCookie(connectCallback(MEMBER_ID, "code-1", SUBJECT, EMAIL)));

		MvcTestResult lastMethod = disconnect(naverOnly);
		MvcTestResult removed = disconnect(MEMBER_ID);

		assertThat(lastMethod).hasStatus(409).bodyJson().extractingPath("$.code").isEqualTo("A013");
		assertThat(removed.getResponse().getStatus()).isBetween(200, 204);
		assertThat(claimOwner(EMAIL)).isEqualTo(MEMBER_ID);
		assertThat(location(callback("code-again", SUBJECT, EMAIL, null))).isEqualTo(VERIFY_EMAIL_PATH);
	}

	// ---------- US6 019 아이디·비밀번호 더하기, US7 관리자 표시 ----------

	@Test
	@DisplayName("US6-AC1 네이버로 가입한 회원의 이메일로 019 코드를 맞히면 아이디·비밀번호 더하기 화면(ADD_CREDENTIALS)이다")
	void naverMemberCanAddCredentials() {
		naverMember(SUBJECT, NEW_EMAIL);
		passResendInterval();
		outbox().clear();

		MvcTestResult verified = signupCodeVerified(NEW_EMAIL);

		assertThat(verified).hasStatus(200).bodyJson().extractingPath("$.next").isEqualTo("ADD_CREDENTIALS");
		assertThat(verified).bodyJson().extractingPath("$.providers").asArray().containsExactly("NAVER");
	}

	@Test
	@DisplayName("US6-AC2 점유하지 않은(확인되지 않은) 네이버 연결 이메일로 019 코드를 맞히면 새 가입(ACCOUNT)이다")
	void unverifiedNaverEmailIsNotOwner() {
		complete(MEMBER_ID, connectCookie(connectCallback(MEMBER_ID, "code-1", SUBJECT, NEW_EMAIL)));

		MvcTestResult verified = signupCodeVerified(NEW_EMAIL);

		assertThat(verified).hasStatus(200).bodyJson().extractingPath("$.next").isEqualTo("ACCOUNT");
	}

	@Test
	@DisplayName("US7-AC1 관리자 사용자 응답의 socialProviders에 NAVER가 있다")
	void adminSeesNaver() {
		long userId = naverMember(SUBJECT, NEW_EMAIL);

		assertThat(adminGet(userId)).hasStatus(200).bodyJson().extractingPath("$.socialProviders").asArray()
			.containsExactly("NAVER");
	}

	@Test
	@DisplayName("US7-AC2 접속 이력에 네이버 로그인 성공(그 회원 아이디)과 실패(naver: 식별자 앞 8자)가 남는다")
	void loginHistoryShowsNaver() {
		long userId = naverMember(SUBJECT, NEW_EMAIL);
		String loginId = jdbcTemplate.queryForObject("select login_id from tb_user where id = ?", String.class,
			userId);
		callback("code-again", SUBJECT, NEW_EMAIL, null);
		callback("code-none", "naver-subject-0002", null, null);

		MvcTestResult failures = mvc.get().uri("/api/v1/admin/login-histories?loginId={loginId}",
			"naver:" + "naver-subject-0002".substring(0, 8))
			.header(HttpHeaders.AUTHORIZATION, admin).exchange();

		assertThat(failures).hasStatus(200).bodyJson().extractingPath("$.content[0].success").isEqualTo(false);
		assertThat(jdbcTemplate.queryForList("select concat(login_id, ':', success) from tb_login_history order by id",
			String.class)).containsExactly(loginId + ":1", loginId + ":1", "naver:naver-su:0");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	@DisplayName("T035 가입·연동 흐름의 로그에 이메일·코드·네이버 식별자가 없다")
	void logsCarryNoPersonalData(CapturedOutput output) {
		MvcTestResult verified = verifiedCodeFor(SUBJECT, EMAIL);
		assertThat(mvc.post().uri(LINK_VERIFIED).cookie(linkCookie(verified)).exchange()).hasStatus(200);
		naverMember("naver-subject-0002", NEW_EMAIL);

		assertThat(output.getAll()).doesNotContain(EMAIL).doesNotContain(NEW_EMAIL).doesNotContain(SUBJECT)
			.doesNotContain("naver-subject-0002").doesNotContain(EmailNormalizer.sha256Hex(EMAIL))
			.doesNotContain(EmailNormalizer.sha256Hex(NEW_EMAIL));
	}

	// ---------- 도우미 ----------

	private record Authorized(String state, Cookie cookie) {
	}

	private Authorized authorize() {
		MvcTestResult authorize = mvc.get().uri(NAVER + "/authorize").exchange();
		String state = UriComponentsBuilder.fromUriString(location(authorize)).build().getQueryParams()
			.getFirst("state");
		return new Authorized(state, authorize.getResponse().getCookie("oauth_state"));
	}

	/** 네이버 로그인 콜백까지 마친 응답(302). 이메일은 null일 수 있다(제공 미동의) */
	private MvcTestResult callback(String code, String subject, String email, String next) {
		naver.register(code, subject, email);
		MvcTestResult authorize = next == null ? mvc.get().uri(NAVER + "/authorize").exchange()
			: mvc.get().uri(NAVER + "/authorize?next={next}", next).exchange();
		String state = UriComponentsBuilder.fromUriString(location(authorize)).build().getQueryParams()
			.getFirst("state");
		MvcTestResult callback = mvc.get().uri(NAVER + "/callback?code={code}&state={state}", code, state)
			.cookie(authorize.getResponse().getCookie("oauth_state")).exchange();
		assertThat(callback).hasStatus(302);
		return callback;
	}

	private static Cookie emailCookie(MvcTestResult callback) {
		Cookie cookie = callback.getResponse().getCookie("oauth_email");
		assertThat(cookie).isNotNull();
		return cookie;
	}

	private static Cookie linkCookie(MvcTestResult verified) {
		Cookie cookie = verified.getResponse().getCookie("oauth_link");
		assertThat(cookie).isNotNull();
		return cookie;
	}

	private MvcTestResult requestCode(Cookie email) {
		return mvc.post().uri(EMAIL_CODE).cookie(email).exchange();
	}

	private MvcTestResult verifyCode(Cookie email, String code) {
		return mvc.post().uri(EMAIL_CODE_VERIFY).cookie(email).contentType(MediaType.APPLICATION_JSON)
			.content("{\"code\":\"" + code + "\"}").exchange();
	}

	/**
	 * 그 주소로 온 메일 중 종류까지 맞는 가장 최근 메일을 기다린다. 준비 단계의 관리자 삭제·정지 알림 메일이 먼저 와 있어도
	 * 코드 메일을 집는다 (waitForMail(to)는 종류를 보지 않는다)
	 */
	private OutboxMail waitForMail(String to, AuthMail kind) {
		long deadline = System.currentTimeMillis() + MAIL_WAIT_MILLIS;
		while (System.currentTimeMillis() < deadline) {
			for (OutboxMail mail : outbox().mails()) {
				if (mail.to().equals(to) && mail.mail() == kind) {
					return mail;
				}
			}
			pauseMillis(20);
		}
		throw new AssertionError(kind + " 메일이 오지 않았습니다");
	}

	/** 콜백 → 코드 받기 → 맞는 코드 확인까지 한 응답 */
	private MvcTestResult verifiedCodeFor(String subject, String email) {
		Cookie pending = emailCookie(callback("code-" + subject, subject, email, null));
		assertThat(requestCode(pending)).hasStatus(202);
		return verifyCode(pending, waitForMail(email, AuthMail.SOCIAL_EMAIL_CODE).code());
	}

	/** 코드를 맞혀 받은 가입 대기 쿠키 */
	private Cookie verifiedSignupCookie(String subject, String email) {
		MvcTestResult verified = verifiedCodeFor(subject, email);
		assertThat(verified).hasStatus(200).bodyJson().extractingPath("$.next").isEqualTo("SIGN_UP");
		return verified.getResponse().getCookie("oauth_signup");
	}

	private MvcTestResult signUp(Cookie signup, String nickname) {
		return mvc.post().uri(SIGN_UP).cookie(signup).contentType(MediaType.APPLICATION_JSON)
			.content("{\"nickname\":\"" + nickname + "\",\"agreements\":[{\"type\":\"SERVICE\",\"version\":\"draft\"},"
				+ "{\"type\":\"PRIVACY\",\"version\":\"draft\"}]}")
			.exchange();
	}

	/** 네이버로 가입한 회원(비밀번호 없음). 회원 ID */
	private long naverMember(String subject, String email) {
		MvcTestResult signedUp = signUp(verifiedSignupCookie(subject, email), "네이버회원");
		assertThat(signedUp).hasStatus(200);
		return meId(signedUp);
	}

	/** 회원 이메일과 점유가 있는 계정 (역할을 고른다) */
	private void ownedMember(long id, String loginId, Role role, String email) {
		testUsers.create(id, loginId, PASSWORD, role);
		jdbcTemplate.update("insert into tb_user_email (user_id, email, verified_at, created_at, updated_at) "
			+ "values (?, ?, now(6), now(6), now(6))", id, email);
		jdbcTemplate.update("insert into tb_email_claim (email_hash, user_id, created_at) values (?, ?, now(6))",
			EmailNormalizer.sha256Hex(email), id);
	}

	/** 019 가입 코드 받기 → 확인 응답 */
	private MvcTestResult signupCodeVerified(String email) {
		assertThat(mvc.post().uri(EMAIL_SIGNUP_CODES).contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"" + email + "\"}").exchange()).hasStatus(202);
		String code = waitForMail(email, AuthMail.SIGNUP_CODE).code();
		return mvc.post().uri(EMAIL_SIGNUP_CODES + "/verify").contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"" + email + "\",\"code\":\"" + code + "\"}").exchange();
	}

	private MvcTestResult start(long userId) {
		return mvc.post().uri(ACCOUNTS + "/naver/link").header(HttpHeaders.AUTHORIZATION, member(userId)).exchange();
	}

	private MvcTestResult complete(long userId, Cookie pending) {
		return mvc.post().uri(ACCOUNTS + "/naver/complete").header(HttpHeaders.AUTHORIZATION, member(userId))
			.cookie(pending).exchange();
	}

	private MvcTestResult disconnect(long userId) {
		return mvc.delete().uri(ACCOUNTS + "/naver").header(HttpHeaders.AUTHORIZATION, member(userId)).exchange();
	}

	/** 계정 관리 탭에서 연결 시작 → authorize?mode=link → 네이버 → 콜백 */
	private MvcTestResult connectCallback(long userId, String code, String subject, String email) {
		MvcTestResult started = start(userId);
		assertThat(started).hasStatus(200);
		Cookie stateCookie = started.getResponse().getCookie("oauth_state");
		naver.register(code, subject, email);
		MvcTestResult authorize = mvc.get().uri(NAVER + "/authorize?mode=link").cookie(stateCookie).exchange();
		String state = UriComponentsBuilder.fromUriString(location(authorize)).build().getQueryParams()
			.getFirst("state");
		MvcTestResult callback = mvc.get().uri(NAVER + "/callback?code={code}&state={state}", code, state)
			.cookie(stateCookie).exchange();
		assertThat(callback).hasStatus(302);
		return callback;
	}

	private static Cookie connectCookie(MvcTestResult callback) {
		Cookie cookie = callback.getResponse().getCookie("oauth_connect");
		assertThat(cookie).isNotNull();
		return cookie;
	}

	/** 다시 받기 간격(60초)만 지나게 한다 */
	private void passResendInterval() {
		jdbcTemplate.update("update tb_email_verification set created_at = date_sub(created_at, interval 61 second)");
	}

	private long meId(MvcTestResult tokens) {
		MvcTestResult me = mvc.get().uri("/api/v1/users/me")
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + JsonPath.read(body(tokens), "$.accessToken")).exchange();
		Number id = JsonPath.read(body(me), "$.id");
		return id.longValue();
	}

	/** 콜백이 심은 리프레시 쿠키로 받은 토큰의 회원 */
	private long refreshedUserId(MvcTestResult callback) {
		return meId(mvc.post().uri(REFRESH).cookie(callback.getResponse().getCookie("refresh_token")).exchange());
	}

	private String naverRow(String subject) {
		return jdbcTemplate.queryForObject("select concat(user_id, ':', coalesce(email, ''), ':', email_verified) "
			+ "from tb_user_social_account where provider = 'NAVER' and subject = ?", String.class, subject);
	}

	private Long claimOwner(String email) {
		List<Long> owners = jdbcTemplate.queryForList("select user_id from tb_email_claim where email_hash = ?",
			Long.class, EmailNormalizer.sha256Hex(EmailNormalizer.normalize(email)));
		return owners.isEmpty() ? null : owners.getFirst();
	}

	private Integer naverLinkCount() {
		return count("select count(*) from tb_user_social_account where provider = 'NAVER'");
	}
}
