package com.moa.common.security.email;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.Optional;
import java.util.function.Function;

import javax.crypto.SecretKey;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import com.moa.common.security.jwt.JwtProperties;
import com.moa.common.security.token.AuthProperties;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 이메일 가입·비밀번호 재설정의 짧은 상태를 서명한 HttpOnly 쿠키로 둔다 (specs/019-basic-signup research R4).
 * 010 OAuthCookies를 본떴다(파일은 따로). 서명 키는 JWT 키이고 발급자(iss)와 용도(typ)로 다른 토큰과 나눈다.
 * 쿠키는 "코드를 맞혔다"만 말한다. 한 번만 쓰이는 것은 인증 코드 행의 상태(VERIFIED → CONSUMED)가 지킨다.
 * <ul>
 *   <li>email_signup: 인증 코드 행 id, 정규화 이메일. Path /api/v1/auth/sign-up</li>
 *   <li>password_reset: 인증 코드 행 id, 회원 id. Path /api/v1/auth/password-reset</li>
 * </ul>
 * 같은 사이트의 요청에만 쓰므로 SameSite=Strict다.
 */
@Component
public class EmailFlowCookies {

	public static final String SIGNUP_COOKIE = "email_signup";
	public static final String RESET_COOKIE = "password_reset";
	static final String SIGNUP_PATH = "/api/v1/auth/sign-up";
	static final String RESET_PATH = "/api/v1/auth/password-reset";
	private static final String TYP = "typ";

	/**
	 * @param email 정규화한 이메일
	 * @param userId moa 019 FR-025: 아이디·비밀번호를 더할 소셜 회원 ID. 새 가입이면 null (2026-12-04)
	 */
	public record SignupTicket(Long verificationId, String email, @Nullable Long userId) {

		public SignupTicket(Long verificationId, String email) {
			this(verificationId, email, null);
		}
	}

	public record ResetTicket(Long verificationId, Long userId) {
	}

	private final SecretKey key;
	private final String issuer;
	private final boolean secure;

	public EmailFlowCookies(JwtProperties jwtProperties, AuthProperties authProperties) {
		this.key = Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8));
		this.issuer = jwtProperties.issuer() + ":email";
		this.secure = authProperties.refreshCookie().secure();
	}

	public void writeSignup(HttpServletResponse response, SignupTicket ticket, Duration ttl) {
		String value = sign(SIGNUP_COOKIE, Jwts.claims()
			.add("vid", ticket.verificationId())
			.add("email", ticket.email())
			.add("uid", ticket.userId())
			.build(), ttl);
		write(response, SIGNUP_COOKIE, SIGNUP_PATH, value, ttl);
	}

	/** 서명·만료·용도가 맞지 않으면 빈 값 */
	public Optional<SignupTicket> readSignup(HttpServletRequest request) {
		return read(request, SIGNUP_COOKIE, claims -> new SignupTicket(
			claims.get("vid", Long.class), claims.get("email", String.class), claims.get("uid", Long.class)));
	}

	public void clearSignup(HttpServletResponse response) {
		write(response, SIGNUP_COOKIE, SIGNUP_PATH, "", Duration.ZERO);
	}

	public void writeReset(HttpServletResponse response, ResetTicket ticket, Duration ttl) {
		String value = sign(RESET_COOKIE, Jwts.claims()
			.add("vid", ticket.verificationId())
			.add("uid", ticket.userId())
			.build(), ttl);
		write(response, RESET_COOKIE, RESET_PATH, value, ttl);
	}

	/** 서명·만료·용도가 맞지 않으면 빈 값 */
	public Optional<ResetTicket> readReset(HttpServletRequest request) {
		return read(request, RESET_COOKIE, claims -> new ResetTicket(
			claims.get("vid", Long.class), claims.get("uid", Long.class)));
	}

	public void clearReset(HttpServletResponse response) {
		write(response, RESET_COOKIE, RESET_PATH, "", Duration.ZERO);
	}

	private String sign(String typ, Claims claims, Duration ttl) {
		Instant now = Instant.now();
		return Jwts.builder()
			.claims(claims)
			.issuer(issuer)
			.claim(TYP, typ)
			.issuedAt(Date.from(now))
			.expiration(Date.from(now.plus(ttl)))
			.signWith(key)
			.compact();
	}

	private <T> Optional<T> read(HttpServletRequest request, String name, Function<Claims, T> mapper) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return Optional.empty();
		}
		return Arrays.stream(cookies)
			.filter(cookie -> name.equals(cookie.getName()))
			.map(Cookie::getValue)
			.filter(value -> value != null && !value.isBlank())
			.findFirst()
			.flatMap(value -> parse(value, name, mapper));
	}

	private <T> Optional<T> parse(String value, String typ, Function<Claims, T> mapper) {
		try {
			Claims claims = Jwts.parser()
				.verifyWith(key)
				.requireIssuer(issuer)
				.require(TYP, typ)
				.build()
				.parseSignedClaims(value)
				.getPayload();
			T ticket = mapper.apply(claims);
			return Optional.ofNullable(ticket);
		} catch (JwtException | IllegalArgumentException | NullPointerException ex) {
			return Optional.empty();
		}
	}

	private void write(HttpServletResponse response, String name, String path, String value, Duration maxAge) {
		response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(name, value)
			.httpOnly(true)
			.secure(secure)
			.sameSite("Strict")
			.path(path)
			.maxAge(maxAge)
			.build()
			.toString());
	}
}
