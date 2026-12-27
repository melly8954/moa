package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.jayway.jsonpath.JsonPath;
import com.moa.api.service.actionhistory.AdminActionHistoryService;
import com.moa.common.mail.FakeAuthMailSender;
import com.moa.common.mail.FakeAuthMailSender.OutboxMail;
import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.CodeSeed;
import com.moa.support.DatabaseCleaner;
import com.moa.support.FakeOAuthProviderClient;
import com.moa.support.ForbiddenWordSeed;
import com.moa.support.MenuSeed;
import com.moa.support.PartyFixtures;
import com.moa.support.TestUsers;

/**
 * 금칙어 관리. 스펙 specs/025-forbidden-words의 수용 시나리오다.
 * 맞추기 규칙의 세부(US4-AC3~AC7, 가리기 범위)는 ForbiddenWordMatcherTest, 처음 목록은 ForbiddenWordSeedTest가 본다.
 * 화면 안내(US5-AC8 등)는 프론트 dom 테스트가 본다.
 */
@SuppressWarnings("checkstyle:MultipleStringLiterals")
class ForbiddenWordAcceptanceTest extends AcceptanceTest {

	private static final String WORDS = "/api/v1/admin/forbidden-words";
	private static final String HISTORIES = "/api/v1/admin/action-histories";
	private static final String PROFILE = "/api/v1/users/me/profile";
	private static final String NICKNAME = "/api/v1/users/me/nickname";
	private static final String PARTIES = "/api/v1/parties";
	private static final long MEMBER_ID = 10L;
	private static final long OTHER_ID = 11L;
	private static final long HOST_ID = 20L;
	private static final long PARTY_MEMBER_ID = 21L;
	private static final long OPERATOR_ID = 30L;
	private static final String BLOCKED = "사용할 수 없는 말이 있습니다.";
	private static final String AGREEMENTS = "\"agreements\":[{\"type\":\"SERVICE\",\"version\":\"draft\"},"
		+ "{\"type\":\"PRIVACY\",\"version\":\"draft\"}]}";
	private static final long MAIL_WAIT_MILLIS = 5_000;

	@Autowired
	private TestUsers testUsers;

	@Autowired
	private CodeSeed codeSeed;

	@Autowired
	private DatabaseCleaner databaseCleaner;

	@Autowired
	private MenuSeed menuSeed;

	@Autowired
	private ForbiddenWordSeed forbiddenWordSeed;

	@Autowired
	private PartyFixtures partyFixtures;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private AdminActionHistoryService adminActionHistoryService;

	@Autowired
	private TransactionTemplate transactionTemplate;

	@Autowired
	private FakeAuthMailSender mailSender;

	@Autowired
	private FakeOAuthProviderClient provider;

	private String admin;
	private String member;

	@BeforeEach
	void setUp() {
		// 앞서 돈 테스트의 계정·역할이 남으면(같은 ID 30이 최고 관리자 등) 권한 단언이 틀어진다
		databaseCleaner.clean();
		codeSeed.restore();
		menuSeed.restore();
		forbiddenWordSeed.restore();
		mailSender.clear();
		testUsers.create(1L, "system", null, Role.USER);
		admin = superAdmin();
		testUsers.create(MEMBER_ID, "moa_kim", null, Role.USER);
		profileRow(MEMBER_ID, "moa_kim", "0421");
		member = bearer(MEMBER_ID, "USER");
	}

	// ---------- US1 막기 욕설이 들어간 글은 저장되지 않는다 ----------

	@Test
	@DisplayName("US1-AC1 소개에 막기 욕설이 있으면 V001(칸 bio, 금칙어 문구)이고 소개는 저장되지 않는다")
	void blockBio() {
		MvcTestResult result = saveBio(member, "오늘 시발 짜증");

		assertFieldErrors(result, "bio");
		assertThat(result).bodyJson().extractingPath("$.errors[0].message").isEqualTo(BLOCKED);
		assertThat(body(result)).doesNotContain("시발");
		assertThat(bioOf(MEMBER_ID)).isNull();
	}

