package com.moa.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.function.LongFunction;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;

/**
 * 숏폼 인수 테스트의 API 부르기와 표 다루기 (specs/015-game-shortform tasks T051~T054).
 * 올리기·처리 흐름을 보는 테스트는 API로 올리고, 목록·정렬을 보는 테스트는 공개된 숏폼을 표에 바로 넣는다
 * (하루 한도와 비동기 처리를 피하려고). 회원 계정은 PartyFixtures.member(s)로 만든다.
 */
public class ShortformSteps {

	public static final String SHORTFORMS = "/api/v1/shortforms";
	private static final Duration PROCESSING_WAIT = Duration.ofSeconds(10);

	private final MockMvcTester mvc;
	private final LongFunction<String> bearer;
	private final JdbcTemplate jdbcTemplate;

	/** bearer: 회원 ID → 일반 회원(USER)의 Authorization 헤더 값 */
	public ShortformSteps(MockMvcTester mvc, LongFunction<String> bearer, JdbcTemplate jdbcTemplate) {
		this.mvc = mvc;
		this.bearer = bearer;
		this.jdbcTemplate = jdbcTemplate;
	}

	// ---------- 올리기 ----------

	public MvcTestResult upload(long userId, String fileName, byte[] content, String gameCode, String positionCode,
		String description) {
		return upload(bearer.apply(userId), fileName, content, gameCode, positionCode, description);
	}

	/** authorization이 null이면 로그인하지 않은 요청 */
	public MvcTestResult upload(String authorization, String fileName, byte[] content, String gameCode,
		String positionCode, String description) {
		var request = mvc.post().uri(SHORTFORMS).multipart()
			.file(new MockMultipartFile("file", fileName, "video/mp4", content));
		if (gameCode != null) {
			request.param("gameCode", gameCode);
		}
		if (positionCode != null) {
			request.param("positionCode", positionCode);
		}
		if (description != null) {
			request.param("description", description);
		}
		if (authorization != null) {
			request.header(HttpHeaders.AUTHORIZATION, authorization);
		}
		return request.exchange();
	}

	/** 세로 영상을 롤로 올리고 ID를 돌려준다 (처리는 기다리지 않는다) */
	public long uploadPortrait(long userId, String description) {
		MvcTestResult result = upload(userId, "play.mp4", FakeVideoProcessor.portrait(), "LOL", null, description);
		assertThat(result).hasStatus(201);
		return id(result);
	}

	/** 처리가 끝날 때까지(READY·FAILED) 기다린다. 압축은 커밋 뒤 다른 스레드에서 돈다 */
	public String awaitProcessed(long shortformId) {
		long deadline = System.nanoTime() + PROCESSING_WAIT.toNanos();
		while (System.nanoTime() < deadline) {
			String status = status(shortformId);
			if (!"PROCESSING".equals(status)) {
				return status;
			}
			sleep();
		}
		throw new AssertionError("숏폼 처리가 끝나지 않았습니다: " + shortformId);
	}

	/** 그 회원에게 그 종류의 알림이 올 때까지 기다린다 (처리 뒤 알림은 같은 트랜잭션이지만 커밋을 기다린다) */
	public long awaitNotifications(long userId, String type) {
		long deadline = System.nanoTime() + PROCESSING_WAIT.toNanos();
		long count = 0;
		while (System.nanoTime() < deadline) {
			count = notifications(userId, type);
			if (count > 0) {
				return count;
			}
			sleep();
		}
		return count;
	}

	// ---------- 표 ----------

