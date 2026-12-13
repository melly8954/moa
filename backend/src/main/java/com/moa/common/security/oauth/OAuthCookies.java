package com.moa.common.security.oauth;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.Optional;
import java.util.function.Function;

import javax.crypto.SecretKey;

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
 * 소셜 로그인의 짧은 상태를 서명한 HttpOnly 쿠키로 둔다 (specs/010-social-login research R3·R5, data-model "저장하지 않는 상태").
 * 서버에 세션을 두지 않는다. 서명 키는 JWT 키를 쓰고 발급자(iss)와 용도(typ)로 액세스 토큰과 나눈다.
 * <ul>
 *   <li>oauth_state: 제공자에서 돌아오는 최상위 GET에 붙어야 하므로 SameSite=Lax</li>
 *   <li>oauth_signup: 같은 사이트의 가입 요청에만 쓰므로 SameSite=Strict</li>
 * </ul>
 */
@Component
public class OAuthCookies {

	public static final String STATE_COOKIE = "oauth_state";
	public static final String SIGNUP_COOKIE = "oauth_signup";
	/** moa 010 FR-016: 연동 대기 (research R15, 2026-12-04) */
	public static final String LINK_COOKIE = "oauth_link";
	/** moa 010 US5: 계정 관리 탭의 연결 대기 (결정 D9). 마치는 API 경로에만 보낸다 */
	public static final String CONNECT_COOKIE = "oauth_connect";
	/** moa 022: 처음 들어온 네이버의 이메일 확인 대기 (specs/022-naver-login plan P3) */
	public static final String EMAIL_COOKIE = "oauth_email";
	static final String CONNECT_PATH = "/api/v1/users/me/social-accounts";
	static final String PATH = "/api/v1/auth/oauth";
	static final Duration TTL = Duration.ofMinutes(10);
	private static final String TYP = "typ";

	private final SecretKey key;
	private final String issuer;
	private final boolean secure;

