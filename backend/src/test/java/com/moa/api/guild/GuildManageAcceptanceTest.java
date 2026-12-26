package com.moa.api.guild;

import static com.moa.api.guild.GuildChatAcceptanceTest.nextOfType;
import static com.moa.api.guild.GuildChatAcceptanceTest.payload;
import static com.moa.api.guild.GuildChatAcceptanceTest.topic;
import static com.moa.support.GuildSteps.GUILDS;
import static com.moa.support.GuildSteps.assertCode;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.concurrent.BlockingQueue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.moa.common.security.Role;
import com.moa.support.CodeSeed;
import com.moa.support.GuildSteps;
import com.moa.support.PartyFixtures;
import com.moa.support.RealtimeAcceptanceTest;

/**
 * 신청 받기와 길드원 관리 (specs/024-guild US5, contracts/guild-api.md "길드원", "가입 신청").
 * US5-AC7(내보내진 화면)이 STOMP 개인 큐를 보므로 실시간 인수 테스트 바탕을 쓴다.
 */
class GuildManageAcceptanceTest extends RealtimeAcceptanceTest {

	private static final long OWNER = 10L;
	private static final long MANAGER = 11L;
	private static final long MEMBER = 12L;
	private static final long APPLICANT = 13L;
	private static final long SECOND = 14L;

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
		partyFixtures.members(OWNER, MANAGER, MEMBER, APPLICANT, SECOND);
		steps = new GuildSteps(mvc, userId -> bearer(userId, Role.USER.name()), jdbcTemplate);
	}

	@Test
	@DisplayName("US5-AC1 길드장·운영진은 대기 신청을 회원·한마디·신청 시각과 함께 신청순으로 본다")
	void pendingRequests() {
		long guildId = approvalGuildWithManager();
		steps.apply(guildId, APPLICANT, "저녁에 해요");
		steps.apply(guildId, SECOND, "");

		for (long userId : new long[] {OWNER, MANAGER}) {
			MvcTestResult result = steps.get(userId, GUILDS + "/" + guildId + "/join-requests");
			assertThat(result).hasStatus(200);
			assertThat(result).bodyJson().extractingPath("$[*].user.userId").asArray()
				.containsExactly((int)APPLICANT, (int)SECOND);
			assertThat(result).bodyJson().extractingPath("$[0].message").isEqualTo("저녁에 해요");
			assertThat(result).bodyJson().extractingPath("$[0].appliedAt").isNotNull();
		}
		assertThat(steps.get(OWNER, GUILDS + "/" + guildId)).bodyJson().extractingPath("$.pendingRequestCount")
			.isEqualTo(2);
	}

	@Test
	@DisplayName("US5-AC2 운영진이 받으면 길드원이 되고 GUILD_APPROVED, 거절하면 GUILD_REJECTED가 가며 거절된 회원은 그날 다시 신청할 수 없다")
	void approveAndReject() {
		long guildId = approvalGuildWithManager();
		long approved = GuildSteps.id(steps.apply(guildId, APPLICANT, ""), "$.joinRequestId");
		long rejected = GuildSteps.id(steps.apply(guildId, SECOND, ""), "$.joinRequestId");

		assertThat(steps.post(MANAGER, GUILDS + "/" + guildId + "/join-requests/" + approved + "/approve", ""))
			.hasStatus(200);
		assertThat(steps.post(MANAGER, GUILDS + "/" + guildId + "/join-requests/" + rejected + "/reject", ""))
			.hasStatus(204);

		assertThat(steps.role(guildId, APPLICANT)).isEqualTo("MEMBER");
		assertThat(steps.notifications(APPLICANT, "GUILD_APPROVED")).isOne();
		assertThat(steps.requestStatus(rejected)).isEqualTo("REJECTED");
		assertThat(steps.notifications(SECOND, "GUILD_REJECTED")).isOne();
		assertCode(steps.apply(guildId, SECOND, ""), 409, "B608");

		jdbcTemplate.update("update tb_guild_join_request set decided_at = decided_at - interval 1 day where id = ?",
			rejected);
		assertThat(steps.apply(guildId, SECOND, "다시요")).hasStatus(201);
	}

	@Test
	@DisplayName("US5-AC3 길드장이 길드원을 운영진으로 올리고 내리면 역할이 바뀌고 GUILD_ROLE_CHANGED가 간다")
	void changeRole() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MEMBER);

		steps.promote(guildId, OWNER, MEMBER);
		assertThat(steps.role(guildId, MEMBER)).isEqualTo("MANAGER");
		assertThat(steps.put(OWNER, GUILDS + "/" + guildId + "/members/" + MEMBER + "/role", "{\"role\":\"MEMBER\"}"))
			.hasStatus(200);

		assertThat(steps.role(guildId, MEMBER)).isEqualTo("MEMBER");
		assertThat(steps.notifications(MEMBER, "GUILD_ROLE_CHANGED")).isEqualTo(2);
		assertThat(steps.systemEvents(guildId)).contains("ROLE_CHANGED");
	}

	@Test
	@DisplayName("US5-AC4 운영진이 길드원을 내보내면 빠지고 GUILD_KICKED가 가며, 운영진·길드장은 내보낼 수 없고(403 A605) 길드장은 운영진도 내보낸다")
	void kick() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MANAGER);
		steps.join(guildId, SECOND);
		steps.join(guildId, MEMBER);
		steps.promote(guildId, OWNER, MANAGER);
		steps.promote(guildId, OWNER, SECOND);

		assertThat(steps.delete(MANAGER, GUILDS + "/" + guildId + "/members/" + MEMBER)).hasStatus(204);
		assertThat(steps.role(guildId, MEMBER)).isNull();
		assertThat(steps.notifications(MEMBER, "GUILD_KICKED")).isOne();
		assertThat(steps.systemEvents(guildId)).contains("KICKED");

		assertCode(steps.delete(MANAGER, GUILDS + "/" + guildId + "/members/" + SECOND), 403, "A605");
		assertCode(steps.delete(MANAGER, GUILDS + "/" + guildId + "/members/" + OWNER), 403, "A605");
		assertThat(steps.delete(OWNER, GUILDS + "/" + guildId + "/members/" + SECOND)).hasStatus(204);
	}

	@Test
	@DisplayName("US5-AC5 길드장을 넘기면 그 회원이 길드장, 나는 운영진이 되고 새 길드장에게 GUILD_OWNER_CHANGED가 간다")
	void transferOwner() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MEMBER);

		MvcTestResult result = steps.post(OWNER, GUILDS + "/" + guildId + "/owner", "{\"userId\":" + MEMBER + "}");

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.owner.userId").isEqualTo((int)MEMBER);
		assertThat(steps.role(guildId, MEMBER)).isEqualTo("OWNER");
		assertThat(steps.role(guildId, OWNER)).isEqualTo("MANAGER");
		assertThat(steps.notifications(MEMBER, "GUILD_OWNER_CHANGED")).isOne();
		assertThat(steps.systemEvents(guildId)).contains("OWNER_CHANGED");
	}

	@Test
	@DisplayName("US5-AC6 길드원(역할 없음)이 신청을 받거나 내보내거나 역할을 바꾸면 403이다")
	void memberCannotManage() {
		long guildId = steps.guild(OWNER, "승인 길드", "APPROVAL");
		joinByInvite(guildId, MEMBER);
		joinByInvite(guildId, SECOND);
		long requestId = GuildSteps.id(steps.apply(guildId, APPLICANT, ""), "$.joinRequestId");

		assertCode(steps.get(MEMBER, GUILDS + "/" + guildId + "/join-requests"), 403, "A602");
		assertCode(steps.post(MEMBER, GUILDS + "/" + guildId + "/join-requests/" + requestId + "/approve", ""),
			403, "A602");
		assertCode(steps.delete(MEMBER, GUILDS + "/" + guildId + "/members/" + SECOND), 403, "A602");
		assertCode(steps.put(MEMBER, GUILDS + "/" + guildId + "/members/" + SECOND + "/role",
			"{\"role\":\"MANAGER\"}"), 403, "A601");
		assertThat(steps.requestStatus(requestId)).isEqualTo("PENDING");
	}

	@Test
	@DisplayName("US5-AC7 내보내진 회원의 개인 주소에 KICKED가 오고 길드 구독이 끊긴다")
	void kickedIsDelivered() throws Exception {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MEMBER);
		StompSession session = connected(MEMBER, Role.USER.name());
		BlockingQueue<Map<String, Object>> guildTopic = subscribe(session, topic(guildId));
		BlockingQueue<Map<String, Object>> myQueue = subscribe(session, "/user/queue/guilds");

		assertThat(steps.delete(OWNER, GUILDS + "/" + guildId + "/members/" + MEMBER)).hasStatus(204);

		Map<String, Object> kicked = nextOfType(myQueue, "KICKED");
		assertThat(kicked).containsEntry("guildId", (int)guildId);
		guildTopic.clear();
		assertThat(steps.send(guildId, steps.firstChannel(guildId), OWNER, "내보낸 뒤")).hasStatus(201);
		assertThat(quiet(guildTopic)).isTrue();
		assertThat(payload(kicked, "payload")).containsEntry("guildId", (int)guildId);
		session.disconnect();
	}

	// ---------- 도우미 ----------

	/** 길드장 OWNER, 운영진 MANAGER인 승인 길드 */
	private long approvalGuildWithManager() {
		long guildId = steps.guild(OWNER, "승인 길드", "APPROVAL");
		joinByInvite(guildId, MANAGER);
		steps.promote(guildId, OWNER, MANAGER);
		return guildId;
	}

	private void joinByInvite(long guildId, long userId) {
		long invitation = steps.invitationId(guildId, OWNER, userId);
		assertThat(steps.post(userId, GUILDS + "/invitations/" + invitation + "/accept", "{}")).hasStatus(200);
	}
}
