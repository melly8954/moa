package com.moa.api.controller.v1.auth.response;

import com.moa.common.security.oauth.SocialProvider;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * moa 010 FR-016: 연동 화면에 보일 값 (specs/010-social-login contracts "GET /api/v1/auth/oauth/link"). 이메일은 싣지 않는다.
 */
@Schema(description = "연동 대기. 연동할 계정의 아이디와 제공자")
public record SocialLinkPendingResponse(
	@Schema(description = "제공자", example = "GOOGLE") SocialProvider provider,
	@Schema(description = "연동할 계정의 로그인 아이디", example = "moa_user") String loginId) {
}