	public OAuthCookies(JwtProperties jwtProperties, AuthProperties authProperties) {
		this.key = Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8));
		this.issuer = jwtProperties.issuer() + ":oauth";
		this.secure = authProperties.refreshCookie().secure();
	}

	public void writeState(HttpServletResponse response, OAuthState state) {
		String value = sign(STATE_COOKIE, Jwts.claims()
			.add("provider", state.provider().name())
			.add("state", state.state())
			.add("nonce", state.nonce())
			.add("verifier", state.codeVerifier())
			.add("mode", state.mode().name())
			.add("next", state.next())
			.add("uid", state.userId())
			.build());
		write(response, STATE_COOKIE, value, "Lax", TTL);
	}

	/** 서명·만료·용도가 맞지 않으면 빈 값 */
	public Optional<OAuthState> readState(HttpServletRequest request) {
		return read(request, STATE_COOKIE, claims -> new OAuthState(
			SocialProvider.valueOf(claims.get("provider", String.class)),
			claims.get("state", String.class),
			claims.get("nonce", String.class),
			claims.get("verifier", String.class),
			OAuthMode.valueOf(claims.get("mode", String.class)),
			claims.get("next", String.class),
			claims.get("uid", Long.class)));
	}

	public void clearState(HttpServletResponse response) {
		write(response, STATE_COOKIE, "", "Lax", Duration.ZERO);
	}

	public void writeSignup(HttpServletResponse response, OAuthSignup signup) {
		writeSignup(response, signup, TTL);
	}

	/**
	 * moa 022: 유효 시간을 정해 심는다. 네이버는 코드를 맞힌 뒤 019 "인증 뒤 30분"을 쓴다 (specs/022-naver-login US1-AC8)
	 */
	public void writeSignup(HttpServletResponse response, OAuthSignup signup, Duration ttl) {
		String value = sign(SIGNUP_COOKIE, Jwts.claims()
			.add("provider", signup.provider().name())
			.add("sub", signup.subject())
			.add("email", signup.email())
			.add("name", signup.name())
			.add("next", signup.next())
			.add("vid", signup.verificationId())
			.build(), ttl);
		write(response, SIGNUP_COOKIE, value, "Strict", ttl);
	}

	/** 서명·만료·용도가 맞지 않으면 빈 값 */
	public Optional<OAuthSignup> readSignup(HttpServletRequest request) {
		return read(request, SIGNUP_COOKIE, claims -> new OAuthSignup(
			SocialProvider.valueOf(claims.get("provider", String.class)),
			claims.getSubject(),
			claims.get("email", String.class),
			claims.get("name", String.class),
			claims.get("next", String.class),
			claims.get("vid", Long.class)));
	}

	public void clearSignup(HttpServletResponse response) {
		write(response, SIGNUP_COOKIE, "", "Strict", Duration.ZERO);
	}

	/** moa 010 FR-016: 연동 대기. 가입 대기와 같은 10분, SameSite=Strict (research R15) */
	public void writeLink(HttpServletResponse response, OAuthLinkPending pending) {
		String value = sign(LINK_COOKIE, Jwts.claims()
			.add("provider", pending.provider().name())
			.add("sub", pending.subject())
			.add("email", pending.email())
			.add("name", pending.name())
			.add("uid", pending.userId())
			.add("next", pending.next())
			.add("vid", pending.verificationId())
			.add("method", pending.method().name())
			.build());
		write(response, LINK_COOKIE, value, "Strict", TTL);
	}

	/** 서명·만료·용도가 맞지 않으면 빈 값 */
	public Optional<OAuthLinkPending> readLink(HttpServletRequest request) {
		return read(request, LINK_COOKIE, claims -> new OAuthLinkPending(
			SocialProvider.valueOf(claims.get("provider", String.class)),
			claims.getSubject(),
			claims.get("email", String.class),
			claims.get("name", String.class),
			claims.get("uid", Long.class),
			claims.get("next", String.class),
			claims.get("vid", Long.class),
			linkMethod(claims.get("method", String.class))));
	}

	/** moa 022: 칸이 없는 예전 쿠키는 비밀번호 연동이다 */
	private static OAuthLinkPending.Method linkMethod(String value) {
		return value == null ? OAuthLinkPending.Method.PASSWORD : OAuthLinkPending.Method.valueOf(value);
	}

	public void clearLink(HttpServletResponse response) {
		write(response, LINK_COOKIE, "", "Strict", Duration.ZERO);
	}

	/** moa 010 US5: 연결 대기. 10분, SameSite=Strict, Path는 마치는 API (specs/010-social-login data-model, 결정 D9) */
	public void writeConnect(HttpServletResponse response, OAuthConnectPending pending) {
		String value = sign(CONNECT_COOKIE, Jwts.claims()
			.add("provider", pending.provider().name())
			.add("sub", pending.subject())
			.add("email", pending.email())
			.add("name", pending.name())
			.add("uid", pending.userId())
			.build());
		write(response, CONNECT_COOKIE, value, "Strict", TTL, CONNECT_PATH);
	}

	/** 서명·만료·용도가 맞지 않으면 빈 값 */
	public Optional<OAuthConnectPending> readConnect(HttpServletRequest request) {
		return read(request, CONNECT_COOKIE, claims -> new OAuthConnectPending(
			SocialProvider.valueOf(claims.get("provider", String.class)),
			claims.getSubject(),
			claims.get("email", String.class),
			claims.get("name", String.class),
			claims.get("uid", Long.class)));
	}

	public void clearConnect(HttpServletResponse response) {
		write(response, CONNECT_COOKIE, "", "Strict", Duration.ZERO, CONNECT_PATH);
	}

	/** moa 022: 이메일 확인 대기. 가입 대기와 같은 10분, SameSite=Strict (specs/022-naver-login data-model) */
	public void writeEmail(HttpServletResponse response, OAuthEmailPending pending) {
		String value = sign(EMAIL_COOKIE, Jwts.claims()
			.add("provider", pending.provider().name())
			.add("sub", pending.subject())
			.add("email", pending.email())
			.add("next", pending.next())
			.build());
		write(response, EMAIL_COOKIE, value, "Strict", TTL);
	}

	/** 서명·만료·용도가 맞지 않으면 빈 값 */
	public Optional<OAuthEmailPending> readEmail(HttpServletRequest request) {
		return read(request, EMAIL_COOKIE, claims -> new OAuthEmailPending(
			SocialProvider.valueOf(claims.get("provider", String.class)),
			claims.getSubject(),
			claims.get("email", String.class),
			claims.get("next", String.class)));
	}

	public void clearEmail(HttpServletResponse response) {
		write(response, EMAIL_COOKIE, "", "Strict", Duration.ZERO);
	}

	private String sign(String typ, Claims claims) {
		return sign(typ, claims, TTL);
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
			return Optional.of(mapper.apply(claims));
		} catch (JwtException | IllegalArgumentException | NullPointerException ex) {
			return Optional.empty();
		}
	}

	private void write(HttpServletResponse response, String name, String value, String sameSite, Duration maxAge) {
		write(response, name, value, sameSite, maxAge, PATH);
	}

	private void write(HttpServletResponse response, String name, String value, String sameSite, Duration maxAge,
		String path) {
		response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(name, value)
			.httpOnly(true)
			.secure(secure)
			.sameSite(sameSite)
			.path(path)
			.maxAge(maxAge)
			.build()
			.toString());
	}
}
