package com.moa.api.controller.v1.party.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "회원 초대 (specs/008-party US11)")
public record PartyInvitationCreateRequest(
	@Schema(description = "초대할 회원 ID (회원 찾기에서 고른다)") @NotNull Long userId) {
}