	@Test
	@DisplayName("US1-AC2 파티 제목·설명에 막기 욕설이 있으면 걸린 칸을 모두 알리고 파티는 만들어지거나 바뀌지 않는다")
	void blockParty() {
		partyFixtures.member(HOST_ID);

		assertFieldErrors(createParty(HOST_ID, "시발 파티", "소개"), "title");
		assertFieldErrors(createParty(HOST_ID, "시발 파티", "시 발"), "title", "description");
		assertThat(count("select count(*) from tb_party")).isZero();

		long partyId = partyFixtures.openParty(HOST_ID, 4);
		assertFieldErrors(modifyParty(HOST_ID, partyId, "괜찮은 제목", "시.발"), "description");
		assertThat(text("select description from tb_party where id = ?", partyId)).doesNotContain("발");
	}

	@Test
	@DisplayName("US1-AC3 채팅에 막기 욕설을 보내면 V001(칸 content)이고 메시지는 저장되지 않는다")
	void blockChat() {
		long partyId = partyFixtures.openParty(HOST_ID, 4);
		partyFixtures.addMember(partyId, PARTY_MEMBER_ID);
		int before = count("select count(*) from tb_party_message");

		assertFieldErrors(send(PARTY_MEMBER_ID, partyId, "시발"), "content");

		assertThat(count("select count(*) from tb_party_message")).isEqualTo(before);
	}

	@Test
	@DisplayName("US1-AC4 이메일 가입·소셜 가입·닉네임 바꾸기에서 막기 욕설이 든 닉네임은 V001(칸 nickname)이고 가입되거나 바뀌지 않는다")
	void blockNickname() {
		int users = count("select count(*) from tb_user");
		assertThat(requestCode("kim@example.com")).hasStatus(202);
		MvcTestResult verified = mvc.post().uri("/api/v1/auth/sign-up/email-codes/verify")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"kim@example.com\",\"code\":\"" + waitForMail("kim@example.com").code() + "\"}")
			.exchange();
		assertThat(verified).hasStatus(200);

		assertFieldErrors(
			mvc.post().uri("/api/v1/auth/sign-up").cookie(verified.getResponse().getCookie("email_signup"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"loginId\":\"kim_user\",\"password\":\"moa12345\",\"nickname\":\"시발놈\"," + AGREEMENTS)
				.exchange(),
			"nickname");

		provider.register("code-1", "google-sub-0001", "lee@example.com", true, "Lee Google");
		MvcTestResult authorized = mvc.get().uri("/api/v1/auth/oauth/google/authorize").exchange();
		String state = UriComponentsBuilder.fromUriString(authorized.getResponse().getHeader(HttpHeaders.LOCATION))
			.build()
			.getQueryParams().getFirst("state");
		MvcTestResult callback = mvc.get().uri("/api/v1/auth/oauth/google/callback?code=code-1&state={state}", state)
			.cookie(authorized.getResponse().getCookie("oauth_state")).exchange();
		assertFieldErrors(mvc.post().uri("/api/v1/auth/oauth/sign-up")
			.cookie(callback.getResponse().getCookie("oauth_signup")).contentType(MediaType.APPLICATION_JSON)
			.content("{\"nickname\":\"시발놈\"," + AGREEMENTS).exchange(), "nickname");
		assertThat(count("select count(*) from tb_user")).isEqualTo(users);

		assertFieldErrors(changeNickname(member, "시발놈"), "nickname");
		assertThat(text("select name from tb_user where id = ?", MEMBER_ID)).isEqualTo("moa_kim");
	}

	@Test
	@DisplayName("US1-AC5 띄어쓰기·특수문자·숫자를 끼우거나 대소문자를 바꿔도 막힌다")
	void blockBypass() {
		for (String bio : List.of("시 발", "시.발", "시1발", "FUCK you")) {
			assertFieldErrors(saveBio(member, bio), "bio");
		}
	}

	@Test
	@DisplayName("US1-AC6 형식에 맞지 않고 욕설도 든 닉네임은 형식 안내(2~12자)가 나온다")
	void formatFirst() {
		MvcTestResult result = changeNickname(member, "가나다라마바사아자차카시발");

		assertFieldErrors(result, "nickname");
		assertThat(result).bodyJson().extractingPath("$.errors[0].message").asString().contains("2~12자");
	}

	// ---------- US2 가리기 욕설은 그 부분만 가려 저장된다 ----------

