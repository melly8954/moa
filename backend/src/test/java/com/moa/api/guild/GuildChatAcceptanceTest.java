package com.moa.api.guild;

import static com.moa.support.GuildSteps.GUILDS;
import static com.moa.support.GuildSteps.assertCode;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.moa.common.security.Role;
import com.moa.support.CodeSeed;
import com.moa.support.GuildSteps;
import com.moa.support.PartyFixtures;
import com.moa.support.RealtimeAcceptanceTest;

/**
 * 길드 채널 채팅과 실시간 (specs/024-guild US3, contracts/guild-api.md "채널과 채팅", contracts/guild-realtime.md).
 * 저장은 HTTP로, 전달은 STOMP 구독으로 본다.
 */
class GuildChatAcceptanceTest extends RealtimeAcceptanceTest {

	private static final long OWNER = 10L;
	private static final long MEMBER = 11L;
	private static final long OUTSIDER = 12L;
	private static final long JOINER = 13L;

	@Autowired
	private CodeSeed codeSeed;

	@Autowired
	private PartyFixtures partyFixtures;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private GuildSteps steps;

	@BeforeEach
	void setUp() {
		codeSeed.restore();
		partyFixtures.members(OWNER, MEMBER, OUTSIDER, JOINER);
		steps = new GuildSteps(mvc, userId -> bearer(userId, Role.USER.name()), jdbcTemplate);
	}

	@Test
	@DisplayName("US3-AC1 한 길드원이 채널에 보내면 다른 길드원의 길드 구독에 보낸 사람·내용·시각과 함께 MESSAGE가 온다")
	void messageIsDelivered() throws Exception {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MEMBER);
		long channel = steps.firstChannel(guildId);
		StompSession session = connected(MEMBER, Role.USER.name());
		BlockingQueue<Map<String, Object>> topic = subscribe(session, topic(guildId));

		assertThat(steps.send(guildId, channel, OWNER, "오늘 9시")).hasStatus(201);

