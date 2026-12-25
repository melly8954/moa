package com.moa.api.shortform;

import static com.moa.support.ShortformSteps.SHORTFORMS;
import static com.moa.support.ShortformSteps.assertCode;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.CodeSeed;
import com.moa.support.FakeVideoProcessor;
import com.moa.support.GuildSteps;
import com.moa.support.PartyFixtures;
import com.moa.support.ShortformSteps;

/**
 * 탐색·홈 세로 피드의 목록과 뷰어 주소 (specs/015-game-shortform US2, US3-AC7, US6). 목록은 공개된 숏폼을 표에 넣어 본다.
 */
class ShortformBrowseAcceptanceTest extends AcceptanceTest {

	private static final long UPLOADER = 10L;
	private static final long OTHER = 11L;
	private static final long LIKER1 = 12L;
	private static final long LIKER2 = 13L;
	private static final long LIKER3 = 14L;

	@Autowired
	private CodeSeed codeSeed;

	@Autowired
	private PartyFixtures partyFixtures;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private ShortformSteps steps;

	@BeforeEach
	void setUp() {
		codeSeed.restore();
		partyFixtures.members(UPLOADER, OTHER, LIKER1, LIKER2, LIKER3);
		steps = new ShortformSteps(mvc, userId -> bearer(userId, Role.USER.name()), jdbcTemplate);
	}

	@Test
	@DisplayName("US2-AC1 최신은 공개된 숏폼만 올린 최근 순으로 보이고, 처리 중·실패는 없으며 끝에서 다음 묶음을 부른다")
	void latest() {
		LocalDateTime base = LocalDateTime.now().minusHours(1);
		List<Integer> expected = new ArrayList<>();
		for (int i = 0; i < 13; i++) {
			expected.addFirst((int)steps.insertReady(UPLOADER, "LOL", null, base.plusMinutes(i)));
		}
		steps.setStatus(steps.insertReady(UPLOADER, "LOL", null, base.plusMinutes(20)), "PROCESSING");
		steps.setStatus(steps.insertReady(UPLOADER, "LOL", null, base.plusMinutes(21)), "FAILED");

		MvcTestResult first = steps.getAnonymous(SHORTFORMS + "?tab=LATEST&size=12");
		assertThat(first).hasStatus(200).bodyJson().extractingPath("$.items[*].id").asArray()
			.containsExactlyElementsOf(expected.subList(0, 12));
		String cursor = JsonPath.read(GuildSteps.body(first), "$.nextCursor");
		assertThat(steps.getAnonymous(SHORTFORMS + "?size=12&cursor=" + cursor)).bodyJson()
			.extractingPath("$.items[*].id").asArray().containsExactly(expected.get(12));
	}

	@Test
	@DisplayName("US2-AC2 인기는 지난 7일 받은 좋아요가 많은 순이고, 같으면 최근 것이 먼저다")
	void popular() {
		LocalDateTime now = LocalDateTime.now();
		long older = steps.insertReady(UPLOADER, "LOL", null, now.minusDays(3));
		long middle = steps.insertReady(UPLOADER, "LOL", null, now.minusDays(2));
		long newest = steps.insertReady(UPLOADER, "LOL", null, now.minusDays(1));
		// older: 지난 7일 2개. middle: 8일 전 3개 + 지난 7일 1개. newest: 지난 7일 2개이고 older보다 최근
		steps.insertLike(older, LIKER1, now.minusDays(1));
		steps.insertLike(older, LIKER2, now.minusDays(1));
		steps.insertLike(middle, LIKER1, now.minusDays(8));
		steps.insertLike(middle, LIKER2, now.minusDays(8));
		steps.insertLike(middle, LIKER3, now.minusDays(8));
		steps.insertLike(middle, OTHER, now.minusHours(1));
		steps.insertLike(newest, LIKER1, now.minusHours(2));
		steps.insertLike(newest, LIKER2, now.minusHours(2));

		assertThat(steps.getAnonymous(SHORTFORMS + "?tab=POPULAR")).hasStatus(200).bodyJson()
			.extractingPath("$.items[*].id").asArray().containsExactly((int)newest, (int)older, (int)middle);
	}

	@Test
	@DisplayName("US2-AC4 게임과 그 게임의 포지션으로 거르면 맞는 숏폼만 보인다")
	void filters() {
		LocalDateTime now = LocalDateTime.now();
		long mid = steps.insertReady(UPLOADER, "LOL", "MID", now.minusMinutes(3));
		long top = steps.insertReady(UPLOADER, "LOL", "TOP", now.minusMinutes(2));
		steps.insertReady(UPLOADER, "VALORANT", null, now.minusMinutes(1));

		assertThat(steps.getAnonymous(SHORTFORMS + "?gameCode=LOL")).bodyJson().extractingPath("$.items[*].id")
			.asArray().containsExactly((int)top, (int)mid);
		assertThat(steps.getAnonymous(SHORTFORMS + "?gameCode=LOL&positionCode=MID")).bodyJson()
			.extractingPath("$.items[*].id").asArray().containsExactly((int)mid);
	}

