package com.moa.api.party;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.moa.support.AcceptanceTest;
import com.moa.support.CodeSeed;
import com.moa.support.PartyFixtures;

/**
 * 회원 직접 초대와 수락 (specs/008-party US11, contracts/party-api.md "회원 초대", FR-032·FR-033).
 */
class PartyMemberInviteAcceptanceTest extends AcceptanceTest {

	private static final String PARTIES = "/api/v1/parties";
	private static final long HOST = 10L;
	private static final long GUEST = 11L;
	private static final long OTHER = 12L;
	private static final long ADMIN = 20L;

	@Autowired
	private CodeSeed codeSeed;

	@Autowired
	private PartyFixtures partyFixtures;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private String host;
	private String guest;
	private String other;

	@BeforeEach
	void setUp() {
		codeSeed.restore();
		partyFixtures.members(HOST, GUEST, OTHER);
		partyFixtures.admin(ADMIN);
		host = bearer(HOST, "USER");
		guest = bearer(GUEST, "USER");
		other = bearer(OTHER, "USER");
	}

	@Test
	@DisplayName("US11-AC1 방장이 회원 찾기로 찾은 회원을 초대하면 PARTY_INVITED 알림이 가고 받은 초대에 보인다")
	void inviteNotifiesAndListsInvitation() {
		long partyId = partyFixtures.approvalParty(HOST, 4);

		MvcTestResult search = get(host, "/api/v1/members/search?nickname=" + PartyFixtures.displayName(GUEST));
		assertThat(search).hasStatus(200);
		assertThat(search).bodyJson().extractingPath("$.content[0].userId").isEqualTo((int)GUEST);
		assertThat(body(search)).doesNotContain("loginId");

		assertThat(invite(host, partyId, GUEST)).hasStatus(201);

		assertThat(jdbcTemplate.queryForObject(
			"select count(*) from tb_notification where user_id = ? and type = 'PARTY_INVITED' and link = '/my-party'",
			Long.class, GUEST)).isOne();
		MvcTestResult mine = get(guest, PARTIES + "/me");
		assertThat(mine).hasStatus(200);
		assertThat(mine).bodyJson().extractingPath("$.invitations[0].party.id").isEqualTo((int)partyId);
		assertThat(mine).bodyJson().extractingPath("$.invitations[0].inviter.displayName")
			.isEqualTo(PartyFixtures.displayName(HOST));
	}

	@Test
	@DisplayName("US11-AC2 승인 파티의 초대를 수락하면 신청 없이 멤버가 되고, 다른 대기 신청과 받은 초대는 사라진다")
	void acceptBecomesMemberAndCancelsOthers() {
		long partyId = partyFixtures.approvalParty(HOST, 4);
		long otherParty = partyFixtures.approvalParty(OTHER, 4);
		long requestId = partyFixtures.pendingRequest(otherParty, GUEST);
		long otherInvitation = invitationId(invite(other, otherParty, GUEST));
		long invitation = invitationId(invite(host, partyId, GUEST));

		MvcTestResult accepted = accept(guest, invitation);

		assertThat(accepted).hasStatus(200);
		assertThat(accepted).bodyJson().extractingPath("$.me.relation").isEqualTo("MEMBER");
		assertThat(partyFixtures.memberCount(partyId)).isEqualTo(2);
		assertThat(partyFixtures.systemEvents(partyId)).contains("JOINED");
		assertThat(partyFixtures.requestStatus(requestId)).isEqualTo("CANCELLED");
		assertThat(invitationStatus(invitation)).isEqualTo("ACCEPTED");
		assertThat(invitationStatus(otherInvitation)).isEqualTo("CANCELLED");
	}

	@Test
	@DisplayName("US11-AC3 초대를 거절하면 받은 초대에서 사라지고, 초대한 회원에게는 알림이 없다")
	void declineRemovesWithoutNotifying() {
		long partyId = partyFixtures.privateParty(HOST, 4);
		long invitation = invitationId(invite(host, partyId, GUEST));

		assertThat(post(guest, PARTIES + "/invitations/" + invitation + "/decline", "")).hasStatus(204);

		assertThat(get(guest, PARTIES + "/me")).bodyJson().extractingPath("$.invitations").asArray().isEmpty();
		assertThat(partyFixtures.memberCount(partyId)).isOne();
		assertThat(jdbcTemplate.queryForObject("select count(*) from tb_notification where user_id = ?", Long.class,
			HOST)).isZero();
	}

	@Test
	@DisplayName("US11-AC4 이미 멤버이거나 대기 초대가 있는 회원을 다시 초대하면 409 B114다")
	void duplicateInvite() {
		long partyId = partyFixtures.openParty(HOST, 4);
		partyFixtures.addMember(partyId, GUEST);
		assertCode(invite(host, partyId, GUEST), 409, "B114");

		assertThat(invite(host, partyId, OTHER)).hasStatus(201);
		assertCode(invite(guest, partyId, OTHER), 409, "B114");
	}

