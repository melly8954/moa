package com.moa.api.service.user;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

/**
 * 이메일 정규화 한 곳 (specs/010-social-login research R12, specs/019-basic-signup research R2).
 * 010 SocialAccountService.normalizeEmail을 옮겼다. 소셜 이메일·회원 이메일·점유 해시가 모두 이것을 쓴다.
 * <p>
 * 앞뒤 공백 제거(strip) 뒤 소문자(Locale.ROOT). NFC는 하지 않는다: 저장된 소셜 이메일이 NFC 없이 만들어졌고,
 * 점유 표 백필(V15)이 그 값을 그대로 SHA2로 해시한다. 여기를 바꾸면 저장 값·점유 해시를 다시 만들어야 한다.
 */
public final class EmailNormalizer {

	private EmailNormalizer() {
	}

	/** 비면 null */
	public static String normalize(String email) {
		if (email == null) {
			return null;
		}
		String normalized = email.strip().toLowerCase(Locale.ROOT);
		return normalized.isEmpty() ? null : normalized;
	}

	/**
	 * 점유 표 해시: 정규화한 이메일의 UTF-8 바이트 SHA-256, 소문자 16진 64자. MariaDB {@code SHA2(email, 256)}(utf8mb4 열)과 같다.
	 *
	 * @param normalized {@link #normalize}의 결과
	 */
	public static String sha256Hex(String normalized) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(normalized.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
