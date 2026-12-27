package com.moa.api.shortform;

import static com.moa.support.ShortformSteps.SHORTFORMS;
import static com.moa.support.ShortformSteps.assertCode;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.CodeSeed;
import com.moa.support.FakeVideoProcessor;
import com.moa.support.PartyFixtures;
import com.moa.support.ShortformSteps;

/**
 * 숏폼 올리기와 처리 (specs/015-game-shortform US1, contracts/shortform-api.md). 영상 처리는 FakeVideoProcessor가 한다.
 */
class ShortformUploadAcceptanceTest extends AcceptanceTest {

	private static final long MEMBER = 10L;
	private static final long ADMIN = 20L;
	private static final String MP4 = "mov,mp4,m4a,3gp,3g2,mj2";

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
		partyFixtures.member(MEMBER);
		partyFixtures.admin(ADMIN);
		steps = new ShortformSteps(mvc, userId -> bearer(userId, Role.USER.name()), jdbcTemplate);
	}

	@Test
	@DisplayName("US1-AC1 3~60초 영상을 게임을 정해 올리면 처리 중으로 생겨 내 숏폼에 보이고, 탐색에는 아직 없다")
	void uploadCreatesProcessing() {
		MvcTestResult result = steps.upload(MEMBER, "play.mp4", FakeVideoProcessor.portrait(), "LOL", "MID",
			"펜타킬");

		assertThat(result).hasStatus(201);
		assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("PROCESSING");
		assertThat(result).bodyJson().extractingPath("$.positionCode").isEqualTo("MID");
		assertThat(result).bodyJson().extractingPath("$.durationMs").isEqualTo(8000);
		long id = ShortformSteps.id(result);
		// 처리 중일 때 공개 목록을 본다: 처리를 붙잡을 수 없어, 표의 상태를 처리 중으로 되돌려 둔다
		steps.awaitProcessed(id);
		steps.setStatus(id, "PROCESSING");
		assertThat(steps.get(MEMBER, SHORTFORMS + "/me")).bodyJson().extractingPath("$.items[*].id").asArray()
			.containsExactly((int)id);
		assertThat(steps.getAnonymous(SHORTFORMS)).bodyJson().extractingPath("$.items").asArray().isEmpty();
	}

	@Test
	@DisplayName("US1-AC2 처리가 끝나면 공개되어 최신순 맨 앞에 보이고 SHORTFORM_READY 알림이 온다")
	void processedBecomesPublic() {
		long older = steps.uploadPortrait(MEMBER, "먼저");
		steps.awaitProcessed(older);
		long id = steps.uploadPortrait(MEMBER, "나중");

		assertThat(steps.awaitProcessed(id)).isEqualTo("READY");
		assertThat(steps.getAnonymous(SHORTFORMS)).bodyJson().extractingPath("$.items[0].id").isEqualTo((int)id);
		assertThat(steps.getAnonymous(SHORTFORMS + "/" + id)).bodyJson().extractingPath("$.hasHd").isEqualTo(true);
		assertThat(steps.awaitNotifications(MEMBER, "SHORTFORM_READY")).isEqualTo(2);
	}

	@Test
	@DisplayName("US1-AC3 60초 초과·3초 미만은 B702, 상한을 넘으면 B703, 받지 않는 형식·영상이 아닌 파일은 B701이다")
	void rejectsInvalidFiles() {
		assertCode(steps.upload(MEMBER, "long.mp4", FakeVideoProcessor.video(MP4, 61_000, 1080, 1920, false), "LOL",
			null, ""), 400, "B702");
		assertCode(steps.upload(MEMBER, "short.mp4", FakeVideoProcessor.video(MP4, 2_000, 1080, 1920, false), "LOL",
			null, ""), 400, "B702");
		assertCode(steps.upload(MEMBER, "big.mp4", new byte[5000], "LOL", null, ""), 400, "B703");
		assertCode(steps.upload(MEMBER, "clip.avi", FakeVideoProcessor.portrait(), "LOL", null, ""), 400, "B701");
		assertCode(steps.upload(MEMBER, "clip.mp4", "not a video".getBytes(), "LOL", null, ""), 400, "B701");
		assertCode(steps.upload(MEMBER, "clip.mp4", FakeVideoProcessor.video("avi", 8_000, 1080, 1920, false), "LOL",
			null, ""), 400, "B701");
		assertThat(steps.count()).isZero();
	}

	@Test
	@DisplayName("US1-AC4 압축에 실패하면 실패가 되어 공개되지 않고 SHORTFORM_FAILED 알림이 오며, 지울 수 있다")
	void brokenVideoFails() {
		MvcTestResult result = steps.upload(MEMBER, "broken.mp4",
			FakeVideoProcessor.video(MP4, 8_000, 1080, 1920, true), "LOL", null, "");
		long id = ShortformSteps.id(result);

		assertThat(steps.awaitProcessed(id)).isEqualTo("FAILED");
		assertThat(steps.awaitNotifications(MEMBER, "SHORTFORM_FAILED")).isEqualTo(1);
		assertThat(steps.getAnonymous(SHORTFORMS)).bodyJson().extractingPath("$.items").asArray().isEmpty();
		assertCode(steps.getAnonymous(SHORTFORMS + "/" + id), 404, "R001");
		assertThat(steps.delete(MEMBER, SHORTFORMS + "/" + id)).hasStatus(204);
		assertThat(steps.count()).isZero();
	}

	@Test
	@DisplayName("US1-AC5 게임을 고르지 않았거나 설명이 150자를 넘으면 400 V001로 그 칸을 알려 준다")
	void invalidFields() {
		assertThat(steps.upload(MEMBER, "play.mp4", FakeVideoProcessor.portrait(), null, null, "")).hasStatus(400)
			.bodyJson().extractingPath("$.errors[*].field").asArray().containsExactly("gameCode");
		assertThat(steps.upload(MEMBER, "play.mp4", FakeVideoProcessor.portrait(), "LOL", null, "가".repeat(151)))
			.hasStatus(400).bodyJson().extractingPath("$.errors[*].field").asArray().containsExactly("description");
		assertThat(steps.upload(MEMBER, "play.mp4", FakeVideoProcessor.portrait(), "LOL", "NOPE", "")).hasStatus(400)
			.bodyJson().extractingPath("$.errors[*].field").asArray().containsExactly("positionCode");
		assertThat(steps.count()).isZero();
	}

	@Test
	@DisplayName("US1-AC6 오늘 10개를 올렸으면 11번째는 409 B704이고, 지운 숏폼도 한도에 센다")
	void dailyLimit() {
		long first = 0;
		for (int i = 0; i < 10; i++) {
			long id = steps.uploadPortrait(MEMBER, "숏폼 " + i);
			first = i == 0 ? id : first;
		}

		assertCode(steps.upload(MEMBER, "play.mp4", FakeVideoProcessor.portrait(), "LOL", null, ""), 409, "B704");
		steps.awaitProcessed(first);
		assertThat(steps.delete(MEMBER, SHORTFORMS + "/" + first)).hasStatus(204);
		assertCode(steps.upload(MEMBER, "play.mp4", FakeVideoProcessor.portrait(), "LOL", null, ""), 409, "B704");
	}

	@Test
	@DisplayName("US1-AC7 로그인하지 않으면 401 A001, 관리자 계정은 올리기·좋아요가 403 A701이다")
	void anonymousAndAdmin() {
		assertCode(steps.upload((String)null, "play.mp4", FakeVideoProcessor.portrait(), "LOL", null, ""), 401,
			"A001");
		String admin = bearer(ADMIN, Role.ADMIN.name());
		assertCode(steps.upload(admin, "play.mp4", FakeVideoProcessor.portrait(), "LOL", null, ""), 403, "A701");

		long id = steps.uploadPortrait(MEMBER, "");
		steps.awaitProcessed(id);
		assertCode(mvc.put().uri(SHORTFORMS + "/" + id + "/like").header("Authorization", admin).exchange(), 403,
			"A701");
	}
}