	@Test
	@DisplayName("US11-AC5 내보내졌거나 신청이 거절된 회원은 초대할 수 없다 (409 B104)")
	void bannedCannotBeInvited() {
		long partyId = partyFixtures.openParty(HOST, 4);
		partyFixtures.ban(partyId, GUEST, "KICKED");
		partyFixtures.ban(partyId, OTHER, "REJECTED");

		assertCode(invite(host, partyId, GUEST), 409, "B104");
		assertCode(invite(host, partyId, OTHER), 409, "B104");
	}

	@Test
	@DisplayName("US11-AC6 정원 참·마감·다른 파티에 속함이면 수락이 거절되고 초대는 남는다")
	void acceptBlockedKeepsInvitation() {
		long full = partyFixtures.privateParty(HOST, 2);
		long fullInvitation = invitationId(invite(host, full, GUEST));
		partyFixtures.addMember(full, OTHER);
		assertCode(accept(guest, fullInvitation), 409, "B101");
		assertThat(invitationStatus(fullInvitation)).isEqualTo("PENDING");

		long closedHost = 13L;
		partyFixtures.member(closedHost);
		long closed = partyFixtures.privateParty(closedHost, 4);
		long closedInvitation = invitationId(invite(bearer(closedHost, "USER"), closed, GUEST));
		partyFixtures.status(closed, "CLOSED", true);
		assertCode(accept(guest, closedInvitation), 409, "B102");

		long inPartyHost = 14L;
		partyFixtures.member(inPartyHost);
		long open = partyFixtures.openParty(inPartyHost, 4);
		long inPartyInvitation = invitationId(invite(bearer(inPartyHost, "USER"), open, OTHER));
		assertCode(accept(other, inPartyInvitation), 409, "B103");
		assertThat(invitationStatus(inPartyInvitation)).isEqualTo("PENDING");
	}

	@Test
	@DisplayName("US11-AC7 포지션 파티의 초대는 빈 포지션을 골라 수락한다. 고르지 않으면 400 B106이다")
	void acceptWithPosition() {
		long partyId = partyFixtures.lolPositionParty(HOST, "MID", "JUNGLE");
		long invitation = invitationId(invite(host, partyId, GUEST));

		MvcTestResult detail = get(guest, PARTIES + "/invitations/" + invitation);
		assertThat(detail).hasStatus(200);
		assertThat(detail).bodyJson().extractingPath("$.positionEnabled").isEqualTo(true);
		assertThat(body(detail)).doesNotContain("\"invite\":{");

		assertCode(accept(guest, invitation), 400, "B106");
		MvcTestResult accepted = post(guest, PARTIES + "/invitations/" + invitation + "/accept",
			"{\"positionCode\":\"JUNGLE\",\"tierCode\":\"GOLD\"}");
		assertThat(accepted).hasStatus(200);
		assertThat(jdbcTemplate.queryForObject(
			"select position_code from tb_party_member where party_id = ? and user_id = ?", String.class, partyId,
			GUEST)).isEqualTo("JUNGLE");
	}

	@Test
	@DisplayName("US11-AC8 24시간이 지났거나 해산된 파티의 초대는 받은 초대에 없고 수락하면 404 B107이다")
	void expiredOrDissolved() {
		long partyId = partyFixtures.openParty(HOST, 4);
		long expired = invitationId(invite(host, partyId, GUEST));
		jdbcTemplate.update("update tb_party_invitation set expires_at = now(6) - interval 1 minute where id = ?",
			expired);

		assertThat(get(guest, PARTIES + "/me")).bodyJson().extractingPath("$.invitations").asArray().isEmpty();
		assertCode(accept(guest, expired), 404, "B107");

		long dissolvedParty = partyFixtures.privateParty(OTHER, 4);
		long dissolved = invitationId(invite(other, dissolvedParty, GUEST));
		assertThat(delete(other, PARTIES + "/" + dissolvedParty)).hasStatus(204);
		assertThat(get(guest, PARTIES + "/me")).bodyJson().extractingPath("$.invitations").asArray().isEmpty();
		assertCode(accept(guest, dissolved), 404, "B107");
	}

	@Test
	@DisplayName("US11-AC9 멤버가 아니면 초대가 403 A102이고, 관리자 계정은 회원 찾기에 없고 초대도 받지 못한다(404 R001)")
	void nonMemberAndAdmin() {
		long partyId = partyFixtures.openParty(HOST, 4);
		assertCode(invite(other, partyId, GUEST), 403, "A102");

		MvcTestResult search = get(host, "/api/v1/members/search?nickname=admin");
		assertThat(search).hasStatus(200);
		assertThat(search).bodyJson().extractingPath("$.content").asArray().isEmpty();
		assertCode(invite(host, partyId, ADMIN), 404, "R001");
	}