	@Test
	@DisplayName("US2-AC1 채팅의 가리기 욕설은 가려 저장되고 응답(전달하는 메시지)도 가린 글이다")
	void maskChat() {
		long partyId = partyFixtures.openParty(HOST_ID, 4);
		partyFixtures.addMember(partyId, PARTY_MEMBER_ID);

		MvcTestResult sent = send(PARTY_MEMBER_ID, partyId, "이거 존나 어렵네");

		assertThat(sent).hasStatus(201);
		assertThat(sent).bodyJson().extractingPath("$.content").isEqualTo("이거 ** 어렵네");
		assertThat(text("select content from tb_party_message where party_id = ? and type = 'CHAT'", partyId))
			.isEqualTo("이거 ** 어렵네");
	}

	@Test
	@DisplayName("US2-AC2 소개의 가리기 욕설은 사이에 끼운 띄어쓰기까지 가려 저장된다")
	void maskBio() {
		assertThat(saveBio(member, "존 나 좋아")).hasStatus(200);

		assertThat(bioOf(MEMBER_ID)).isEqualTo("*** 좋아");
	}

	@Test
	@DisplayName("US2-AC3 파티 제목·설명의 가리기 욕설은 가려 저장되고 원래 글은 남지 않는다")
	void maskParty() {
		partyFixtures.member(HOST_ID);

		MvcTestResult created = createParty(HOST_ID, "존나 재밌는 파티", "졸라 빡겜");

		assertThat(created).hasStatus(201);
		int partyId = JsonPath.read(body(created), "$.id");
		assertThat(text("select title from tb_party where id = ?", partyId)).isEqualTo("** 재밌는 파티");
		assertThat(text("select description from tb_party where id = ?", partyId)).isEqualTo("** 빡겜");
	}

	@Test
	@DisplayName("US2-AC4 닉네임은 가리기 욕설도 가리지 않고 막는다")
	void maskWordBlocksNickname() {
		assertFieldErrors(changeNickname(member, "존나좋아"), "nickname");
	}

	@Test
	@DisplayName("US2-AC5 막기와 가리기 욕설이 한 글에 함께 있으면 막힌다")
	void blockWinsOverMask() {
		assertFieldErrors(saveBio(member, "존나 시발"), "bio");
		assertThat(bioOf(MEMBER_ID)).isNull();
	}

	// ---------- US3 예약어는 닉네임에서만 막는다 ----------

	@Test
	@DisplayName("US3-AC1 처음 목록의 예약어 9개가 막기로 보인다")
	void seedReservedWords() {
		MvcTestResult result = get(admin, WORDS + "?type=RESERVED&size=100");

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.content[*].keyword").asArray()
			.containsExactlyInAnyOrder("admin", "administrator", "root", "system", "moa", "운영자", "관리자", "운영팀", "관리팀");
		assertThat(result).bodyJson().extractingPath("$.content[*].action").asArray().containsOnly("BLOCK");
	}

	@Test
	@DisplayName("US3-AC2 예약어 닉네임은 대소문자와 상관없이 막힌다")
	void reservedNickname() {
		for (String nickname : List.of("admin", "ADMIN", "Admin")) {
			assertFieldErrors(changeNickname(member, nickname), "nickname");
		}
	}

	@Test
	@DisplayName("US3-AC3 예약어가 든 닉네임(admin_kim)이나 소개·채팅의 예약어는 막히지 않는다")
	void reservedOnlyWholeNickname() {
		long partyId = partyFixtures.openParty(HOST_ID, 4);

		assertThat(changeNickname(member, "admin_kim")).hasStatus(200);
		assertThat(saveBio(member, "admin")).hasStatus(200);
		assertThat(send(HOST_ID, partyId, "admin")).hasStatus(201);
	}

	@Test
	@DisplayName("US3-AC4 관리자가 더한 예약어는 바로 막히고, 지운 예약어는 쓸 수 있다")
	void reservedAddedAndRemoved() {
		assertThat(createWord("모아봇", "RESERVED", "BLOCK")).hasStatus(201);
		assertFieldErrors(changeNickname(member, "모아봇"), "nickname");

		assertThat(delete(admin, WORDS + "/" + wordId("moa"))).hasStatus(204);
		assertThat(changeNickname(member, "moa")).hasStatus(200);
	}

