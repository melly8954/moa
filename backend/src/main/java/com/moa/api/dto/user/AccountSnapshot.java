package com.moa.api.dto.user;

import org.jspecify.annotations.Nullable;

/**
 * 작업 때의 계정 값 (specs/023-admin-action-history FR-005, research R5). 작업 이력에 그대로 남긴다.
 * 아이디·닉네임은 개인정보라 toString에 넣지 않는다.
 *
 * @param nickname 프로필이 있는 계정의 닉네임(회원 이름). 프로필이 없으면 null
 * @param nicknameTag 닉네임 태그. 프로필이 없으면 null
 */
public record AccountSnapshot(Long userId, String loginId, @Nullable String nickname, @Nullable String nicknameTag) {

	@Override
	public String toString() {
		return "AccountSnapshot[userId=" + userId + "]";
	}
}