	@Test
	@DisplayName("US11-AC10 다른 회원에게 온 초대를 수락하거나 거절하면 404 R001이다")
	void othersInvitation() {
		long partyId = partyFixtures.openParty(HOST, 4);
		long invitation = invitationId(invite(host, partyId, GUEST));

		assertCode(accept(other, invitation), 404, "R001");
		assertCode(post(other, PARTIES + "/invitations/" + invitation + "/decline", ""), 404, "R001");
		assertThat(invitationStatus(invitation)).isEqualTo("PENDING");
	}

	@Test
	@DisplayName("US11-AC11 승인·비공개 파티에서 방장이 아닌 멤버가 초대하면 403 A101이다. 방장은 초대한다")
	void nonHostCannotInviteToRestrictedParty() {
		long approval = partyFixtures.approvalParty(HOST, 4);
		partyFixtures.addMember(approval, GUEST);
		assertCode(invite(guest, approval, OTHER), 403, "A101");
		assertThat(invite(host, approval, OTHER)).hasStatus(201);

		// 회원은 파티 하나에만 속하므로 비공개 파티에는 다른 회원을 멤버로 넣는다
		long secretMember = 13L;
		partyFixtures.member(secretMember);
		long secret = partyFixtures.privateParty(OTHER, 4);
		partyFixtures.addMember(secret, secretMember);
		assertCode(invite(bearer(secretMember, "USER"), secret, GUEST), 403, "A101");
	}

	@Test
	@DisplayName("US11-AC12 공개 파티일 때 멤버가 보낸 초대는 파티가 승인으로 바뀌면 받은 초대에 없고 수락하면 404 B107이다")
	void memberInvitationVoidWhenPartyStopsBeingOpen() {
		long partyId = partyFixtures.openParty(HOST, 4);
		partyFixtures.addMember(partyId, GUEST);
		long invitation = invitationId(invite(guest, partyId, OTHER));

		assertThat(put(host, PARTIES + "/" + partyId + "/join-policy", "{\"joinPolicy\":\"APPROVAL\"}")).hasStatus(200);

		assertThat(get(other, PARTIES + "/me")).bodyJson().extractingPath("$.invitations").asArray().isEmpty();
		assertCode(accept(other, invitation), 404, "B107");
		assertThat(partyFixtures.memberCount(partyId)).isEqualTo(2);
	}

	@Test
	@DisplayName("US11-AC13 거절한 지 24시간이 안 된 회원을 같은 파티가 다시 초대하면 409 B115이고, 문구에 거절했다는 말이 없다")
	void reinviteAfterDeclineBlockedFor24Hours() {
		long partyId = partyFixtures.privateParty(HOST, 4);
		long invitation = invitationId(invite(host, partyId, GUEST));
		assertThat(post(guest, PARTIES + "/invitations/" + invitation + "/decline", "")).hasStatus(204);

		MvcTestResult again = invite(host, partyId, GUEST);
		assertCode(again, 409, "B115");
		assertThat(body(again)).doesNotContain("거절");

		jdbcTemplate.update("update tb_party_invitation set decided_at = ? where id = ?",
			LocalDateTime.now().minusHours(25), invitation);
		assertThat(invite(host, partyId, GUEST)).hasStatus(201);
	}

	// ---------- 도우미 ----------

	private MvcTestResult invite(String bearer, long partyId, long userId) {
		return post(bearer, PARTIES + "/" + partyId + "/invitations", "{\"userId\":" + userId + "}");
	}

	private MvcTestResult accept(String bearer, long invitationId) {
		return post(bearer, PARTIES + "/invitations/" + invitationId + "/accept", "{}");
	}

	private static long invitationId(MvcTestResult result) {
		assertThat(result).hasStatus(201);
		return ((Number)JsonPath.read(body(result), "$.invitationId")).longValue();
	}

	private String invitationStatus(long invitationId) {
		return jdbcTemplate.queryForObject("select status from tb_party_invitation where id = ?", String.class,
			invitationId);
	}

	private MvcTestResult get(String bearer, String uri) {
		return mvc.get().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer).exchange();
	}

	private MvcTestResult post(String bearer, String uri, String json) {
		return mvc.post().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer).contentType(MediaType.APPLICATION_JSON)
			.content(json).exchange();
	}

	private MvcTestResult put(String bearer, String uri, String json) {
		return mvc.put().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer).contentType(MediaType.APPLICATION_JSON)
			.content(json).exchange();
	}

	private MvcTestResult delete(String bearer, String uri) {
		return mvc.delete().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer).exchange();
	}

	private static void assertCode(MvcTestResult result, int status, String code) {
		assertThat(result).hasStatus(status).bodyJson().extractingPath("$.code").isEqualTo(code);
	}

	private static String body(MvcTestResult result) {
		try {
			return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
		} catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
