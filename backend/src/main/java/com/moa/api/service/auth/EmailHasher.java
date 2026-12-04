package com.moa.api.service.auth;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.moa.common.security.jwt.JwtProperties;

/**
 * 이메일 인증 코드 표의 해시와 코드 만들기 (specs/019-basic-signup research R3).
 * 키는 JWT_SECRET에서 용도 문자열로 나눈 값이다. 6자리 코드는 경우가 100만이라 키 없는 해시는 DB가 새면 바로 풀린다.
 */
@Component
public class EmailHasher {

	private static final String ALGORITHM = "HmacSHA256";
	private static final String PURPOSE = "moa:email-verification";
	private static final SecureRandom RANDOM = new SecureRandom();

	private final byte[] key;

	public EmailHasher(JwtProperties jwtProperties) {
		this.key = hmac(jwtProperties.secret().getBytes(StandardCharsets.UTF_8), PURPOSE);
	}

	/** @param normalized EmailNormalizer로 정규화한 이메일 */
	public String emailHash(String normalized) {
		return HexFormat.of().formatHex(hmac(key, "email:" + normalized));
	}

	/** 행마다 다른 해시가 되게 행 id를 섞는다 */
	public String codeHash(Long verificationId, String code) {
		return HexFormat.of().formatHex(hmac(key, "code:" + verificationId + ":" + code));
	}

	/** 000000~999999 */
	public String newCode() {
		return String.format("%06d", RANDOM.nextInt(1_000_000));
	}

	private static byte[] hmac(byte[] key, String value) {
		try {
			Mac mac = Mac.getInstance(ALGORITHM);
			mac.init(new SecretKeySpec(key, ALGORITHM));
			return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
		} catch (NoSuchAlgorithmException | InvalidKeyException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
