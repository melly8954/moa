package com.moa.api.controller.v1.party.response;

import java.time.OffsetDateTime;

import com.moa.api.dto.party.PartyDto;
import com.moa.api.dto.party.ReceivedInvitationView;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "받은 초대 (specs/008-party US11)")
public record MyPartyInvitationResponse(
	@Schema(description = "초대 ID") Long invitationId,
	@Schema(description = "초대한 파티") Party party,
	@Schema(description = "초대한 회원") PartyUserResponse inviter,
	@Schema(description = "받은 시각") OffsetDateTime invitedAt,
	@Schema(description = "만료 시각 (받은 뒤 24시간)") OffsetDateTime expiresAt) {

	@Schema(name = "MyPartyInvitationParty", description = "초대한 파티 요약")
	public record Party(
		@Schema(description = "파티 ID") Long id,
		@Schema(description = "제목") String title,
		@Schema(description = "게임 코드") String gameCode,
		@Schema(description = "포지션 조건이 있는지. 있으면 수락할 때 포지션을 고른다") boolean positionEnabled) {
	}

	public static MyPartyInvitationResponse from(ReceivedInvitationView view) {
		PartyDto party = view.party();
		return new MyPartyInvitationResponse(view.invitation().id(),
			new Party(party.id(), party.title(), party.gameCode(), party.positionEnabled()),
			PartyUserResponse.from(view.inviter()), ApiTimes.of(view.invitation().invitedAt()),
			ApiTimes.of(view.invitation().expiresAt()));
	}
}