		Map<String, Object> event = nextOfType(topic, "MESSAGE");
		assertThat(event).containsEntry("guildId", (int)guildId).containsKey("occurredAt");
		Map<String, Object> payload = payload(event, "payload");
		assertThat(payload).containsEntry("type", "CHAT").containsEntry("content", "오늘 9시")
			.containsEntry("channelId", (int)channel).containsKey("sentAt");
		assertThat(payload(payload, "sender")).containsEntry("userId", (int)OWNER)
			.containsEntry("displayName", PartyFixtures.displayName(OWNER));
		session.disconnect();
	}

	@Test
	@DisplayName("US3-AC2 새로 들어온 길드원은 마지막 50개부터 받고, before로 더 오래된 대화를 불러온다")
	void historyPages() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		long channel = steps.firstChannel(guildId);
		// API로 55개를 보내면 도배 막기(US3-AC8)에 걸려 표에 바로 넣는다
		steps.chatMessages(guildId, channel, OWNER, 55);
		steps.join(guildId, JOINER);
		String messages = GUILDS + "/" + guildId + "/channels/" + channel + "/messages";

		MvcTestResult latest = steps.get(JOINER, messages);

		assertThat(latest).hasStatus(200);
		assertThat(latest).bodyJson().extractingPath("$.items.length()").isEqualTo(50);
		assertThat(latest).bodyJson().extractingPath("$.hasMore").isEqualTo(true);
		assertThat(latest).bodyJson().extractingPath("$.items[49].systemEvent").isEqualTo("JOINED");
		long oldest = GuildSteps.id(latest, "$.items[0].id");
		MvcTestResult older = steps.get(JOINER, messages + "?before=" + oldest);
		assertThat(older).bodyJson().extractingPath("$.items[*].content").asArray()
			.containsExactly("메시지1", "메시지2", "메시지3", "메시지4", "메시지5", "메시지6");
		assertThat(older).bodyJson().extractingPath("$.hasMore").isEqualTo(false);
	}

	@Test
	@DisplayName("US3-AC3 보지 않는 채널의 메시지도 길드 구독에 그 채널 ID와 함께 온다 (화면이 그 채널에 새 메시지 표시를 붙인다)")
	void otherChannelMessageCarriesChannel() throws Exception {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MEMBER);
		long second = GuildSteps.id(steps.post(OWNER, GUILDS + "/" + guildId + "/channels", "{\"name\":\"내전\"}"),
			"$.id");
		StompSession session = connected(MEMBER, Role.USER.name());
		BlockingQueue<Map<String, Object>> topic = subscribe(session, topic(guildId));

		assertThat(steps.send(guildId, second, OWNER, "내전 모집")).hasStatus(201);

		assertThat(payload(nextOfType(topic, "MESSAGE"), "payload")).containsEntry("channelId", (int)second);
		session.disconnect();
	}

	@Test
	@DisplayName("US3-AC4 길드원이 아니면(내보내진 회원, 신청 대기 중 포함) 채널을 읽거나 보내면 403 A603이다")
	void outsidersAreBlocked() {
		long guildId = steps.guild(OWNER, "승인 길드", "APPROVAL");
		long channel = steps.firstChannel(guildId);
		steps.apply(guildId, OUTSIDER, "");
		long invitation = steps.invitationId(guildId, OWNER, MEMBER);
		assertThat(steps.post(MEMBER, GUILDS + "/invitations/" + invitation + "/accept", "{}")).hasStatus(200);
		assertThat(steps.delete(OWNER, GUILDS + "/" + guildId + "/members/" + MEMBER)).hasStatus(204);
		String messages = GUILDS + "/" + guildId + "/channels/" + channel + "/messages";

		for (long userId : new long[] {OUTSIDER, MEMBER, JOINER}) {
			assertCode(steps.get(userId, messages), 403, "A603");
			assertCode(steps.send(guildId, channel, userId, "몰래"), 403, "A603");
		}
	}

	@Test
	@DisplayName("US3-AC5 빈 메시지나 1000자를 넘는 메시지는 400 V001이고 저장되지 않는다")
	void invalidMessage() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		long channel = steps.firstChannel(guildId);

		assertCode(steps.send(guildId, channel, OWNER, "   "), 400, "V001");
		assertCode(steps.send(guildId, channel, OWNER, "가".repeat(1001)), 400, "V001");
		assertThat(steps.send(guildId, channel, OWNER, "가".repeat(1000))).hasStatus(201);

		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_guild_message where guild_id = ?", Long.class,
			guildId)).isOne();
	}

	@Test
	@DisplayName("US3-AC6 누가 가입하면 보고 있는 길드원에게 JOINED 안내 MESSAGE와 바뀐 목록의 MEMBERS_CHANGED가 온다")
	void membershipChangeIsDelivered() throws Exception {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MEMBER);
		StompSession session = connected(OWNER, Role.USER.name());
		BlockingQueue<Map<String, Object>> topic = subscribe(session, topic(guildId));

		steps.join(guildId, JOINER);

		Map<String, Object> notice = payload(nextOfType(topic, "MESSAGE"), "payload");
		assertThat(notice).containsEntry("type", "SYSTEM").containsEntry("systemEvent", "JOINED");
		assertThat(payload(notice, "subject")).containsEntry("userId", (int)JOINER);
		Map<String, Object> members = payload(nextOfType(topic, "MEMBERS_CHANGED"), "payload");
		assertThat(members).containsEntry("memberCount", 3).containsEntry("ownerUserId", (int)OWNER);
		assertThat(JsonPath.<List<Integer>>read(members, "$.members[*].userId"))
			.containsExactly((int)OWNER, (int)MEMBER, (int)JOINER);
		session.disconnect();
	}

	@Test
	@DisplayName("US3-AC7 다시 이어진 화면은 after로 끊긴 동안 온 메시지를 빠짐없이 받는다")
	void refillAfterReconnect() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MEMBER);
		long channel = steps.firstChannel(guildId);
		long seen = GuildSteps.id(steps.send(guildId, channel, OWNER, "끊기 전"), "$.id");
		for (int i = 1; i <= 3; i++) {
			assertThat(steps.send(guildId, channel, OWNER, "끊긴 동안" + i)).hasStatus(201);
		}

		MvcTestResult missed = steps.get(MEMBER,
			GUILDS + "/" + guildId + "/channels/" + channel + "/messages?after=" + seen + "&size=2");
		MvcTestResult rest = steps.get(MEMBER, GUILDS + "/" + guildId + "/channels/" + channel + "/messages?after="
			+ GuildSteps.id(missed, "$.items[1].id") + "&size=2");

		assertThat(missed).bodyJson().extractingPath("$.items[*].content").asArray()
			.containsExactly("끊긴 동안1", "끊긴 동안2");
		assertThat(missed).bodyJson().extractingPath("$.hasMore").isEqualTo(true);
		assertThat(rest).bodyJson().extractingPath("$.items[*].content").asArray().containsExactly("끊긴 동안3");
		assertThat(rest).bodyJson().extractingPath("$.hasMore").isEqualTo(false);
	}

	@Test
	@DisplayName("US3-AC8 한 길드에 5초 안에 5개를 보내면(채널이 달라도) 6번째는 429 B617이고, 5초가 지나면 다시 보낸다")
	void floodIsLimitedPerGuild() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MEMBER);
		long general = steps.firstChannel(guildId);
		long other = GuildSteps.id(steps.post(OWNER, GUILDS + "/" + guildId + "/channels", "{\"name\":\"잡담\"}"),
			"$.id");
		for (int i = 1; i <= 3; i++) {
			assertThat(steps.send(guildId, general, OWNER, "일반" + i)).hasStatus(201);
		}
		for (int i = 1; i <= 2; i++) {
			assertThat(steps.send(guildId, other, OWNER, "잡담" + i)).hasStatus(201);
		}

		assertCode(steps.send(guildId, other, OWNER, "여섯 번째"), 429, "B617");
		// 다른 길드원은 따로 센다
		assertThat(steps.send(guildId, general, MEMBER, "저는 괜찮죠")).hasStatus(201);
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_guild_message where guild_id = ? and "
			+ "sender_user_id = ?", Long.class, guildId, OWNER)).isEqualTo(5L);

		steps.ageMessages(guildId, OWNER, 6);
		assertThat(steps.send(guildId, general, OWNER, "5초 뒤")).hasStatus(201);
	}

	// ---------- 도우미 ----------

	/** 이 종류의 이벤트가 올 때까지 다른 이벤트는 건너뛴다. 5초 안에 오지 않으면 실패한다 */
	static Map<String, Object> nextOfType(BlockingQueue<Map<String, Object>> queue, String type)
		throws InterruptedException {
		long deadline = System.currentTimeMillis() + 5000;
		while (System.currentTimeMillis() < deadline) {
			Map<String, Object> event = queue.poll(deadline - System.currentTimeMillis(), TimeUnit.MILLISECONDS);
			if (event != null && type.equals(event.get("type"))) {
				return event;
			}
		}
		throw new AssertionError(type + " 이벤트가 오지 않았습니다");
	}

	@SuppressWarnings("unchecked")
	static Map<String, Object> payload(Map<String, Object> map, String key) {
		return (Map<String, Object>)map.get(key);
	}

	static String topic(long guildId) {
		return "/topic/guilds/" + guildId;
	}
}
