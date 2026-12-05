package com.moa.api.dto.user;

import java.time.LocalDateTime;

import com.moa.common.security.oauth.SocialProvider;

/**
 * moa 010 US5: 계정 관리 탭에 보일 내 소셜 연결 하나 (specs/010-social-login contracts "GET /api/v1/users/me/social-accounts").
 * 본인에게만 보이므로 이메일을 싣는다. 로그에 찍히지 않게 toString을 막는다
 */
public record SocialAccountDto(SocialProvider provider, String email, LocalDateTime linkedAt) {

	@Override
	public String toString() {
		return "SocialAccountDto[provider=" + provider + "]";
	}
}