	@Test
	@DisplayName("US2-AC6 로그인하지 않아도 최신·인기와 거르기가 되고, 올리기는 401 A001이다")
	void anonymousBrowse() {
		long id = steps.insertReady(UPLOADER, "LOL", "MID", LocalDateTime.now());

		assertThat(steps.getAnonymous(SHORTFORMS + "?tab=LATEST&gameCode=LOL")).hasStatus(200).bodyJson()
			.extractingPath("$.items[*].id").asArray().containsExactly((int)id);
		assertThat(steps.getAnonymous(SHORTFORMS + "?tab=POPULAR&gameCode=LOL&positionCode=MID")).hasStatus(200)
			.bodyJson().extractingPath("$.items[0].liked").isEqualTo(false);
		assertCode(steps.upload((String)null, "play.mp4", FakeVideoProcessor.portrait(), "LOL", null, ""), 401,
			"A001");
	}

	@Test
	@DisplayName("US3-AC7 뷰어 주소(숏폼 ID)로 열면 누구나 그 숏폼을 받고, 처리 중인 숏폼은 올린 사람만 받는다")
	void viewerAddress() {
		long ready = steps.insertReady(UPLOADER, "LOL", null, LocalDateTime.now().minusMinutes(1));
		long processing = steps.insertReady(UPLOADER, "LOL", null, LocalDateTime.now());
		steps.setStatus(processing, "PROCESSING");

		assertThat(steps.getAnonymous(SHORTFORMS + "/" + ready)).hasStatus(200).bodyJson()
			.extractingPath("$.uploader.displayName").isEqualTo(PartyFixtures.displayName(UPLOADER));
		assertCode(steps.getAnonymous(SHORTFORMS + "/" + processing), 404, "R001");
		assertCode(steps.get(OTHER, SHORTFORMS + "/" + processing), 404, "R001");
		assertThat(steps.get(UPLOADER, SHORTFORMS + "/" + processing)).hasStatus(200).bodyJson()
			.extractingPath("$.mine").isEqualTo(true);
	}

	@Test
	@DisplayName("US6-AC1 홈 피드는 공개 숏폼을 최근 순으로 받고, 칸마다 올린 사람과 내가 좋아요를 눌렀는지가 있다")
	void homeFeed() {
		long older = steps.insertReady(UPLOADER, "LOL", null, LocalDateTime.now().minusMinutes(2));
		long newer = steps.insertReady(OTHER, "VALORANT", null, LocalDateTime.now().minusMinutes(1));
		steps.insertLike(older, LIKER1, LocalDateTime.now());

		MvcTestResult feed = steps.get(LIKER1, SHORTFORMS);
		assertThat(feed).hasStatus(200).bodyJson().extractingPath("$.items[*].id").asArray()
			.containsExactly((int)newer, (int)older);
		assertThat(feed).bodyJson().extractingPath("$.items[*].liked").asArray().containsExactly(false, true);
		assertThat(feed).bodyJson().extractingPath("$.items[1].uploader.displayName")
			.isEqualTo(PartyFixtures.displayName(UPLOADER));
		assertThat(feed).bodyJson().extractingPath("$.items[1].likeCount").isEqualTo(1);
	}

	@Test
	@DisplayName("US6-AC2 다음 묶음을 끝까지 이어 부르면 겹치거나 빠지는 숏폼이 없다")
	void feedPaging() {
		LocalDateTime base = LocalDateTime.now().minusHours(1);
		List<Integer> expected = new ArrayList<>();
		for (int i = 0; i < 7; i++) {
			expected.addFirst((int)steps.insertReady(UPLOADER, "LOL", null, base.plusMinutes(i)));
		}

		List<Integer> seen = new ArrayList<>();
		String cursor = null;
		do {
			MvcTestResult page = steps.get(OTHER, SHORTFORMS + "?size=3" + (cursor == null ? "" : "&cursor=" + cursor));
			seen.addAll(JsonPath.read(GuildSteps.body(page), "$.items[*].id"));
			cursor = JsonPath.read(GuildSteps.body(page), "$.nextCursor");
		} while (cursor != null);

		assertThat(seen).containsExactlyElementsOf(expected);
	}
}
