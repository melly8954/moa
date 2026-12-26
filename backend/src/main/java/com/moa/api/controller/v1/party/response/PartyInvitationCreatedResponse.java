package com.moa.api.controller.v1.party.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "보낸 초대")
public record PartyInvitationCreatedResponse(@Schema(description = "초대 ID") Long invitationId) {
}
