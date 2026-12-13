package com.moa.api.controller.v1.auth.response;

import org.jspecify.annotations.Nullable;

import com.moa.common.security.oauth.OAuthLinkPending;
import com.moa.common.security.oauth.SocialProvider;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * moa 010 FR-016: 연동 화면에 보일 값 (specs/010-social-login contracts "GET /api/v1/auth/oauth/link"). 이메일은 싣지 않는다.
 * moa 022: 본인 확인 방법과, 코드 연동이면 대상의 닉네임·태그 (specs/022-naver-login contracts "GET /link")
 */
@Schema(description = "연동 대기. 연동할 계정과 제공자, 본인 확인 방법")
public record SocialLinkPendingResponse(
	@Schema(description = "제공자", example = "GOOGLE") SocialProvider provider,
	@Schema(description = "연동할 계정의 로그인 아이디. 비밀번호 연동(PASSWORD)만, 코드 연동은 null",
		example = "moa_user") @Nullable String loginId,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED,
		description = "본인 확인 방법. PASSWORD: 그 계정 비밀번호(010), CODE: 이메일 코드로 이미 확인함(022)",
		example = "PASSWORD") OAuthLinkPending.Method method,
	@Schema(description = "연동할 계정의 닉네임. 코드 연동만", example = "모아킴") @Nullable String nickname,
	@Schema(description = "연동할 계정의 닉네임 태그. 코드 연동만", example = "0421") @Nullable String tag) {
}
