package com.moa.api.guild;

import static com.moa.support.GuildSteps.GUILDS;
import static com.moa.support.GuildSteps.assertCode;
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
import com.moa.support.GuildSteps;
import com.moa.support.PartyFixtures;

/**
 * 길드 초대와 수락 (specs/024-guild US4, contracts/guild-api.md "초대").
 */
class GuildInviteAcceptanceTest extends AcceptanceTest {

	private static final long OWNER = 10L;
	private static final long MANAGER = 11L;
	private static final long INVITEE = 12L;
	private static final long OTHER = 13L;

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
		partyFixtures.members(OWNER, MANAGER, INVITEE, OTHER);
		steps = new GuildSteps(mvc, userId -> bearer(userId, Role.USER.name()), jdbcTemplate);
	}

	@Test
	@DisplayName("US4-AC1 운영진이 회원 찾기로 찾은 회원을 초대하면 GUILD_INVITED가 가고 받은 초대에 초대한 회원과 함께 보인다")
	void inviteNotifiesAndLists() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MANAGER);
		steps.promote(guildId, OWNER, MANAGER);

		MvcTestResult search = steps.get(MANAGER, "/api/v1/members/search?nickname="
			+ PartyFixtures.displayName(INVITEE));
		assertThat(search).bodyJson().extractingPath("$.content[0].userId").isEqualTo((int)INVITEE);
		assertThat(steps.invite(guildId, MANAGER, INVITEE)).hasStatus(201);

		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_notification where user_id = ?"
			+ " and type = 'GUILD_INVITED' and link = '/my-guilds'", Long.class, INVITEE)).isOne();
		MvcTestResult mine = steps.get(INVITEE, GUILDS + "/me");
		assertThat(mine).bodyJson().extractingPath("$.invitations[0].guild.name").isEqualTo("공개 길드");
		assertThat(mine).bodyJson().extractingPath("$.invitations[0].inviter.displayName")
			.isEqualTo(PartyFixtures.displayName(MANAGER));
		assertThat(mine).bodyJson().extractingPath("$.invitations[0].expiresAt").isNotNull();
	}

	@Test
	@DisplayName("US4-AC2 초대 전용·승인 길드의 초대를 수락하면 곧바로 길드원이 되고 JOINED 안내가 남으며 그 길드의 대기 신청은 사라진다")
	void acceptJoins() {
		long hidden = steps.guild(OWNER, "비밀 길드", "INVITE_ONLY");
		long approval = steps.guild(OWNER, "승인 길드", "APPROVAL");
		long requestId = GuildSteps.id(steps.apply(approval, INVITEE, ""), "$.joinRequestId");

		MvcTestResult hiddenJoined = accept(INVITEE, steps.invitationId(hidden, OWNER, INVITEE));
		MvcTestResult approvalJoined = accept(INVITEE, steps.invitationId(approval, OWNER, INVITEE));

		assertThat(hiddenJoined).hasStatus(200).bodyJson().extractingPath("$.me.relation").isEqualTo("MEMBER");
		assertThat(approvalJoined).hasStatus(200).bodyJson().extractingPath("$.me.relation").isEqualTo("MEMBER");
		assertThat(steps.systemEvents(hidden)).containsExactly("JOINED");
		assertThat(steps.requestStatus(requestId)).isEqualTo("CANCELLED");
	}

	@Test
	@DisplayName("US4-AC3 초대를 거절하면 받은 초대에서 사라지고 초대한 쪽에는 알리지 않는다")
	void declineQuietly() {
		long guildId = steps.guild(OWNER, "비밀 길드", "INVITE_ONLY");
		long invitation = steps.invitationId(guildId, OWNER, INVITEE);

		assertThat(steps.post(INVITEE, GUILDS + "/invitations/" + invitation + "/decline", "")).hasStatus(204);

		assertThat(steps.get(INVITEE, GUILDS + "/me")).bodyJson().extractingPath("$.invitations").asArray().isEmpty();
		assertThat(steps.invitationStatus(invitation)).isEqualTo("DECLINED");
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_notification where user_id = ?", Long.class,
			OWNER)).isZero();
	}

	@Test
	@DisplayName("US4-AC4 길드원(역할 없음)이 초대하면 403 A602다")
	void memberCannotInvite() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MANAGER);

		assertCode(steps.invite(guildId, MANAGER, INVITEE), 403, "A602");
	}

	@Test
	@DisplayName("US4-AC5 이미 길드원이거나 대기 초대가 있는 회원을 다시 초대하면 409 B610이다")
	void duplicateInvite() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, MANAGER);
		steps.promote(guildId, OWNER, MANAGER);
		steps.join(guildId, OTHER);

		assertCode(steps.invite(guildId, OWNER, OTHER), 409, "B610");
		assertThat(steps.invite(guildId, OWNER, INVITEE)).hasStatus(201);
		assertCode(steps.invite(guildId, MANAGER, INVITEE), 409, "B610");
	}

	@Test
	@DisplayName("US4-AC6 내보내진 회원도 초대를 받아 수락하면 길드원이 되고 참가 제한이 사라진다")
	void bannedCanBeInvited() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		steps.join(guildId, INVITEE);
		assertThat(steps.delete(OWNER, GUILDS + "/" + guildId + "/members/" + INVITEE)).hasStatus(204);

		assertThat(accept(INVITEE, steps.invitationId(guildId, OWNER, INVITEE))).hasStatus(200);

		assertThat(steps.role(guildId, INVITEE)).isEqualTo("MEMBER");
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_guild_ban where guild_id = ? and user_id = ?",
			Long.class, guildId, INVITEE)).isZero();
	}

	@Test
	@DisplayName("US4-AC7 7일이 지났거나 해산한 길드의 초대는 받은 초대에 없고 수락하면 404 B609다")
	void expiredOrDisbanded() {
		long expiredGuild = steps.guild(OWNER, "오래된 초대", "INVITE_ONLY");
		long expired = steps.invitationId(expiredGuild, OWNER, INVITEE);
		jdbcTemplate.update("update tb_guild_invitation set expires_at = now(6) - interval 1 second where id = ?",
			expired);
		long disbandedGuild = steps.guild(OTHER, "사라질 길드", "INVITE_ONLY");
		long disbanded = steps.invitationId(disbandedGuild, OTHER, INVITEE);
		assertThat(steps.delete(OTHER, GUILDS + "/" + disbandedGuild)).hasStatus(204);

		assertThat(steps.get(INVITEE, GUILDS + "/me")).bodyJson().extractingPath("$.invitations").asArray().isEmpty();
		assertCode(accept(INVITEE, expired), 404, "B609");
		assertCode(accept(INVITEE, disbanded), 404, "B609");
		assertThat(steps.role(expiredGuild, INVITEE)).isNull();
	}

	@Test
	@DisplayName("US4-AC8 다른 회원에게 온 초대를 수락하거나 거절하면 404 R001이다")
	void othersInvitation() {
		long guildId = steps.guild(OWNER, "비밀 길드", "INVITE_ONLY");
		long invitation = steps.invitationId(guildId, OWNER, INVITEE);

		assertCode(accept(OTHER, invitation), 404, "R001");
		assertCode(steps.post(OTHER, GUILDS + "/invitations/" + invitation + "/decline", ""), 404, "R001");
		assertThat(steps.invitationStatus(invitation)).isEqualTo("PENDING");
	}

	@Test
	@DisplayName("US4-AC9 받은 회원이 24시간 안에 거절했으면 다시 초대할 때 409 B618이고 문구에 거절 이야기가 없으며, 지나면 초대된다")
	void reinviteAfterDeclineBlockedFor24Hours() {
		long guildId = steps.openGuild(OWNER, "공개 길드");
		long invitation = steps.invitationId(guildId, OWNER, INVITEE);
		assertThat(steps.post(INVITEE, GUILDS + "/invitations/" + invitation + "/decline", "")).hasStatus(204);

		MvcTestResult again = steps.invite(guildId, OWNER, INVITEE);

		assertCode(again, 409, "B618");
		assertThat(GuildSteps.body(again)).doesNotContain("거절");

		jdbcTemplate.update("update tb_guild_invitation set decided_at = decided_at - interval 25 hour where id = ?",
			invitation);
		assertThat(steps.invite(guildId, OWNER, INVITEE)).hasStatus(201);
	}

	private MvcTestResult accept(long userId, long invitationId) {
		return steps.post(userId, GUILDS + "/invitations/" + invitationId + "/accept", "{}");
	}
}