	/** 공개된 숏폼을 표에 바로 넣는다. 파일은 없다(목록·정렬만 본다) */
	public long insertReady(long userId, String gameCode, String positionCode, LocalDateTime createdAt) {
		jdbcTemplate.update("insert into tb_shortform (user_id, game_code, position_code, description, status,"
			+ " storage_key, duration_ms, width, height, has_audio, has_hd, like_count, view_count, processed_at,"
			+ " created_at, updated_at, created_by, updated_by) values (?, ?, ?, '', 'READY', ?, 8000, 1080, 1920,"
			+ " true, true, 0, 0, ?, ?, ?, ?, ?)", userId, gameCode, positionCode, "test/" + System.nanoTime(),
			createdAt, createdAt, createdAt, userId, userId);
		return jdbcTemplate.queryForObject("select max(id) from tb_shortform", Long.class);
	}

	/** 좋아요를 표에 바로 넣는다 (누른 시각을 정하려고). 합계도 맞춘다 */
	public void insertLike(long shortformId, long userId, LocalDateTime at) {
		jdbcTemplate.update("insert into tb_shortform_like (shortform_id, user_id, created_at, updated_at,"
			+ " created_by, updated_by) values (?, ?, ?, ?, ?, ?)", shortformId, userId, at, at, userId, userId);
		jdbcTemplate.update("update tb_shortform set like_count = like_count + 1 where id = ?", shortformId);
	}

	public void setStatus(long shortformId, String status) {
		jdbcTemplate.update("update tb_shortform set status = ? where id = ?", status, shortformId);
	}

	public String status(long shortformId) {
		return jdbcTemplate.queryForObject("select status from tb_shortform where id = ?", String.class, shortformId);
	}

	public long count() {
		return jdbcTemplate.queryForObject("select count(*) from tb_shortform", Long.class);
	}

	public long notifications(long userId, String type) {
		return jdbcTemplate.queryForObject("select count(*) from tb_notification where user_id = ? and type = ?",
			Long.class, userId, type);
	}

	// ---------- 부르기 ----------

	public MvcTestResult get(long userId, String uri) {
		return mvc.get().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer.apply(userId)).exchange();
	}

	public MvcTestResult getAnonymous(String uri) {
		return mvc.get().uri(uri).exchange();
	}

	public MvcTestResult put(long userId, String uri, String json) {
		return mvc.put().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer.apply(userId))
			.contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

	public MvcTestResult delete(long userId, String uri) {
		return mvc.delete().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer.apply(userId)).exchange();
	}

	public MvcTestResult like(long userId, long shortformId) {
		return mvc.put().uri(SHORTFORMS + "/" + shortformId + "/like")
			.header(HttpHeaders.AUTHORIZATION, bearer.apply(userId)).exchange();
	}

	public MvcTestResult unlike(long userId, long shortformId) {
		return mvc.delete().uri(SHORTFORMS + "/" + shortformId + "/like")
			.header(HttpHeaders.AUTHORIZATION, bearer.apply(userId)).exchange();
	}

	public MvcTestResult view(long userId, long shortformId) {
		return mvc.post().uri(SHORTFORMS + "/" + shortformId + "/views")
			.header(HttpHeaders.AUTHORIZATION, bearer.apply(userId)).exchange();
	}

	public MvcTestResult viewAnonymous(String viewerKey, long shortformId) {
		return mvc.post().uri(SHORTFORMS + "/" + shortformId + "/views").header("X-Viewer-Key", viewerKey).exchange();
	}

	public static String formJson(String gameCode, String positionCode, String description) {
		return "{\"gameCode\":\"" + gameCode + "\",\"positionCode\":"
			+ (positionCode == null ? "null" : "\"" + positionCode + "\"") + ",\"description\":\"" + description
			+ "\"}";
	}

	public static long id(MvcTestResult result) {
		try {
			return ((Number)JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id"))
				.longValue();
		} catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}

	public static void assertCode(MvcTestResult result, int status, String code) {
		assertThat(result).hasStatus(status).bodyJson().extractingPath("$.code").isEqualTo(code);
	}

	private static void sleep() {
		try {
			Thread.sleep(50);
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new AssertionError("기다리다 중단됐습니다.", ex);
		}
	}
}
