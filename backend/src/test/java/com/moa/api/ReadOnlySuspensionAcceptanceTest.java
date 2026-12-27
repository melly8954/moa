package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.moa.support.CodeSeed;
import com.moa.support.ForbiddenWordSeed;
import com.moa.support.PartyFixtures;

/**
 * 읽기 전용 정지 회원은 보기만 한다 (specs/021-member-suspension US2, FR-006~FR-008, research R2).
 * 띠·막힌 단추 화면(US2-AC1·AC4)은 프론트 단위·e2e가, STOMP 보내기는 ReadOnlySuspensionRealtimeAcceptanceTest가 본다
 */
class ReadOnlySuspensionAcceptanceTest extends SuspensionAcceptanceSupport {

	private static final String PARTIES = "/api/v1/parties";
	private static final long HOST_ID = 40L;

	@Autowired
	private CodeSeed codeSeed;

	@Autowired
	private PartyFixtures partyFixtures;

	@Autowired
	private ForbiddenWordSeed forbiddenWordSeed;

	@BeforeEach
	void restoreCodes() {
		// 금칙어 처음 목록 (025). DatabaseCleaner가 지우므로 되돌린다
		forbiddenWordSeed.restore();
		codeSeed.restore();
	}

	@Test
	@DisplayName("US2-AC2 허용 목록 밖의 쓰기(파티 만들기·들어가기, 파티 메시지, 닉네임 바꾸기)는 A406(until)으로 막히고 아무것도 바뀌지 않는다")
	void writesAreBlocked() {
		long partyId = partyFixtures.openParty(HOST_ID, 4);
		suspend(MEMBER_ID, "READ_ONLY", "DAYS_7", REASON);
		String member = member(MEMBER_ID);

		List<MvcTestResult> results = List.of(
			json(mvc.post().uri(PARTIES), member, "{\"gameCode\":\"LOL\",\"title\":\"정지 회원 파티\","
				+ "\"description\":\"소개\",\"capacity\":4,\"joinPolicy\":\"OPEN\"}"),
			mvc.post().uri(PARTIES + "/" + partyId + "/members").header(HttpHeaders.AUTHORIZATION, member).exchange(),
			json(mvc.post().uri(PARTIES + "/" + partyId + "/messages"), member, "{\"content\":\"안녕\"}"),
			json(mvc.put().uri("/api/v1/users/me/nickname"), member, "{\"nickname\":\"바뀐이름\"}"));

		assertThat(results).allSatisfy(result -> {
			assertThat(result).hasStatus(403).bodyJson().extractingPath("$.code").isEqualTo("A406");
			assertThat(result).bodyJson().extractingPath("$.details.until").asString().isNotBlank();
		});
		assertThat(count("select count(*) from tb_party")).isOne();
		assertThat(partyFixtures.memberCount(partyId)).isOne();
		assertThat(count("select count(*) from tb_party_message where party_id = ?", partyId)).isZero();
	}

	@Test
	@DisplayName("US2-AC3 허용 목록의 요청(비밀번호 바꾸기, 알림 모두 읽음, 고객센터 문의, 파티 나가기, 로그아웃)은 정지가 아닐 때와 같이 된다")
	void allowListStillWorks() {
		long partyId = partyFixtures.openParty(HOST_ID, 4);
		partyFixtures.addMember(partyId, MEMBER_ID);
		suspend(MEMBER_ID, "READ_ONLY", "PERMANENT", REASON);
		String member = loggedIn(LOGIN_ID);

		assertThat(json(mvc.put().uri("/api/v1/notifications/read-all"), member, "{}")).hasStatus(204);
		assertThat(json(mvc.post().uri("/api/v1/inquiries"), member,
			"{\"categoryCode\":\"ACCOUNT\",\"title\":\"정지 문의\",\"content\":\"풀어 주세요\",\"imageUrls\":[]}"))
			.hasStatus(201);
		assertThat(mvc.delete().uri(PARTIES + "/" + partyId + "/members/me").header(HttpHeaders.AUTHORIZATION, member)
			.exchange()).hasStatus2xxSuccessful();
		assertThat(json(mvc.put().uri("/api/v1/users/me/password"), member,
			"{\"currentPassword\":\"" + PASSWORD + "\",\"newPassword\":\"changed123!\"}")).hasStatus2xxSuccessful();
		assertThat(mvc.post().uri("/api/v1/auth/logout").header(HttpHeaders.AUTHORIZATION, member).exchange())
			.hasStatus2xxSuccessful();
		assertThat(partyFixtures.memberCount(partyId)).isOne();
	}

	@Test
	@DisplayName("US2-AC5 로그인해 둔 회원에게 읽기 전용 정지를 걸면 로그아웃되지 않고 다음 쓰기부터 막히며, 내 정지가 보인다")
	void existingSessionKeepsReading() {
		String member = loggedIn(LOGIN_ID);

		suspend(MEMBER_ID, "READ_ONLY", "DAYS_3", REASON);

		assertThat(mvc.get().uri("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, member).exchange())
			.hasStatus(200);
		assertThat(json(mvc.put().uri("/api/v1/users/me/nickname"), member, "{\"nickname\":\"바뀐이름\"}"))
			.hasStatus(403);
		MvcTestResult mine = mvc.get().uri(MY_SUSPENSION).header(HttpHeaders.AUTHORIZATION, member).exchange();
		assertThat(mine).hasStatus(200);
		assertThat(mine).bodyJson().extractingPath("$.type").isEqualTo("READ_ONLY");
		assertThat(mine).bodyJson().extractingPath("$.reason").isEqualTo(REASON);
		assertThat(mine).bodyJson().extractingPath("$.supportEmail").isEqualTo(SUPPORT);
		assertThat(JsonPath.<String>read(body(mine), "$.endsAt")).isNotBlank();
	}

	@Test
	@DisplayName("US2-AC6 정지가 풀리면(관리자 해제, 끝 시각 지남) 같은 세션으로 다시 쓸 수 있다")
	void releasedSessionWritesAgain() {
		long first = partyFixtures.openParty(HOST_ID, 4);
		long second = partyFixtures.openParty(41L, 4);
		String member = loggedIn(LOGIN_ID);
		suspend(MEMBER_ID, "READ_ONLY", "DAYS_1", REASON);
		assertThat(join(member, first)).hasStatus(403);

		release(MEMBER_ID);
		assertThat(join(member, first)).hasStatus2xxSuccessful();
		mvc.delete().uri(PARTIES + "/" + first + "/members/me").header(HttpHeaders.AUTHORIZATION, member).exchange();

		suspend(MEMBER_ID, "READ_ONLY", "DAYS_1", REASON);
		expire(MEMBER_ID);
		assertThat(join(member, second)).hasStatus2xxSuccessful();
	}

	private MvcTestResult join(String member, long partyId) {
		return mvc.post().uri(PARTIES + "/" + partyId + "/members").header(HttpHeaders.AUTHORIZATION, member)
			.exchange();
	}

	private MvcTestResult json(MockMvcRequestBuilder request, String authorization, String content) {
		return request.header(HttpHeaders.AUTHORIZATION, authorization).contentType(MediaType.APPLICATION_JSON)
			.content(content).exchange();
	}
}
