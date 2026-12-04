package com.moa.api.controller.v1.auth.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "가입 이메일 인증 완료. 계정 정보 화면에 보일 이메일")
public record SignUpEmailVerifiedResponse(
	@Schema(description = "인증한 이메일 (공백 제거·소문자)", example = "a@b.com") String email) {
}
