package com.moa.api.controller.v1.user.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "moa 010: 소셜 연결 시작. 브라우저가 이 주소로 이동한다")
public record SocialConnectStartResponse(
	@Schema(description = "제공자 인가로 가는 주소",
		example = "/api/v1/auth/oauth/google/authorize?mode=link") String authorizeUrl) {
}
