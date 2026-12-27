package com.moa.api.controller.v1.user.response;

import com.moa.api.dto.user.MemberSearchItem;

import io.swagger.v3.oas.annotations.media.Schema;

/** 회원 찾기 한 줄 (specs/008-party FR-033). 로그인 아이디는 싣지 않는다 */
@Schema(description = "회원 찾기 한 줄")
public record MemberSearchResponse(
	@Schema(description = "회원 ID") Long userId,
	@Schema(description = "닉네임") String nickname,
	@Schema(description = "닉네임 태그 (0001~9999). 프로필이 없으면 null") String tag,
	@Schema(description = "아바타 키") String avatarKey) {

	public static MemberSearchResponse from(MemberSearchItem item) {
		return new MemberSearchResponse(item.userId(), item.nickname(), item.tag(), item.avatarKey());
	}
}
