package com.moa.api.controller.v1.auth.response;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.user.CredentialTarget;
import com.moa.common.response.ApiTimes;
import com.moa.common.security.oauth.SocialProvider;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "가입 이메일 인증 완료. 다음 화면과 그 화면에 보일 값")
public record SignUpEmailVerifiedResponse(
	@Schema(description = "인증한 이메일 (공백 제거·소문자)", example = "a@b.com") String email,
	@Schema(description = "다음 화면. ACCOUNT: 새 가입 계정 정보, ADD_CREDENTIALS: 소셜 계정에 아이디·비밀번호 더하기 (FR-025)",
		example = "ACCOUNT") Next next,
	@Schema(description = "ADD_CREDENTIALS일 때 그 계정의 닉네임", nullable = true) @Nullable String nickname,
	@Schema(description = "ADD_CREDENTIALS일 때 그 계정의 닉네임 태그", nullable = true,
		example = "0421") @Nullable String nicknameTag,
	@Schema(description = "ADD_CREDENTIALS일 때 연결된 제공자. ACCOUNT면 빈 목록") List<SocialProvider> providers,
	@Schema(description = "ADD_CREDENTIALS일 때 그 계정이 다음에 닉네임을 바꿀 수 있는 시각. 지금 바꿀 수 있으면 null (009 FR-004, 2026-12-12)",
		nullable = true) @Nullable OffsetDateTime nicknameChangeableAt) {

	public enum Next {
		ACCOUNT,
		ADD_CREDENTIALS
	}

	public static SignUpEmailVerifiedResponse of(String email, @Nullable CredentialTarget target,
		@Nullable LocalDateTime nicknameChangeableAt) {
		if (target == null) {
			return new SignUpEmailVerifiedResponse(email, Next.ACCOUNT, null, null, List.of(), null);
		}
		return new SignUpEmailVerifiedResponse(email, Next.ADD_CREDENTIALS, target.nickname(), target.nicknameTag(),
			target.providers(), ApiTimes.of(nicknameChangeableAt));
	}
}
