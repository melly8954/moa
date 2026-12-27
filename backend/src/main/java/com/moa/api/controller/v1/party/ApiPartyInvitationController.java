package com.moa.api.controller.v1.party;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.party.PartyInvitationApplication;
import com.moa.api.controller.v1.party.request.PartyInvitationCreateRequest;
import com.moa.api.controller.v1.party.request.PartyMemberCreateRequest;
import com.moa.api.controller.v1.party.response.PartyDetailResponse;
import com.moa.api.controller.v1.party.response.PartyInvitationCreatedResponse;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.CurrentUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * 파티 회원 직접 초대 (specs/008-party US11, contracts/party-api.md "회원 초대"). 받은 초대 목록은 GET /parties/me의 invitations다.
 */
@Tag(name = "파티 초대 API")
@RestController
@RequestMapping("/api/v1/parties")
@RequiredArgsConstructor
public class ApiPartyInvitationController {

	private final PartyInvitationApplication partyInvitationApplication;

	@Operation(summary = "회원 초대",
		description = "방장, 공개 파티면 멤버도. A102 멤버 아님, A101 승인·비공개 파티의 방장 아닌 멤버,"
			+ " R001 해산·없는 회원·관리자 계정, B114 이미 멤버이거나 대기 초대가 있음, B104 참가 제한, B115 24시간 안에 거절당함")
	@PostMapping("/{id}/invitations")
	public ResponseEntity<PartyInvitationCreatedResponse> invite(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@Valid @RequestBody PartyInvitationCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(new PartyInvitationCreatedResponse(
			partyInvitationApplication.invite(user.userId(), id, request.userId())));
	}

	@Operation(summary = "받은 초대의 파티", description = "수락 창에서 포지션·티어 조건을 보인다. R001 없거나 남의 초대, B107 끝났거나 만료·해산")
	@GetMapping("/invitations/{invitationId}")
	public ResponseEntity<PartyDetailResponse> getParty(@CurrentUser AuthPrincipal user,
		@PathVariable Long invitationId) {
		return ResponseEntity.ok(PartyDetailResponse.from(
			partyInvitationApplication.getParty(user.userId(), invitationId)));
	}

	@Operation(summary = "받은 초대 수락",
		description = "참가 방식과 상관없이 바로 멤버가 된다. R001 없거나 남의 초대,"
			+ " B107 끝났거나 만료·해산이거나 방장 아닌 멤버의 초대인데 파티가 공개가 아님, 그 밖의 오류는 초대 링크 입장과 같다")
	@PostMapping("/invitations/{invitationId}/accept")
	public ResponseEntity<PartyDetailResponse> accept(@CurrentUser AuthPrincipal user,
		@PathVariable Long invitationId, @Valid @RequestBody(required = false) PartyMemberCreateRequest request) {
		PartyMemberCreateRequest body = request == null ? new PartyMemberCreateRequest(null, null) : request;
		return ResponseEntity.ok(PartyDetailResponse.from(
			partyInvitationApplication.accept(user.userId(), invitationId, body.positionCode(), body.tierCode())));
	}

	@Operation(summary = "받은 초대 거절", description = "초대한 쪽에 알리지 않는다. R001 없거나 남의 초대, B107 끝났거나 만료·해산")
	@PostMapping("/invitations/{invitationId}/decline")
	public ResponseEntity<Void> decline(@CurrentUser AuthPrincipal user, @PathVariable Long invitationId) {
		partyInvitationApplication.decline(user.userId(), invitationId);
		return ResponseEntity.noContent().build();
	}
}
