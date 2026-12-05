package com.moa.api.controller.v1.user.response;

import java.time.OffsetDateTime;
import java.util.List;

import com.moa.api.dto.user.SocialAccountsDto;
import com.moa.common.response.ApiTimes;
import com.moa.common.security.oauth.SocialProvider;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "moa 010: 내 소셜 연결 (계정 관리 탭)")
public record SocialAccountsResponse(
	@Schema(description = "켜진 제공자 중 연결된 것. 먼저 연결한 순서") List<Account> accounts,
	@Schema(description = "비밀번호로 로그인하는 계정인지. 거짓이고 연결이 하나뿐이면 해제할 수 없다") boolean hasPassword) {

	@Schema(description = "소셜 연결 하나")
	public record Account(
		@Schema(description = "제공자", example = "GOOGLE") SocialProvider provider,
		@Schema(description = "제공자가 준 이메일 (본인에게만 보인다)", example = "kim@example.com") String email,
		@Schema(description = "연결한 시각 (시간대 포함)") OffsetDateTime linkedAt) {
	}

	public static SocialAccountsResponse from(SocialAccountsDto dto) {
		return new SocialAccountsResponse(dto.accounts().stream()
			.map(account -> new Account(account.provider(), account.email(), ApiTimes.of(account.linkedAt())))
			.toList(), dto.hasPassword());
	}
}
