package com.moa.api.dto.user;

import org.jspecify.annotations.Nullable;

/**
 * moa 022: 네이버 이메일 코드를 맞힌 사람이 연동할 수 있는 점유 주인 (specs/022-naver-login FR-007, plan P4).
 * 코드를 맞힌 메일함 주인에게만 보인다.
 *
 * @param loginId 접속 이력·정지 확인에 쓴다. 화면에 보이지 않는다
 * @param nickname 표시 이름(닉네임)
 * @param nicknameTag 닉네임 태그. 프로필이 없으면 null
 */
public record CodeLinkTarget(Long userId, String loginId, String nickname, @Nullable String nicknameTag) {

	/** 이메일·아이디가 로그에 찍히지 않게 막는다 */
	@Override
	public String toString() {
		return "CodeLinkTarget[userId=" + userId + "]";
	}
}
