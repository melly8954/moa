package com.moa.api.shortform;

import static com.moa.support.ShortformSteps.SHORTFORMS;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.CodeSeed;
import com.moa.support.PartyFixtures;
import com.moa.support.ShortformSteps;

/**
 * 좋아요와 조회수 (specs/015-game-shortform US4, FR-012, FR-013). "2초 넘게 본 뒤 보낸다"는 화면이 정해 e2e가 본다.
 */
class ShortformReactionAcceptanceTest extends AcceptanceTest {

	private static final long UPLOADER = 10L;
	private static final long FIRST = 11L;
	private static final long SECOND = 12L;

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
		partyFixtures.members(UPLOADER, FIRST, SECOND);
		steps = new ShortformSteps(mvc, userId -> bearer(userId, Role.USER.name()), jdbcTemplate);
	}

	@Test
	@DisplayName("US4-AC1 좋아요를 누르면 1 늘고 눌린 상태가 되며, 다시 눌러도 하나뿐이고, 취소하면 1 준다")
	void like() {
		long id = steps.insertReady(UPLOADER, "LOL", null, LocalDateTime.now());

		assertThat(steps.like(FIRST, id)).hasStatus(200).bodyJson().extractingPath("$.likeCount").isEqualTo(1);
		assertThat(steps.like(FIRST, id)).hasStatus(200).bodyJson().extractingPath("$.likeCount").isEqualTo(1);
		assertThat(steps.like(SECOND, id)).bodyJson().extractingPath("$.likeCount").isEqualTo(2);
		assertThat(steps.get(FIRST, SHORTFORMS + "/" + id)).bodyJson().extractingPath("$.liked").isEqualTo(true);

		assertThat(steps.unlike(FIRST, id)).hasStatus(200).bodyJson().extractingPath("$.liked").isEqualTo(false);
		assertThat(steps.unlike(FIRST, id)).bodyJson().extractingPath("$.likeCount").isEqualTo(1);
		assertThat(steps.get(FIRST, SHORTFORMS + "/" + id)).bodyJson().extractingPath("$.liked").isEqualTo(false);
	}

	@Test
	@DisplayName("US4-AC3 같은 회원은 하루에 여러 번 봐도 1이고, 로그인하지 않은 사람은 브라우저마다 1로 센다")
	void viewOncePerDay() {
		long id = steps.insertReady(UPLOADER, "LOL", null, LocalDateTime.now());

		for (int i = 0; i < 5; i++) {
			assertThat(steps.view(FIRST, id)).hasStatus(204);
		}
		steps.viewAnonymous("browser-a", id);
		steps.viewAnonymous("browser-a", id);
		steps.viewAnonymous("browser-b", id);

		assertThat(steps.getAnonymous(SHORTFORMS + "/" + id)).bodyJson().extractingPath("$.viewCount").isEqualTo(3);
	}

	@Test
	@DisplayName("US4-AC5 올린 사람 본인이 보면 조회수가 늘지 않는다")
	void ownerViewNotCounted() {
		long id = steps.insertReady(UPLOADER, "LOL", null, LocalDateTime.now());

		assertThat(steps.view(UPLOADER, id)).hasStatus(204);

		assertThat(steps.getAnonymous(SHORTFORMS + "/" + id)).bodyJson().extractingPath("$.viewCount").isEqualTo(0);
	}
}
