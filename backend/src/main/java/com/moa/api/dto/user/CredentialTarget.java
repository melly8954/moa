package com.moa.api.dto.user;

import java.util.List;

import com.moa.common.security.oauth.SocialProvider;

/**
 * moa 019 FR-025: 아이디·비밀번호를 더할 수 있는 소셜 회원 (research R2 "메일 종류와 연동").
 * 코드를 맞힌 메일함 주인에게만 보인다.
 *
 * @param nickname 표시 이름(닉네임)
 * @param nicknameTag 닉네임 태그. 프로필이 없으면 null
 */
public record CredentialTarget(Long userId, String nickname, String nicknameTag, List<SocialProvider> providers) {
}
