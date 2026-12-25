package com.moa.api.shortform;

import static com.moa.support.ShortformSteps.SHORTFORMS;
import static com.moa.support.ShortformSteps.assertCode;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.moa.api.service.shortform.ShortformProperties;
import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.CodeSeed;
import com.moa.support.PartyFixtures;
import com.moa.support.ShortformSteps;

/**
 * 내 숏폼 목록·고치기·지우기 (specs/015-game-shortform US5, FR-015).
 */
class ShortformManageAcceptanceTest extends AcceptanceTest {

	private static final long OWNER = 10L;
	private static final long OTHER = 11L;

	@Autowired
	private CodeSeed codeSeed;

	@Autowired
	private PartyFixtures partyFixtures;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private ShortformProperties properties;

	private ShortformSteps steps;

	@BeforeEach
	void setUp() {
		codeSeed.restore();
		partyFixtures.members(OWNER, OTHER);
		steps = new ShortformSteps(mvc, userId -> bearer(userId, Role.USER.name()), jdbcTemplate);
	}

	@Test
	@DisplayName("US5-AC1 내 숏폼 목록에 공개·처리 중·실패가 상태와 함께 최근 순으로 보인다")
	void myShortforms() {
		LocalDateTime now = LocalDateTime.now();
		long ready = steps.insertReady(OWNER, "LOL", null, now.minusMinutes(3));
		long processing = steps.insertReady(OWNER, "LOL", null, now.minusMinutes(2));
		long failed = steps.insertReady(OWNER, "LOL", null, now.minusMinutes(1));
		steps.setStatus(processing, "PROCESSING");
		steps.setStatus(failed, "FAILED");
		steps.insertReady(OTHER, "LOL", null, now);

		assertThat(steps.get(OWNER, SHORTFORMS + "/me")).hasStatus(200).bodyJson().extractingPath("$.items[*].status")
			.asArray().containsExactly("FAILED", "PROCESSING", "READY");
		assertThat(steps.get(OWNER, SHORTFORMS + "/me")).bodyJson().extractingPath("$.items[*].id").asArray()
			.containsExactly((int)failed, (int)processing, (int)ready);
	}

	@Test
	@DisplayName("US5-AC2 설명·게임·포지션을 고치면 상세와 거르기에 반영된다")
	void modify() {
		long id = steps.insertReady(OWNER, "LOL", "MID", LocalDateTime.now());

		assertThat(steps.put(OWNER, SHORTFORMS + "/" + id, ShortformSteps.formJson("VALORANT", null, "에이스")))
			.hasStatus(200);

		assertThat(steps.getAnonymous(SHORTFORMS + "/" + id)).bodyJson().extractingPath("$.description")
			.isEqualTo("에이스");
		assertThat(steps.getAnonymous(SHORTFORMS + "?gameCode=VALORANT")).bodyJson().extractingPath("$.items[*].id")
			.asArray().containsExactly((int)id);
		assertThat(steps.getAnonymous(SHORTFORMS + "?gameCode=LOL")).bodyJson().extractingPath("$.items").asArray()
			.isEmpty();
	}

	@Test
	@DisplayName("US5-AC3 지우면 목록에 없고 뷰어 주소는 404 R001이며, 영상 파일도 지워진다")
	void delete() {
		long id = steps.uploadPortrait(OWNER, "지울 숏폼");
		steps.awaitProcessed(id);
		String key = jdbcTemplate.queryForObject("select storage_key from tb_shortform where id = ?", String.class,
			id);
		Path dir = Path.of(properties.dir()).toAbsolutePath().normalize().resolve(key);
		assertThat(Files.exists(dir)).isTrue();

		assertThat(steps.delete(OWNER, SHORTFORMS + "/" + id)).hasStatus(204);

		assertThat(steps.getAnonymous(SHORTFORMS)).bodyJson().extractingPath("$.items").asArray().isEmpty();
		assertCode(steps.getAnonymous(SHORTFORMS + "/" + id), 404, "R001");
		assertThat(Files.exists(dir)).isFalse();
	}

	@Test
	@DisplayName("US5-AC5 다른 회원의 숏폼을 고치거나 지우면 403 A702다")
	void othersCannotManage() {
		long id = steps.insertReady(OWNER, "LOL", null, LocalDateTime.now());

		assertCode(steps.put(OTHER, SHORTFORMS + "/" + id, ShortformSteps.formJson("LOL", null, "남의 것")), 403,
			"A702");
		assertCode(steps.delete(OTHER, SHORTFORMS + "/" + id), 403, "A702");
		assertThat(steps.count()).isEqualTo(1);
	}
}
