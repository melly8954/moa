package com.moa.api.controller.v1.shortform.response;

import com.moa.api.dto.user.MemberCard;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "숏폼을 올린 회원")
public record ShortformUploaderResponse(
	@Schema(description = "회원 ID") Long userId,
	@Schema(description = "표시 이름. 탈퇴했으면 \"탈퇴한 회원\"") String displayName,
	@Schema(description = "기본 아바타 키") String avatarKey) {

	public static ShortformUploaderResponse from(MemberCard card) {
		return new ShortformUploaderResponse(card.userId(), card.displayName(), card.avatarKey());
	}
}
