package com.moa.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.LongFunction;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;

/**
 * 길드 인수 테스트의 API 부르기와 표 읽기 (specs/024-guild tasks T080~T083). 길드는 API로 만든다.
 * 길드는 만들 때 채널·안내·정원 계산이 함께 일어나 표에 바로 넣으면 실제와 달라지기 쉽다.
 * 일반 인수 테스트와 실시간 인수 테스트가 함께 쓰도록 바탕 클래스가 아니라 따로 만든 객체다.
 * 회원 계정은 PartyFixtures.member(s)로 만든다 (표시 이름 "member{id}").
 */
public class GuildSteps {

	public static final String GUILDS = "/api/v1/guilds";

	private final MockMvcTester mvc;
	private final LongFunction<String> bearer;
	private final JdbcTemplate jdbcTemplate;

	/** bearer: 회원 ID → 일반 회원(USER)의 Authorization 헤더 값 */
	public GuildSteps(MockMvcTester mvc, LongFunction<String> bearer, JdbcTemplate jdbcTemplate) {
		this.mvc = mvc;
		this.bearer = bearer;
		this.jdbcTemplate = jdbcTemplate;
	}

	// ---------- 만들기 ----------

	public static String guildJson(String name, String gameCode, String joinPolicy) {
		return "{\"name\":\"" + name + "\",\"description\":\"소개\",\"gameCode\":"
			+ (gameCode == null ? "null" : "\"" + gameCode + "\"") + ",\"joinPolicy\":\"" + joinPolicy + "\"}";
	}

	/** 길드를 만들고 ID를 돌려준다. 게임은 롤(LOL) */
	public long guild(long ownerId, String name, String joinPolicy) {
		MvcTestResult result = post(ownerId, GUILDS, guildJson(name, "LOL", joinPolicy));
		assertThat(result).hasStatus(201);
		return id(result, "$.id");
	}

	public long openGuild(long ownerId, String name) {
		return guild(ownerId, name, "OPEN");
	}

	/** 공개 길드에 가입시킨다 */
	public void join(long guildId, long userId) {
		assertThat(post(userId, GUILDS + "/" + guildId + "/members", "")).hasStatus(200);
	}

	/** 길드장이 그 길드원을 운영진으로 올린다 */
	public void promote(long guildId, long ownerId, long userId) {
		assertThat(put(ownerId, GUILDS + "/" + guildId + "/members/" + userId + "/role", "{\"role\":\"MANAGER\"}"))
			.hasStatus(200);
	}

	public MvcTestResult apply(long guildId, long userId, String message) {
		return post(userId, GUILDS + "/" + guildId + "/join-requests", "{\"message\":\"" + message + "\"}");
	}

	public MvcTestResult invite(long guildId, long inviterId, long inviteeId) {
		return post(inviterId, GUILDS + "/" + guildId + "/invitations", "{\"userId\":" + inviteeId + "}");
	}

	public long invitationId(long guildId, long inviterId, long inviteeId) {
		MvcTestResult result = invite(guildId, inviterId, inviteeId);
		assertThat(result).hasStatus(201);
		return id(result, "$.invitationId");
	}

	public MvcTestResult send(long guildId, long channelId, long userId, String content) {
		return post(userId, GUILDS + "/" + guildId + "/channels/" + channelId + "/messages",
			"{\"content\":\"" + content + "\"}");
	}

	/**
	 * 채팅 메시지를 표에 바로 n개 넣는다. 내용은 "메시지1"부터다. API로 보내면 도배 막기(US3-AC8)에 걸리는
	 * 많은 메시지를 넣을 때 쓴다.
	 */
	public void chatMessages(long guildId, long channelId, long senderId, int count) {
		for (int i = 1; i <= count; i++) {
			jdbcTemplate.update("insert into tb_guild_message (guild_id, channel_id, type, sender_user_id, content, "
				+ "created_at, updated_at, created_by, updated_by) values (?, ?, 'CHAT', ?, ?, now(6), now(6), ?, ?)",
				guildId, channelId, senderId, "메시지" + i, senderId, senderId);
		}
	}

	/** 이 회원이 이 길드에 보낸 메시지의 보낸 시각을 그 초만큼 앞당긴다 (도배 막기 시간이 지난 것처럼) */
	public void ageMessages(long guildId, long senderId, int seconds) {
		jdbcTemplate.update("update tb_guild_message set created_at = created_at - interval ? second "
			+ "where guild_id = ? and sender_user_id = ?", seconds, guildId, senderId);
	}

	// ---------- 표 읽기 ----------

	/** 만든 순서로 첫 채널 ("일반") */
	public long firstChannel(long guildId) {
		return jdbcTemplate.queryForObject("select id from tb_guild_channel where guild_id = ? and deleted_at is null"
			+ " order by sort_order, id limit 1", Long.class, guildId);
	}

	public int memberCount(long guildId) {
		return jdbcTemplate.queryForObject("select member_count from tb_guild where id = ?", Integer.class, guildId);
	}

	public String role(long guildId, long userId) {
		List<String> roles = jdbcTemplate.queryForList(
			"select role from tb_guild_member where guild_id = ? and user_id = ?", String.class, guildId, userId);
		return roles.isEmpty() ? null : roles.get(0);
	}

	/** 그 길드 채널에 남은 안내(SYSTEM)의 종류. 남은 순서대로 */
	public List<String> systemEvents(long guildId) {
		return jdbcTemplate.queryForList(
			"select system_event from tb_guild_message where guild_id = ? and type = 'SYSTEM' order by id",
			String.class,
			guildId);
	}

	public long notifications(long userId, String type) {
		return jdbcTemplate.queryForObject("select count(*) from tb_notification where user_id = ? and type = ?",
			Long.class, userId, type);
	}

	public String requestStatus(long requestId) {
		return jdbcTemplate.queryForObject("select status from tb_guild_join_request where id = ?", String.class,
			requestId);
	}

	public String invitationStatus(long invitationId) {
		return jdbcTemplate.queryForObject("select status from tb_guild_invitation where id = ?", String.class,
			invitationId);
	}

	// ---------- HTTP ----------

	public MvcTestResult get(long userId, String uri) {
		return mvc.get().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer.apply(userId)).exchange();
	}

	public MvcTestResult post(long userId, String uri, String json) {
		return mvc.post().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer.apply(userId))
			.contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

	public MvcTestResult put(long userId, String uri, String json) {
		return mvc.put().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer.apply(userId))
			.contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

	public MvcTestResult delete(long userId, String uri) {
		return mvc.delete().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer.apply(userId)).exchange();
	}

	public static void assertCode(MvcTestResult result, int status, String code) {
		assertThat(result).hasStatus(status).bodyJson().extractingPath("$.code").isEqualTo(code);
	}

	public static long id(MvcTestResult result, String path) {
		return ((Number)JsonPath.read(body(result), path)).longValue();
	}

	public static String body(MvcTestResult result) {
		try {
			return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
		} catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
