package com.moa.common.security.oauth;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * 소셜 로그인 제공자 (specs/010-social-login). 경로 값은 소문자 이름이다 ({@code /api/v1/auth/oauth/google/...}).
 * 디스코드는 다음 단계에서 더한다. 순서가 로그인 단추·계정 관리 줄의 순서다 ({@link OAuthProviderRegistry#enabledProviders()}).
 * <p>
 * moa 022: 네이버를 더한다. 네이버가 주는 이메일은 사용자가 확인 없이 바꿀 수 있는 연락처 이메일이라
 * ({@link #verifiesEmail()} 거짓) 처음 들어올 때 moa가 코드로 확인한다 (specs/022-naver-login FR-003, plan P2).
 */
public enum SocialProvider {
	GOOGLE(true),
	NAVER(false);

	private final boolean verifiesEmail;

	SocialProvider(boolean verifiesEmail) {
		this.verifiesEmail = verifiesEmail;
	}

	/** 경로·쿼리에 쓰는 값 (google) */
	public String pathValue() {
		return name().toLowerCase(Locale.ROOT);
	}

	/**
	 * moa 022: 제공자가 이메일 소유를 확인해 주는지. 거짓이면 그 이메일을 코드로 확인하기 전에는 가입·연동·점유에 쓰지 않는다
	 */
	public boolean verifiesEmail() {
		return verifiesEmail;
	}

	public static Optional<SocialProvider> fromPathValue(String value) {
		if (value == null) {
			return Optional.empty();
		}
		return Arrays.stream(values()).filter(provider -> provider.pathValue().equals(value)).findFirst();
	}
}