	@Test
	@DisplayName("US3-AC5 관리자가 회원 이름을 예약어나 욕설로 바꾸면 V001(칸 name)이다")
	void adminRename() {
		for (String name : List.of("운영자", "시발놈")) {
			MvcTestResult result = mvc.put().uri("/api/v1/admin/users/" + MEMBER_ID)
				.header(HttpHeaders.AUTHORIZATION, admin).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"" + name + "\"}").exchange();

			assertFieldErrors(result, "name");
		}
		assertThat(text("select name from tb_user where id = ?", MEMBER_ID)).isEqualTo("moa_kim");
	}

	// ---------- US4 잘못 걸리는 말은 예외 단어로 통과시킨다 ----------

	@Test
	@DisplayName("US4-AC1 예외 단어(시발점) 안의 욕설은 통과한다")
	void exceptionPasses() {
		assertThat(saveBio(member, "여기가 시발점이다")).hasStatus(200);
		assertThat(bioOf(MEMBER_ID)).isEqualTo("여기가 시발점이다");
	}

	@Test
	@DisplayName("US4-AC2 예외 단어 밖의 욕설은 걸린다")
	void outsideExceptionBlocks() {
		assertFieldErrors(saveBio(member, "시발점에서 시발"), "bio");
	}

	// ---------- US5 관리자가 금칙어 목록을 관리한다 ----------

	@Test
	@DisplayName("US5-AC1 목록은 키워드·종류·처리 방식·바꾼 시각을 바꾼 시각 최신 순으로 보이고 글자·종류·처리 방식으로 거른다")
	void listAndFilter() {
		assertThat(createWord("새욕설", "PROFANITY", "MASK")).hasStatus(201);

		MvcTestResult all = get(admin, WORDS);
		assertThat(all).hasStatus(200);
		assertThat(all).bodyJson().extractingPath("$.content[0].keyword").isEqualTo("새욕설");
		assertThat(all).bodyJson().extractingPath("$.content[0].type").isEqualTo("PROFANITY");
		assertThat(all).bodyJson().extractingPath("$.content[0].action").isEqualTo("MASK");
		assertThat(all).bodyJson().extractingPath("$.content[0].updatedAt").isNotNull();
		assertThat(all).bodyJson().extractingPath("$.totalElements").isEqualTo(85);

		assertThat(get(admin, WORDS + "?keyword=ASS&size=100")).bodyJson().extractingPath("$.content[*].keyword")
			.asArray().contains("ass", "dumbass", "jackass", "assist").doesNotContain("시발");
		assertThat(get(admin, WORDS + "?type=EXCEPTION&size=100")).bodyJson().extractingPath("$.totalElements")
			.isEqualTo(19);
		assertThat(get(admin, WORDS + "?type=PROFANITY&action=MASK&size=100")).bodyJson()
			.extractingPath("$.totalElements").isEqualTo(13);
	}

	@Test
	@DisplayName("US5-AC2 관리자가 더한 막기 욕설은 목록에 나오고 바로 막힌다")
	void addedWordBlocksImmediately() {
		jdbcTemplate.update("delete from tb_forbidden_word where keyword = '개새끼'");
		forbiddenWordSeed.reload();
		assertThat(saveBio(member, "개새끼")).hasStatus(200);

		assertThat(createWord("개새끼", "PROFANITY", "BLOCK")).hasStatus(201);

		assertThat(get(admin, WORDS + "?keyword=개새끼")).bodyJson().extractingPath("$.content[*].keyword").asArray()
			.containsExactly("개새끼");
		assertFieldErrors(saveBio(member, "이 개새끼"), "bio");
	}

	@Test
	@DisplayName("US5-AC3 처리 방식을 가리기로 바꾸면 그 뒤 글은 가려지고, 이미 저장된 글은 바뀌지 않는다")
	void changeToMask() {
		testUsers.create(OTHER_ID, "moa_lee", null, Role.USER);
		profileRow(OTHER_ID, "moa_lee", "0001");
		assertThat(saveBio(bearer(OTHER_ID, "USER"), "좋은 하루")).hasStatus(200);
		MvcTestResult created = createWord("하루", "PROFANITY", "BLOCK");
		int id = JsonPath.read(body(created), "$.id");
		assertFieldErrors(saveBio(member, "하루 종일"), "bio");

		assertThat(put(admin, WORDS + "/" + id, "{\"keyword\":\"하루\",\"type\":\"PROFANITY\",\"action\":\"MASK\"}"))
			.hasStatus(200);

		assertThat(saveBio(member, "하루 종일")).hasStatus(200);
		assertThat(bioOf(MEMBER_ID)).isEqualTo("** 종일");
		assertThat(bioOf(OTHER_ID)).isEqualTo("좋은 하루");
	}

	@Test
	@DisplayName("US5-AC4 지운 욕설은 목록에서 빠지고 그 말을 쓸 수 있다")
	void deletedWordPasses() {
		assertThat(delete(admin, WORDS + "/" + wordId("시발"))).hasStatus(204);

		assertThat(get(admin, WORDS + "?keyword=시발")).bodyJson().extractingPath("$.content[*].keyword").asArray()
			.doesNotContain("시발");
		assertThat(saveBio(member, "시발")).hasStatus(200);
	}

	@Test
	// 2026-12-27: 스펙이 바뀌어 고침 (B601 → B901, 길드 B601과 겹침, contracts/forbidden-words-api.md, 원칙 V)
	@DisplayName("US5-AC5 맞췄을 때 같은 키워드는 B901, 글자가 없는 키워드는 V001(keyword), 숫자만 있는 키워드는 등록된다")
	void duplicateAndEmptyKeywords() {
		for (String keyword : List.of("시발", "시 발", "시.발")) {
			assertThat(createWord(keyword, "PROFANITY", "BLOCK")).hasStatus(409).bodyJson().extractingPath("$.code")
				.isEqualTo("B901");
		}
		assertThat(createWord("ADMIN", "RESERVED", "BLOCK")).hasStatus(409);
		for (String keyword : List.of("!!", "- -")) {
			assertFieldErrors(createWord(keyword, "PROFANITY", "BLOCK"), "keyword");
		}
		assertThat(createWord("18", "PROFANITY", "BLOCK")).hasStatus(201);
	}

	@Test
	@DisplayName("US5-AC6 예약어는 막기만 되고, 예외 단어는 처리 방식이 없으며, 욕설은 처리 방식이 있어야 한다")
	void actionRules() {
		assertFieldErrors(createWord("모아봇", "RESERVED", "MASK"), "action");
		assertFieldErrors(createWord("모아봇", "RESERVED", null), "action");
		assertFieldErrors(createWord("시발역사", "EXCEPTION", "BLOCK"), "action");
		assertFieldErrors(createWord("새욕설", "PROFANITY", null), "action");
		assertThat(createWord("시발역사", "EXCEPTION", null)).hasStatus(201);
	}

	@Test
	// 2026-12-27: 스펙이 바뀌어 고침 (spec US5-AC7, 001 FR-002 흐리게 보임, 원칙 V)
	@DisplayName("US5-AC7 금칙어 관리 권한이 없는 운영자에게는 메뉴가 흐리게 보이고(accessible=false) API는 403 A005다")
	void operatorWithoutPermission() {
		String operator = operator(OPERATOR_ID, "operator", "USER_MANAGE");

		MvcTestResult menus = get(operator, "/api/v1/menus/me");
		assertThat(menus).bodyJson().extractingPath("$..name").asArray().contains("금칙어 관리");
		assertThat(menus).bodyJson().extractingPath("$..[?(@.accessible == true)].name").asArray()
			.doesNotContain("금칙어 관리");
		for (MvcTestResult result : List.of(get(operator, WORDS), get(operator, WORDS + "/download"),
			post(operator, WORDS, "{\"keyword\":\"새욕설\",\"type\":\"PROFANITY\",\"action\":\"BLOCK\"}"),
			post(operator, WORDS + "/bulk", "{\"text\":\"새욕설\",\"type\":\"PROFANITY\",\"action\":\"BLOCK\"}"))) {
			assertThat(result).hasStatus(403).bodyJson().extractingPath("$.code").isEqualTo("A005");
		}
	}

	// ---------- US6 여러 줄을 한 번에 등록하고 목록을 내려받는다 ----------

	@Test
	@DisplayName("US6-AC1 일괄 등록은 이미 있는 키워드와 같은 글 안에서 겹친 줄을 건너뛰고 빈 줄은 세지 않는다")
	void bulkCreate() {
		jdbcTemplate.update("delete from tb_forbidden_word where keyword = '존나'");
		forbiddenWordSeed.reload();

		MvcTestResult result = bulk("시발\\n존나\\n\\n존 나\\n미친", "PROFANITY", "MASK");

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.createdCount").isEqualTo(2);
		assertThat(result).bodyJson().extractingPath("$.skippedCount").isEqualTo(2);
		assertThat(jdbcTemplate.queryForList("select keyword from tb_forbidden_word where keyword in ('존나', '미친') "
			+ "and type = 'PROFANITY' and action = 'MASK'", String.class)).containsExactlyInAnyOrder("존나", "미친");
		assertThat(saveBio(member, "미친 실력")).hasStatus(200);
		assertThat(bioOf(MEMBER_ID)).isEqualTo("** 실력");
	}

	@Test
	@DisplayName("US6-AC2 500줄을 넘으면 V001(text)이고 아무것도 등록되지 않는다")
	void bulkLimit() {
		int before = count("select count(*) from tb_forbidden_word");
		String lines = IntStream.rangeClosed(1, 501).mapToObj(i -> "새말" + i + "가").collect(Collectors.joining("\\n"));

		assertFieldErrors(bulk(lines, "PROFANITY", "BLOCK"), "text");

		assertThat(count("select count(*) from tb_forbidden_word")).isEqualTo(before);
	}

	@Test
	@DisplayName("US6-AC3 내려받기는 조건에 맞는 키워드를 바꾼 시각 최신 순으로 한 줄에 하나씩 쓴 UTF-8 txt다")
	void download() {
		assertThat(createWord("새예외", "EXCEPTION", null)).hasStatus(201);

		MvcTestResult result = get(admin, WORDS + "/download?type=EXCEPTION");

		assertThat(result).hasStatus(200);
		assertThat(result.getResponse().getContentType()).startsWith("text/plain").containsIgnoringCase("utf-8");
		assertThat(result.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION)).startsWith("attachment")
			.contains("forbidden-words-").endsWith(".txt\"");
		List<String> lines = body(result).lines().toList();
		assertThat(lines).hasSize(20).startsWith("새예외").contains("시발점", "assist").doesNotContain("시발", "admin");
		assertThat(body(result)).endsWith("\n").doesNotContain("EXCEPTION");
	}

	// ---------- US7 금칙어 작업은 작업 이력에 남는다 ----------

	@Test
	@DisplayName("US7-AC1 금칙어 추가·수정·삭제는 대상 계정 없이 키워드·종류·처리 방식(수정은 바뀌기 전 값)과 함께 1건씩 남는다")
	void historyForCrud() {
		int id = JsonPath.read(body(createWord("새욕설", "PROFANITY", "BLOCK")), "$.id");
		assertThat(put(admin, WORDS + "/" + id, "{\"keyword\":\"새욕설\",\"type\":\"PROFANITY\",\"action\":\"MASK\"}"))
			.hasStatus(200);
		assertThat(put(admin, WORDS + "/" + id, "{\"keyword\":\"새욕설\",\"type\":\"PROFANITY\",\"action\":\"MASK\"}"))
			.hasStatus(200);
		assertThat(delete(admin, WORDS + "/" + id)).hasStatus(204);

		MvcTestResult histories = get(admin, HISTORIES);

		assertThat(histories).bodyJson().extractingPath("$.content[*].actionType").asArray()
			.containsExactly("FORBIDDEN_WORD_DELETE", "FORBIDDEN_WORD_UPDATE", "FORBIDDEN_WORD_CREATE");
		assertThat(histories).bodyJson().extractingPath("$.content[*].target").asArray().containsOnlyNulls();
		assertThat(histories).bodyJson().extractingPath("$.content[*].actor.loginId").asArray().containsOnly("admin");
		assertThat(histories).bodyJson().extractingPath("$.content[2].forbiddenWord.keyword").isEqualTo("새욕설");
		assertThat(histories).bodyJson().extractingPath("$.content[2].forbiddenWord.action").isEqualTo("BLOCK");
		assertThat(histories).bodyJson().extractingPath("$.content[1].forbiddenWord.action").isEqualTo("MASK");
		assertThat(histories).bodyJson().extractingPath("$.content[1].forbiddenWord.previousAction")
			.isEqualTo("BLOCK");
		assertThat(histories).bodyJson().extractingPath("$.content[1].forbiddenWord.previousKeyword")
			.isEqualTo("새욕설");
		assertThat(histories).bodyJson().extractingPath("$.content[0].forbiddenWord.type").isEqualTo("PROFANITY");
	}

	@Test
	@DisplayName("US7-AC2 일괄 등록은 종류·처리 방식과 등록 수·건너뛴 수가 든 1건이 남고, 하나도 등록하지 않았어도 남는다")
	void historyForBulk() {
		assertThat(bulk("새말하나\\n새말둘\\n시발", "PROFANITY", "BLOCK")).hasStatus(200);
		assertThat(bulk("시발", "PROFANITY", "BLOCK")).hasStatus(200);

		MvcTestResult histories = get(admin, HISTORIES + "?actionType=FORBIDDEN_WORD_BULK_CREATE");

		assertThat(histories).bodyJson().extractingPath("$.totalElements").isEqualTo(2);
		assertThat(histories).bodyJson().extractingPath("$.content[1].forbiddenWord.keyword").isNull();
		assertThat(histories).bodyJson().extractingPath("$.content[1].forbiddenWord.type").isEqualTo("PROFANITY");
		assertThat(histories).bodyJson().extractingPath("$.content[1].forbiddenWord.action").isEqualTo("BLOCK");
		assertThat(histories).bodyJson().extractingPath("$.content[1].forbiddenWord.bulkCreatedCount").isEqualTo(2);
		assertThat(histories).bodyJson().extractingPath("$.content[1].forbiddenWord.bulkSkippedCount").isEqualTo(1);
		assertThat(histories).bodyJson().extractingPath("$.content[0].forbiddenWord.bulkCreatedCount").isEqualTo(0);
	}

	@Test
	@DisplayName("US7-AC3 막힌 요청(겹치는 키워드, 권한 없음, 줄 수 초과)은 작업 이력을 남기지 않는다")
	void noHistoryForFailures() {
		String operator = operator(OPERATOR_ID, "operator");
		String lines = IntStream.rangeClosed(1, 501).mapToObj(i -> "새말" + i + "가").collect(Collectors.joining("\\n"));

		assertThat(createWord("시발", "PROFANITY", "BLOCK")).hasStatus(409);
		assertThat(post(operator, WORDS,
			"{\"keyword\":\"새욕설\",\"type\":\"PROFANITY\",\"action\":\"BLOCK\"}")).hasStatus(403);
		assertThat(bulk(lines, "PROFANITY", "BLOCK")).hasStatus(400);

		assertThat(count("select count(*) from tb_admin_action_history")).isZero();
	}

	@Test
	@DisplayName("US7-AC4 마이그레이션으로 넣은 처음 목록은 작업 이력이 없다. 대상 없는 행은 대상 아이디로 거르면 안 나오고 파기 때 작업자 아이디만 지운다")
	void seedHasNoHistoryAndTargetlessRows() {
		assertThat(count("select count(*) from tb_forbidden_word")).isEqualTo(84);
		assertThat(count("select count(*) from tb_admin_action_history")).isZero();

		assertThat(createWord("새욕설", "PROFANITY", "BLOCK")).hasStatus(201);

		assertThat(get(admin, HISTORIES + "?targetLoginId=admin")).bodyJson().extractingPath("$.totalElements")
			.isEqualTo(0);
		transactionTemplate.executeWithoutResult(status -> adminActionHistoryService.eraseAccount(2L));
		assertThat(text("select forbidden_word from tb_admin_action_history")).isEqualTo("새욕설");
		assertThat(text("select actor_login_id from tb_admin_action_history")).isNull();
		assertThat(text("select target_user_id from tb_admin_action_history")).isNull();
	}

	@AfterEach
	void resetProvider() {
		provider.reset();
	}

	// ---------- 도우미 ----------

	private MvcTestResult requestCode(String email) {
		return mvc.post().uri("/api/v1/auth/sign-up/email-codes").contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"" + email + "\"}").exchange();
	}

	private OutboxMail waitForMail(String to) {
		long deadline = System.currentTimeMillis() + MAIL_WAIT_MILLIS;
		while (System.currentTimeMillis() < deadline) {
			for (OutboxMail mail : mailSender.mails()) {
				if (mail.to().equals(to)) {
					return mail;
				}
			}
			try {
				Thread.sleep(50);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				throw new AssertionError(e);
			}
		}
		throw new AssertionError("메일이 오지 않았습니다");
	}

	private MvcTestResult get(String bearer, String uri) {
		return mvc.get().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer).exchange();
	}

	private MvcTestResult post(String bearer, String uri, String json) {
		return mvc.post().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer).contentType(MediaType.APPLICATION_JSON)
			.content(json).exchange();
	}

	private MvcTestResult put(String bearer, String uri, String json) {
		return mvc.put().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer).contentType(MediaType.APPLICATION_JSON)
			.content(json).exchange();
	}

	private MvcTestResult delete(String bearer, String uri) {
		return mvc.delete().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer).exchange();
	}

	private MvcTestResult createWord(String keyword, String type, String action) {
		return post(admin, WORDS, "{\"keyword\":\"" + keyword + "\",\"type\":\"" + type + "\",\"action\":"
			+ (action == null ? "null" : "\"" + action + "\"") + "}");
	}

	private MvcTestResult bulk(String text, String type, String action) {
		return post(admin, WORDS + "/bulk",
			"{\"text\":\"" + text + "\",\"type\":\"" + type + "\",\"action\":\"" + action + "\"}");
	}

	private long wordId(String keyword) {
		return jdbcTemplate.queryForObject("select id from tb_forbidden_word where keyword = ?", Long.class, keyword);
	}

	private MvcTestResult saveBio(String bearer, String bio) {
		return put(bearer, PROFILE, "{\"avatar\":null,\"bio\":\"" + bio + "\",\"birthYear\":null,\"gender\":null,"
			+ "\"ageGenderPublic\":false,\"discordTag\":null,\"discordVisibility\":null,\"playTimes\":[]}");
	}

	private MvcTestResult changeNickname(String bearer, String nickname) {
		return put(bearer, NICKNAME, "{\"nickname\":\"" + nickname + "\"}");
	}

	private MvcTestResult createParty(long userId, String title, String description) {
		return post(bearer(userId, Role.USER.name()), PARTIES, "{\"gameCode\":\"LOL\",\"title\":\"" + title
			+ "\",\"description\":\"" + description + "\",\"capacity\":4,\"joinPolicy\":\"OPEN\"}");
	}

	private MvcTestResult modifyParty(long userId, long partyId, String title, String description) {
		return put(bearer(userId, Role.USER.name()), PARTIES + "/" + partyId, "{\"gameCode\":\"LOL\",\"title\":\""
			+ title + "\",\"description\":\"" + description + "\",\"capacity\":4}");
	}

	private MvcTestResult send(long userId, long partyId, String content) {
		return post(bearer(userId, Role.USER.name()), PARTIES + "/" + partyId + "/messages",
			"{\"content\":\"" + content + "\"}");
	}

	private void profileRow(long userId, String nicknameKey, String tag) {
		jdbcTemplate.update("insert into tb_user_profile (user_id, nickname_key, nickname_tag, created_at, updated_at) "
			+ "values (?, ?, ?, now(6), now(6))", userId, nicknameKey, tag);
	}

	private String bioOf(long userId) {
		List<String> bios = jdbcTemplate.queryForList("select bio from tb_user_profile where user_id = ?", String.class,
			userId);
		return bios.isEmpty() ? null : bios.getFirst();
	}

	private String text(String sql, Object... args) {
		return jdbcTemplate.queryForObject(sql, String.class, args);
	}

	private int count(String sql) {
		Integer count = jdbcTemplate.queryForObject(sql, Integer.class);
		return count == null ? 0 : count;
	}

	private static String body(MvcTestResult result) {
		try {
			return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
		} catch (java.io.UnsupportedEncodingException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void assertFieldErrors(MvcTestResult result, String... fields) {
		assertThat(result).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("V001");
		assertThat(result).bodyJson().extractingPath("$.errors[*].field").asArray().containsExactlyInAnyOrder(
			(Object[])fields);
	}
}
