package com.moa.api.guild;

import static com.moa.support.GuildSteps.GUILDS;
import static com.moa.support.GuildSteps.assertCode;
import static com.moa.support.GuildSteps.guildJson;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.CodeSeed;
import com.moa.support.GuildSteps;
import com.moa.support.PartyFixtures;

/**
 * 길드 만들기·찾기·가입, 길드와 채널 꾸리기, 나가기와 내 길드 (specs/024-guild US1, US2, US6, US7,
 * contracts/guild-api.md).
 */
class GuildAcceptanceTest extends AcceptanceTest {

	private static final long OWNER = 10L;
	private static final long MEMBER = 11L;
	private static final long OTHER = 12L;
	private static final long FOURTH = 13L;
	private static final long ADMIN = 20L;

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
		partyFixtures.members(OWNER, MEMBER, OTHER, FOURTH);
		partyFixtures.admin(ADMIN);
		steps = new GuildSteps(mvc, userId -> bearer(userId, Role.USER.name()), jdbcTemplate);
	}

	// ---------- US1 만들기 ----------

	@Test
	@DisplayName("US1-AC1 회원이 이름·소개·주 게임·참가 방식으로 길드를 만들면 길드장 1명과 \"일반\" 채널이 생긴다")
	void createGuild() {
		MvcTestResult result = steps.post(OWNER, GUILDS, guildJson(" 저녁 롤 ", "LOL", "APPROVAL"));

		assertThat(result).hasStatus(201);
		assertThat(result).bodyJson().extractingPath("$.name").isEqualTo("저녁 롤");
		assertThat(result).bodyJson().extractingPath("$.joinPolicy").isEqualTo("APPROVAL");
		assertThat(result).bodyJson().extractingPath("$.memberCount").isEqualTo(1);
		assertThat(result).bodyJson().extractingPath("$.owner.userId").isEqualTo((int)OWNER);
		assertThat(result).bodyJson().extractingPath("$.me.relation").isEqualTo("OWNER");
		assertThat(result).bodyJson().extractingPath("$.channels[*].name").asArray().containsExactly("일반");
		assertThat(result).bodyJson().extractingPath("$.members[0].role").isEqualTo("OWNER");
	}

	@Test
	@DisplayName("US1-AC2 이름이 2자 미만·20자 초과, 소개 500자 초과, 없는 게임이면 400 V001로 그 칸을 알려 준다")
	void invalidFields() {
		assertField(steps.post(OWNER, GUILDS, guildJson("가", "LOL", "OPEN")), "name");
		assertField(steps.post(OWNER, GUILDS, guildJson("가".repeat(21), "LOL", "OPEN")), "name");
		assertField(steps.post(OWNER, GUILDS, "{\"name\":\"소개 긴 길드\",\"description\":\"" + "가".repeat(501)
			+ "\",\"gameCode\":\"LOL\",\"joinPolicy\":\"OPEN\"}"), "description");
		assertCode(steps.post(OWNER, GUILDS, guildJson("없는 게임 길드", "NOPE", "OPEN")), 400, "V001");
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_guild", Long.class)).isZero();
	}

	@Test
	@DisplayName("US1-AC3 대소문자·앞뒤 공백만 다른 이름이 있으면 409 B601이다")
	void duplicateName() {
		steps.openGuild(OWNER, "Night Owls");

		assertCode(steps.post(MEMBER, GUILDS, guildJson("  night owls ", "LOL", "OPEN")), 409, "B601");
	}

	@Test
	@DisplayName("US1-AC4 이미 길드 5개에 속해 있으면 만들기가 409 B603이다")
	void createLimit() {
		for (int i = 1; i <= 5; i++) {
			steps.openGuild(OWNER, "길드" + i);
		}

		assertCode(steps.post(OWNER, GUILDS, guildJson("여섯째 길드", "LOL", "OPEN")), 409, "B603");
	}

	@Test
	@DisplayName("US1-AC5 로그인하지 않으면 401 A001, 관리자 계정은 만들기·가입·신청·초대 수락·내 길드가 403 A604다")
	void anonymousAndAdmin() {
		assertThat(mvc.post().uri(GUILDS).contentType(MediaType.APPLICATION_JSON)
			.content(guildJson("익명 길드", "LOL", "OPEN")).exchange()).hasStatus(401).bodyJson()
			.extractingPath("$.code").isEqualTo("A001");

		long open = steps.openGuild(OWNER, "공개 길드");
		long approval = steps.guild(MEMBER, "승인 길드", "APPROVAL");
		String admin = bearer(ADMIN, Role.ADMIN.name());
		List<MvcTestResult> results = List.of(
			mvc.post().uri(GUILDS).header(HttpHeaders.AUTHORIZATION, admin).contentType(MediaType.APPLICATION_JSON)
				.content(guildJson("관리자 길드", "LOL", "OPEN")).exchange(),
			mvc.post().uri(GUILDS + "/" + open + "/members").header(HttpHeaders.AUTHORIZATION, admin).exchange(),
			mvc.post().uri(GUILDS + "/" + approval + "/join-requests").header(HttpHeaders.AUTHORIZATION, admin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"\"}").exchange(),
			mvc.get().uri(GUILDS + "/me").header(HttpHeaders.AUTHORIZATION, admin).exchange());
		for (MvcTestResult result : results) {
			assertCode(result, 403, "A604");
		}
		assertThat(steps.memberCount(open)).isOne();
	}

	// ---------- US2 찾기·가입 ----------

	@Test
	@DisplayName("US2-AC1 길드 찾기는 로그인 없이 공개·승인 길드만 길드원 많은 순(같으면 최근 만든 순)으로 보인다")
	void listOrder() {
		long small = steps.openGuild(OWNER, "작은 길드");
		long big = steps.guild(MEMBER, "큰 길드", "APPROVAL");
		steps.join(small, FOURTH);
		steps.guild(OTHER, "숨은 길드", "INVITE_ONLY");
		long newer = steps.openGuild(FOURTH, "새 길드");
		jdbcTemplate.update("update tb_guild set member_count = 3 where id = ?", big);

		MvcTestResult result = mvc.get().uri(GUILDS + "?page=0&size=10").exchange();

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.content[*].id").asArray()
			.containsExactly((int)big, (int)small, (int)newer);
		assertThat(result).bodyJson().extractingPath("$.content[0].joinPolicy").isEqualTo("APPROVAL");
		assertThat(result).bodyJson().extractingPath("$.content[0].gameCode").isEqualTo("LOL");
		assertThat(result).bodyJson().extractingPath("$.content[0].description").isEqualTo("소개");
		assertThat(result).bodyJson().extractingPath("$.content[0].memberCount").isEqualTo(3);
	}

	@Test
	@DisplayName("US2-AC2 이름 일부와 게임으로 거르면 그 글자가 든, 그 게임의 길드만 보인다")
	void filter() {
		long lolNight = steps.guild(OWNER, "롤 야간반", "OPEN");
		assertThat(steps.post(MEMBER, GUILDS, guildJson("발로 야간반", "VALORANT", "OPEN"))).hasStatus(201);
		steps.openGuild(OTHER, "롤 주말반");

		MvcTestResult result = mvc.get().uri(GUILDS + "?name=야간&gameCode=LOL").exchange();

		assertThat(result).bodyJson().extractingPath("$.content[*].id").asArray().containsExactly((int)lolNight);
	}

	@Test
	@DisplayName("US2-AC3 공개 길드에 가입하면 바로 길드원이 되고 맨 앞 채널에 JOINED 안내가 남는다")
	void joinOpen() {
		long guildId = steps.openGuild(OWNER, "공개 길드");

		MvcTestResult result = steps.post(MEMBER, GUILDS + "/" + guildId + "/members", "");

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.me.relation").isEqualTo("MEMBER");
		assertThat(steps.memberCount(guildId)).isEqualTo(2);
		assertThat(steps.systemEvents(guildId)).containsExactly("JOINED");
		assertThat(jdbcTemplate.queryForObject("select channel_id from tb_guild_message where guild_id = ?",
			Long.class, guildId)).isEqualTo(steps.firstChannel(guildId));
	}

	@Test
	@DisplayName("US2-AC4 승인 길드에 한마디와 신청하면 대기로 남고 길드장·운영진에게 GUILD_APPLIED가 가며, 내 길드에서 보고 취소한다")
	void applyToApprovalGuild() {
		long guildId = steps.guild(OWNER, "승인 길드", "APPROVAL");
		steps.promote(guildId, OWNER, joinedByInvite(guildId, MEMBER));

		assertThat(steps.apply(guildId, OTHER, "저녁에 해요")).hasStatus(201);

		assertThat(steps.notifications(OWNER, "GUILD_APPLIED")).isOne();
		assertThat(steps.notifications(MEMBER, "GUILD_APPLIED")).isOne();
		MvcTestResult mine = steps.get(OTHER, GUILDS + "/me");
		assertThat(mine).bodyJson().extractingPath("$.joinRequests[0].guild.id").isEqualTo((int)guildId);
		assertThat(steps.get(OTHER, GUILDS + "/" + guildId)).bodyJson().extractingPath("$.me.relation")
			.isEqualTo("PENDING");

		assertThat(steps.delete(OTHER, GUILDS + "/" + guildId + "/join-requests/me")).hasStatus(204);
		assertThat(steps.get(OTHER, GUILDS + "/me")).bodyJson().extractingPath("$.joinRequests").asArray().isEmpty();
	}

	@Test
	@DisplayName("US2-AC5 정원이 찼으면 409 B602, 이미 길드 5개에 속하면 409 B603으로 가입이 거절된다")
	void fullOrLimit() {
		long full = steps.openGuild(OWNER, "꽉 찬 길드");
		jdbcTemplate.update("update tb_guild set member_count = 100 where id = ?", full);
		assertCode(steps.post(MEMBER, GUILDS + "/" + full + "/members", ""), 409, "B602");

		for (int i = 1; i <= 5; i++) {
			steps.openGuild(OTHER, "다른 길드" + i);
		}
		long open = steps.openGuild(MEMBER, "열린 길드");
		assertCode(steps.post(OTHER, GUILDS + "/" + open + "/members", ""), 409, "B603");
	}

	@Test
	@DisplayName("US2-AC6 그 길드에서 내보내진 회원은 가입·신청이 409 B605다")
	void bannedCannotJoin() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MEMBER);
		assertThat(steps.delete(OWNER, GUILDS + "/" + guildId + "/members/" + MEMBER)).hasStatus(204);

		assertCode(steps.post(MEMBER, GUILDS + "/" + guildId + "/members", ""), 409, "B605");
		assertThat(steps.put(OWNER, GUILDS + "/" + guildId, guildJson("공개 길드", "LOL", "APPROVAL")))
			.hasStatus(200);
		assertCode(steps.apply(guildId, MEMBER, ""), 409, "B605");
	}

	@Test
	@DisplayName("US2-AC7 초대 전용 길드는 길드원이 아니면 화면·가입·신청이 404 R001이다")
	void inviteOnlyIsHidden() {
		long guildId = steps.guild(OWNER, "비밀 길드", "INVITE_ONLY");

		assertCode(steps.get(MEMBER, GUILDS + "/" + guildId), 404, "R001");
		assertCode(mvc.get().uri(GUILDS + "/" + guildId).exchange(), 404, "R001");
		assertCode(steps.post(MEMBER, GUILDS + "/" + guildId + "/members", ""), 404, "R001");
		assertCode(steps.apply(guildId, MEMBER, ""), 404, "R001");
		assertThat(steps.get(OWNER, GUILDS + "/" + guildId)).hasStatus(200);
	}

	@Test
	@DisplayName("US2-AC8 로그인하지 않아도 공개·승인 길드의 정보와 길드원 목록을 보고, 채널은 보이지 않는다")
	void anonymousSeesGuild() {
		long guildId = steps.guild(OWNER, "승인 길드", "APPROVAL");

		MvcTestResult result = mvc.get().uri(GUILDS + "/" + guildId).exchange();

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.name").isEqualTo("승인 길드");
		assertThat(result).bodyJson().extractingPath("$.members[0].displayName")
			.isEqualTo(PartyFixtures.displayName(OWNER));
		assertThat(result).bodyJson().extractingPath("$.channels").asArray().isEmpty();
		assertThat(result).bodyJson().extractingPath("$.me.relation").isEqualTo("NONE");
	}

	// ---------- US6 길드와 채널 꾸리기 ----------

	@Test
	@DisplayName("US6-AC1 길드장이 정보를 고치면 길드 찾기에 보이고, 승인에서 다른 방식으로 바꾸면 대기 신청이 CANCELLED된다")
	void modifyGuild() {
		long guildId = steps.guild(OWNER, "옛 이름", "APPROVAL");
		long requestId = GuildSteps.id(steps.apply(guildId, MEMBER, ""), "$.joinRequestId");

		MvcTestResult result = steps.put(OWNER, GUILDS + "/" + guildId, guildJson("새 이름", "VALORANT", "OPEN"));

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.name").isEqualTo("새 이름");
		assertThat(steps.requestStatus(requestId)).isEqualTo("CANCELLED");
		assertThat(mvc.get().uri(GUILDS + "?name=새").exchange()).bodyJson().extractingPath("$.content[0].gameCode")
			.isEqualTo("VALORANT");
	}

	@Test
	@DisplayName("US6-AC2 길드장·운영진이 1~20자 채널을 더하면 채널 목록 끝에 생긴다")
	void addChannel() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MEMBER);
		steps.promote(guildId, OWNER, MEMBER);

		assertThat(steps.post(MEMBER, GUILDS + "/" + guildId + "/channels", "{\"name\":\"내전\"}")).hasStatus(201);
		assertCode(steps.post(OWNER, GUILDS + "/" + guildId + "/channels", "{\"name\":\"\"}"), 400, "V001");
		assertCode(steps.post(OWNER, GUILDS + "/" + guildId + "/channels",
			"{\"name\":\"" + "가".repeat(21) + "\"}"), 400, "V001");

		assertThat(steps.get(OWNER, GUILDS + "/" + guildId)).bodyJson().extractingPath("$.channels[*].name")
			.asArray().containsExactly("일반", "내전");
	}

	@Test
	@DisplayName("US6-AC3 채널이 20개면 409 B612, 같은 이름 채널은 409 B613이다")
	void channelLimitAndName() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		assertCode(steps.post(OWNER, GUILDS + "/" + guildId + "/channels", "{\"name\":\" 일반 \"}"), 409, "B613");
		for (int i = 2; i <= 20; i++) {
			assertThat(steps.post(OWNER, GUILDS + "/" + guildId + "/channels", "{\"name\":\"채널" + i + "\"}"))
				.hasStatus(201);
		}

		assertCode(steps.post(OWNER, GUILDS + "/" + guildId + "/channels", "{\"name\":\"스물하나\"}"), 409, "B612");
	}

	@Test
	@DisplayName("US6-AC4 채널 이름을 바꾸고 지우면 지운 채널의 메시지는 볼 수 없고, 하나 남은 채널은 409 B614다")
	void renameAndDeleteChannel() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		long general = steps.firstChannel(guildId);
		MvcTestResult created = steps.post(OWNER, GUILDS + "/" + guildId + "/channels", "{\"name\":\"잡담\"}");
		long chat = GuildSteps.id(created, "$.id");
		assertThat(steps.send(guildId, chat, OWNER, "안녕")).hasStatus(201);

		assertThat(steps.put(OWNER, GUILDS + "/" + guildId + "/channels/" + chat, "{\"name\":\"수다\"}"))
			.bodyJson().extractingPath("$.name").isEqualTo("수다");
		assertThat(steps.delete(OWNER, GUILDS + "/" + guildId + "/channels/" + chat)).hasStatus(204);

		assertCode(steps.get(OWNER, GUILDS + "/" + guildId + "/channels/" + chat + "/messages"), 404, "R001");
		assertCode(steps.delete(OWNER, GUILDS + "/" + guildId + "/channels/" + general), 409, "B614");
	}

	@Test
	@DisplayName("US6-AC5 해산하면 길드 찾기·내 길드·길드 화면에서 사라지고 길드원과 대기 신청자에게 GUILD_DISBANDED가 가며 초대는 쓸 수 없다")
	void disband() {
		long guildId = steps.guild(OWNER, "승인 길드", "APPROVAL");
		joinedByInvite(guildId, MEMBER);
		steps.apply(guildId, OTHER, "");
		long invitation = steps.invitationId(guildId, OWNER, FOURTH);

		assertThat(steps.delete(OWNER, GUILDS + "/" + guildId)).hasStatus(204);

		assertThat(mvc.get().uri(GUILDS).exchange()).bodyJson().extractingPath("$.content").asArray().isEmpty();
		assertCode(steps.get(MEMBER, GUILDS + "/" + guildId), 404, "R001");
		assertThat(steps.get(MEMBER, GUILDS + "/me")).bodyJson().extractingPath("$.guilds").asArray().isEmpty();
		assertThat(steps.notifications(MEMBER, "GUILD_DISBANDED")).isOne();
		assertThat(steps.notifications(OTHER, "GUILD_DISBANDED")).isOne();
		assertThat(steps.notifications(OWNER, "GUILD_DISBANDED")).isZero();
		assertThat(steps.get(FOURTH, GUILDS + "/me")).bodyJson().extractingPath("$.invitations").asArray().isEmpty();
		assertCode(steps.post(FOURTH, GUILDS + "/invitations/" + invitation + "/accept", "{}"), 409, "B609");
	}

	@Test
	@DisplayName("US6-AC6 운영진·길드원이 정보를 고치거나 해산하면 403 A601이고, 길드원은 채널을 만들 수 없다(403 A602)")
	void onlyOwnerManagesGuild() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MEMBER);
		steps.join(guildId, OTHER);
		steps.promote(guildId, OWNER, MEMBER);

		for (long userId : new long[] {MEMBER, OTHER}) {
			assertCode(steps.put(userId, GUILDS + "/" + guildId, guildJson("빼앗은 길드", "LOL", "OPEN")), 403, "A601");
			assertCode(steps.delete(userId, GUILDS + "/" + guildId), 403, "A601");
		}
		assertCode(steps.post(OTHER, GUILDS + "/" + guildId + "/channels", "{\"name\":\"몰래\"}"), 403, "A602");
	}

	// ---------- US7 나가기, 내 길드 ----------

	@Test
	@DisplayName("US7-AC1 내 길드에 받은 초대, 속한 길드(내 역할, 길드원 수), 대기 신청이 함께 보인다")
	void myGuilds() {
		long owned = steps.openGuild(MEMBER, "내가 만든 길드");
		long joined = steps.openGuild(OWNER, "들어간 길드");
		steps.join(joined, MEMBER);
		long approval = steps.guild(OTHER, "신청한 길드", "APPROVAL");
		steps.apply(approval, MEMBER, "");
		long inviting = steps.guild(FOURTH, "초대한 길드", "INVITE_ONLY");
		steps.invitationId(inviting, FOURTH, MEMBER);

		MvcTestResult result = steps.get(MEMBER, GUILDS + "/me");

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.guilds[*].id").asArray()
			.containsExactly((int)owned, (int)joined);
		assertThat(result).bodyJson().extractingPath("$.guilds[*].myRole").asArray()
			.containsExactly("OWNER", "MEMBER");
		assertThat(result).bodyJson().extractingPath("$.guilds[1].memberCount").isEqualTo(2);
		assertThat(result).bodyJson().extractingPath("$.joinRequests[0].guild.id").isEqualTo((int)approval);
		assertThat(result).bodyJson().extractingPath("$.invitations[0].guild.id").isEqualTo((int)inviting);
		assertThat(result).bodyJson().extractingPath("$.invitations[0].inviter.userId").isEqualTo((int)FOURTH);
	}

	@Test
	@DisplayName("US7-AC2 운영진·길드원이 나가면 빠지고 맨 앞 채널에 LEFT 안내가 남는다")
	void leave() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MEMBER);
		steps.join(guildId, OTHER);
		steps.promote(guildId, OWNER, MEMBER);

		assertThat(steps.delete(MEMBER, GUILDS + "/" + guildId + "/members/me")).hasStatus(204);
		assertThat(steps.delete(OTHER, GUILDS + "/" + guildId + "/members/me")).hasStatus(204);

		assertThat(steps.memberCount(guildId)).isOne();
		assertThat(steps.role(guildId, MEMBER)).isNull();
		assertThat(steps.systemEvents(guildId)).endsWith("LEFT", "LEFT");
	}

	@Test
	@DisplayName("US7-AC3 다른 길드원이 있는 길드의 길드장이 나가면 409 B611이다")
	void ownerCannotLeave() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MEMBER);

		assertCode(steps.delete(OWNER, GUILDS + "/" + guildId + "/members/me"), 409, "B611");
		assertThat(steps.role(guildId, OWNER)).isEqualTo("OWNER");
	}

	@Test
	@DisplayName("US7-AC4 혼자 남은 길드장이 나가면 길드가 해산한다")
	void lastOwnerLeaves() {
		long guildId = steps.openGuild(OWNER, "혼자 길드");

		assertThat(steps.delete(OWNER, GUILDS + "/" + guildId + "/members/me")).hasStatus(204);

		assertThat(jdbcTemplate.queryForObject("select deleted_at is not null from tb_guild where id = ?",
			Boolean.class, guildId)).isTrue();
		assertCode(mvc.get().uri(GUILDS + "/" + guildId).exchange(), 404, "R001");
	}

	// ---------- 도우미 ----------

	/** 승인·초대 전용 길드에 길드장의 초대로 들인다. 들인 회원 ID */
	private long joinedByInvite(long guildId, long userId) {
		long invitation = steps.invitationId(guildId, OWNER, userId);
		assertThat(steps.post(userId, GUILDS + "/invitations/" + invitation + "/accept", "{}")).hasStatus(200);
		return userId;
	}

	private static void assertField(MvcTestResult result, String field) {
		assertThat(result).hasStatus(400);
		assertThat(JsonPath.<List<String>>read(GuildSteps.body(result), "$.errors[*].field")).contains(field);
	}
}
