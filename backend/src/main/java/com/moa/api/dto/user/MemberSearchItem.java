package com.moa.api.dto.user;

/**
 * 회원 찾기 한 줄 (specs/008-party FR-033). 로그인 아이디는 싣지 않는다
 *
 * @param tag 닉네임 태그(0001~9999). 프로필이 없는 시험 계정은 null
 * @param avatarKey DefaultAvatar 키. 프로필이 없으면 기본값
 */
public record MemberSearchItem(Long userId, String nickname, String tag, String avatarKey) {
}
