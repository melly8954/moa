package com.moa.api.application.v1.auth;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.moa.api.application.v1.auth.command.SocialSignUpCommand;
import com.moa.api.dto.user.ConnectCheck;
import com.moa.api.dto.user.SocialLoginUserDto;
import com.moa.api.dto.user.SocialSignUpCheck;
import com.moa.api.dto.user.SuspensionDto;
import com.moa.api.dto.user.SuspensionType;
import com.moa.api.dto.user.UserDto;
import com.moa.api.entity.auth.VerificationPurpose;
import com.moa.api.service.auth.EmailVerificationService;
import com.moa.api.service.forbiddenword.ForbiddenWordFilterService;
import com.moa.api.service.user.NicknamePolicy;
import com.moa.api.service.user.NicknameTags;
import com.moa.api.service.user.SocialAccountService;
import com.moa.api.service.user.SocialConnectService;
import com.moa.api.service.user.UserSuspensionService;
import com.moa.api.service.user.WithdrawalProperties;
import com.moa.common.exception.ErrorCode;
import com.moa.common.response.ApiTimes;
import com.moa.common.security.LoginAttemptedEvent;
import com.moa.common.security.oauth.OAuthConnectPending;
import com.moa.common.security.oauth.OAuthCookies;
import com.moa.common.security.oauth.OAuthEmailPending;
import com.moa.common.security.oauth.OAuthIdentity;
import com.moa.common.security.oauth.OAuthLinkPending;
import com.moa.common.security.oauth.OAuthMode;
import com.moa.common.security.oauth.OAuthNextPath;
import com.moa.common.security.oauth.OAuthProviderClient;
import com.moa.common.security.oauth.OAuthProviderRegistry;
import com.moa.common.security.oauth.OAuthSecrets;
import com.moa.common.security.oauth.OAuthSignup;
import com.moa.common.security.oauth.OAuthState;
import com.moa.common.security.oauth.SocialProvider;
import com.moa.common.security.recovery.RecoveryCookies;
import com.moa.common.security.recovery.RecoveryTicket;
import com.moa.common.security.token.AuthTokenService;
import com.moa.common.security.token.IssuedTokens;
import com.moa.common.security.token.RefreshTokenTransport;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * 소셜 로그인 흐름 (specs/010-social-login research R1·R4·R5, contracts/auth-oauth.md).
 * 인가 시작과 콜백은 브라우저 이동이므로 결과를 오류 응답이 아니라 이동할 주소로 돌려준다.
 * <p>
 * 클래스에 @Transactional을 두지 않는다 (AuthTokenApplication과 같은 이유. 토큰 발급은 AuthTokenService가 트랜잭션을 가진다).
 * 가입만 TransactionTemplate으로 한 트랜잭션에 묶고, 태그 충돌이면 새 트랜잭션으로 다시 한다 (research R14).
 * <p>
 * 접속 이력(FR-008, research R8): 성공(연결된 회원 로그인, 가입)과 실패(잠김 A007, state·교환·확인 실패 A009,
 * 가입 확인에서 막힘 A014·A015)에 LoginAttemptedEvent를 낸다. 취소와 설정 없음은 로그인 시도가 아니라 남기지 않는다 (T050).
 * 가입 제출(POST sign-up)의 입력 오류(V001·A017·B201)도 로그인 시도가 아니라 남기지 않는다.
 */
@Component
@RequiredArgsConstructor
public class SocialLoginApplication {

	static final String SIGN_IN_PATH = "/sign-in";
	static final String SIGN_UP_PATH = "/sign-up/nickname";
	/** moa 010 FR-016: 연동 화면 (research R15, 2026-12-04) */
	static final String LINK_PATH = "/sign-in/link";
	static final String DONE_PATH = "/auth/oauth/done";
	/** moa 018: 탈퇴한 계정 복구 화면 (specs/018-member-withdrawal research R5) */
	static final String RECOVER_PATH = "/sign-in/recover";
	/** moa 022: 처음 들어온 네이버의 이메일 확인 화면 (specs/022-naver-login plan P3) */
	static final String VERIFY_EMAIL_PATH = "/sign-in/verify-email";
	private static final String LOGIN_MODE = "login";
	/** moa 010 US5: 계정 관리 탭의 연결 (결정 D1·D9). 020(2026-12-06): 계정 관리가 설정 화면으로 옮겨 돌아올 곳이 /settings다 */
	private static final String LINK_MODE = "link";
	static final String MANAGE_PATH = "/settings";
	private static final String ACCESS_DENIED = "access_denied";
	private static final int SUBJECT_PREFIX_LENGTH = 8;

	private final OAuthProviderRegistry providerRegistry;
	private final OAuthCookies oauthCookies;
	private final SocialAccountService socialAccountService;
	private final AuthTokenService authTokenService;
	private final RefreshTokenTransport refreshTokenTransport;
	private final TransactionTemplate transactionTemplate;
	private final ApplicationEventPublisher eventPublisher;
	private final RecoveryCookies recoveryCookies;
	private final WithdrawalProperties withdrawalProperties;
	// moa 010 US5: 연결(LINK) 콜백의 미리 보기 (결정 D9)
	private final SocialConnectService socialConnectService;
	// moa 021: 연결된 회원이 접속 차단 정지 중이면 로그인시키지 않고 안내한다 (specs/021-member-suspension FR-011, research R5)
	private final UserSuspensionService userSuspensionService;
	// moa 022: 네이버 가입은 moa 코드 확인 행을 가입 트랜잭션에서 한 번 쓴다 (specs/022-naver-login plan P3)
	private final EmailVerificationService emailVerificationService;
	// moa 025: 가입 닉네임의 금칙어 검사 (specs/025-forbidden-words FR-002). 형식이 맞을 때만 본다
	private final ForbiddenWordFilterService forbiddenWordFilterService;

	/**
	 * 인가 시작 (contracts "authorize", US1). state·nonce·PKCE를 만들어 oauth_state 쿠키에 담고 제공자 인가 화면 주소를 준다.
	 *
	 * @param mode login(기본) 또는 link. moa 010 US5: link는 연결 시작 POST가 심은 같은 제공자의 LINK oauth_state가 있어야 한다
	 *     (없으면 계정 관리 탭 socialLink=failed). 새 state를 만들지 않고 그 state로 인가 화면에 보낸다 (결정 D9)
	 * @param reprompt moa 022: 전에 빼고 동의한 항목(이메일)을 다시 묻는다. 재동의를 모르는 제공자는 무시한다 (US4-AC2)
	 * @return 이동할 주소. 제공자가 없거나 꺼졌으면 /sign-in?oauthError=disabled
	 */
	public String authorize(String provider, String mode, String next, boolean reprompt, HttpServletRequest request,
		HttpServletResponse response) {
		Optional<OAuthProviderClient> client = providerRegistry.find(provider);
		if (client.isEmpty()) {
			return signInWithError("disabled");
		}
		if (LINK_MODE.equals(mode)) {
			SocialProvider current = client.get().provider();
			return oauthCookies.readState(request)
				.filter(
					saved -> saved.mode() == OAuthMode.LINK && saved.provider() == current && saved.userId() != null)
				.map(saved -> client.get().authorizationUrl(saved.state(), saved.nonce(),
					OAuthSecrets.codeChallenge(saved.codeVerifier())))
				.orElseGet(() -> connectResult("failed", current));
		}
		if (mode != null && !LOGIN_MODE.equals(mode)) {
			return signInWithError("failed");
		}
		String state = OAuthSecrets.random();
		String nonce = OAuthSecrets.random();
		String verifier = OAuthSecrets.random();
		oauthCookies.writeState(response, new OAuthState(client.get().provider(), state, nonce, verifier,
			OAuthMode.LOGIN, OAuthNextPath.sanitize(next)));
		return client.get().authorizationUrl(state, nonce, OAuthSecrets.codeChallenge(verifier), reprompt);
	}

	/**
	 * 제공자 콜백 (contracts 콜백 표, US1·US2·US3).
	 * <ul>
	 *   <li>취소(access_denied): 안내 없이 로그인 화면</li>
	 *   <li>state·제공자 불일치, 교환·확인 실패: oauthError=failed</li>
	 *   <li>연결된 회원: 잠겼으면 oauthError=locked, 아니면 토큰 발급 뒤 /auth/oauth/done</li>
	 *   <li>moa 018 연결된 회원이 탈퇴함: 유예 중이면 복구 쿠키 + /sign-in/recover, 유예가 지났으면 oauthError=purgePending</li>
	 *   <li>moa 021 연결된 회원이 접속 차단 정지 중: oauthError=suspended(&amp;suspendedUntil=, 영구면 없음). 읽기 전용은 로그인된다</li>
	 *   <li>연결 없음: 가입 확인에 막히면 oauthError=emailUnverified|emailInUse, 통과하면 회원을 만들지 않고
	 *       oauth_signup 쿠키를 심어 닉네임 화면</li>
	 *   <li>moa 010 FR-016 연결 없음: 연동할 수 있는 기본 회원의 회원 이메일이면 oauth_link 쿠키를 심어 연동 화면</li>
	 * </ul>
	 *
	 * @return 이동할 주소
	 */
	public String callback(String provider, String code, String state, String error, HttpServletRequest request,
		HttpServletResponse response) {
		Optional<OAuthState> saved = oauthCookies.readState(request);
		oauthCookies.clearState(response);
		// moa 010 US5: 계정 관리 탭에서 시작한 연결은 로그인과 따로 끝낸다. 접속 이력·연동 판단 없음 (결정 D9·D10)
		if (saved.isPresent() && saved.get().mode() == OAuthMode.LINK) {
			return connectCallback(provider, code, state, error, saved.get(), response);
		}
		Optional<SocialProvider> knownProvider = SocialProvider.fromPathValue(provider);
		if (error != null) {
			// 취소(access_denied)는 로그인 시도 전이라 접속 이력을 남기지 않는다 (T050). 그 밖의 제공자 오류는 실패로 남긴다
			if (ACCESS_DENIED.equals(error)) {
				return SIGN_IN_PATH;
			}
			knownProvider.ifPresent(found -> recordFailure(unlinkedLoginId(found, null), ErrorCode.OAUTH_FAILED));
			return signInWithError("failed");
		}
		Optional<OAuthProviderClient> client = providerRegistry.find(provider);
		if (client.isEmpty()) {
			// 설정이 없는 제공자는 로그인 시도가 아니라 남기지 않는다
			return signInWithError("disabled");
		}
		SocialProvider current = client.get().provider();
		if (saved.isEmpty() || saved.get().provider() != current || code == null
			|| !saved.get().state().equals(state)) {
			recordFailure(unlinkedLoginId(current, null), ErrorCode.OAUTH_FAILED);
			return signInWithError("failed");
		}
		Optional<OAuthIdentity> identity = client.get()
			.exchange(code, state, saved.get().codeVerifier(), saved.get().nonce());
		if (identity.isEmpty()) {
			recordFailure(unlinkedLoginId(current, null), ErrorCode.OAUTH_FAILED);
			return signInWithError("failed");
		}
		String next = saved.get().next();

		Optional<SocialLoginUserDto> linked = socialAccountService.findLinkedUser(identity.get());
		if (linked.isPresent()) {
			return logIn(linked.get(), next, request, response);
		}
		// moa 018 US5: 연결된 회원을 관리자가 지웠다. "다른 방식으로 가입된 이메일"이 아니라 삭제 안내로 보낸다
		// (specs/018-member-withdrawal FR-027, contracts 콜백 표)
		Optional<String> deletedLoginId = socialAccountService.findAdminDeletedLoginId(identity.get());
		if (deletedLoginId.isPresent()) {
			recordFailure(deletedLoginId.get(), ErrorCode.ACCOUNT_DELETED_BY_ADMIN);
			return signInWithError("deletedByAdmin");
		}
		String unlinked = unlinkedLoginId(current, identity.get().subject());
		// moa 022: 이메일을 확인하지 않는 제공자(네이버)는 구글 가입 확인(A014·A015)에 넣지 않고 moa 코드 확인으로 보낸다
		// (specs/022-naver-login plan P2·P3, contracts 콜백 표)
		if (!current.verifiesEmail()) {
			return unverifiedEmailCallback(identity.get(), unlinked, next, response);
		}
		SocialSignUpCheck check = socialAccountService.checkSignUp(identity.get());
		return switch (check.result()) {
			case EMAIL_UNVERIFIED -> {
				recordFailure(unlinked, ErrorCode.SOCIAL_EMAIL_UNVERIFIED);
				yield signInWithError("emailUnverified");
			}
			case EMAIL_IN_USE -> {
				recordFailure(unlinked, ErrorCode.SOCIAL_EMAIL_IN_USE);
				yield signInWithError("emailInUse");
			}
			case ALLOWED -> {
				OAuthIdentity verified = identity.get();
				oauthCookies.writeSignup(response, new OAuthSignup(verified.provider(), verified.subject(),
					check.email(), verified.name(), next));
				yield withNext(SIGN_UP_PATH, next);
			}
			// moa 010 FR-016: 연동할 수 있는 기본 회원의 회원 이메일이다. 아직 moa 로그인 시도(비밀번호)가 아니라
			// 접속 이력을 남기지 않고, 연동 대기 쿠키를 심어 연동 화면으로 보낸다 (research R15, US6-AC1)
			case LINK_REQUIRED -> {
				OAuthIdentity verified = identity.get();
				oauthCookies.writeLink(response, new OAuthLinkPending(verified.provider(), verified.subject(),
					check.email(), verified.name(), check.linkUserId(), next));
				yield withNext(LINK_PATH, next);
			}
		};
	}

	/**
	 * moa 022: 연결 없는 네이버. 이메일이 없거나 모양이 아니면 동의 안내(접속 이력 실패 A014), 있으면 이메일 확인 대기 쿠키를 심어
	 * 이메일 확인 화면으로 보낸다. 아직 로그인 시도가 아니라 이력을 남기지 않는다 (specs/022-naver-login US1-AC2, US4-AC1)
	 */
	private String unverifiedEmailCallback(OAuthIdentity identity, String unlinked, String next,
		HttpServletResponse response) {
		Optional<String> email = SocialAccountService.usableEmail(identity.email());
		if (email.isEmpty()) {
			recordFailure(unlinked, ErrorCode.SOCIAL_EMAIL_UNVERIFIED);
			return signInWithError("emailConsent") + "&provider=" + identity.provider().pathValue();
		}
		oauthCookies.writeEmail(response,
			new OAuthEmailPending(identity.provider(), identity.subject(), email.get(), next));
		return withNext(VERIFY_EMAIL_PATH, next);
	}

	/**
	 * 닉네임·약관을 받아 가입시키고 토큰을 발급한다 (contracts "sign-up", research R5·R14).
	 *
	 * @param signup oauth_signup 쿠키에서 읽은 값. 없으면 A009
	 */
	public IssuedTokens signUp(Optional<OAuthSignup> signup, SocialSignUpCommand command) {
		OAuthSignup pending = socialAccountService.requireSignup(signup);
		// moa 022: 네이버는 moa 코드로 확인한 행이 있어야 하고, 가입과 같은 트랜잭션에서 한 번 쓴다(실패하면 되돌아간다)
		socialAccountService.requireVerifiedEmail(pending);
		UserDto user = null;
		for (int attempt = 1; user == null; attempt++) {
			boolean lastAttempt = attempt >= NicknameTags.MAX_ATTEMPTS;
			try {
				user = transactionTemplate.execute(status -> {
					if (pending.verificationId() != null) {
						emailVerificationService.requireConsumed(pending.verificationId(),
							VerificationPurpose.SOCIAL_EMAIL);
					}
					if (NicknamePolicy.isValid(command.nickname())) {
						forbiddenWordFilterService.checkNickname(NicknamePolicy.FIELD,
							NicknamePolicy.normalize(command.nickname()));
					}
					return socialAccountService.signUp(pending, command.nickname(), command.agreements(), lastAttempt);
				});
			} catch (DataIntegrityViolationException ex) {
				if (lastAttempt || !NicknameTags.isTagConflict(ex)) {
					throw ex;
				}
			}
		}
		IssuedTokens tokens = authTokenService.issue(user.toPrincipal());
		eventPublisher.publishEvent(LoginAttemptedEvent.succeeded(user.loginId(), user.id()));
		return tokens;
	}

	/**
	 * 연결된 회원 로그인 (FR-003, US2). 잠긴 회원은 아이디·비밀번호 로그인과 똑같이 막는다.
	 * moa 018: 탈퇴한 회원도 같은 순서로 막는다. 잠김 → 유예 중(복구 쿠키 + 복구 화면, 실패 A401) → 파기 대기(실패 A402)
	 * (specs/018-member-withdrawal research R5, contracts 콜백 표)
	 */
	private String logIn(SocialLoginUserDto linked, String next, HttpServletRequest request,
		HttpServletResponse response) {
		if (linked.locked()) {
			recordFailure(linked.user().loginId(), ErrorCode.ACCOUNT_LOCKED);
			return signInWithError("locked");
		}
		LocalDateTime withdrawnAt = linked.withdrawnAt();
		if (withdrawnAt != null) {
			if (withdrawalProperties.recoverable(withdrawnAt, LocalDateTime.now())) {
				recordFailure(linked.user().loginId(), ErrorCode.ACCOUNT_WITHDRAWN);
				recoveryCookies.write(response, new RecoveryTicket(linked.user().id(), withdrawnAt));
				return withNext(RECOVER_PATH, next);
			}
			recordFailure(linked.user().loginId(), ErrorCode.ACCOUNT_PURGE_PENDING);
			return signInWithError("purgePending");
		}
		// moa 021: 접속 차단 정지. 제공자가 주인임을 확인한 뒤라 안내한다. 사유는 싣지 않는다 (specs/021-member-suspension P5, D9)
		Optional<SuspensionDto> suspension = userSuspensionService.findActive(linked.user().id(), LocalDateTime.now())
			.filter(found -> found.type() == SuspensionType.ACCESS_BLOCKED);
		if (suspension.isPresent()) {
			recordFailure(linked.user().loginId(), ErrorCode.ACCOUNT_SUSPENDED);
			return suspendedPath(suspension.get().endsAt());
		}
		IssuedTokens tokens = authTokenService.issue(linked.user().toPrincipal());
		refreshTokenTransport.write(request, response, tokens);
		eventPublisher.publishEvent(LoginAttemptedEvent.succeeded(linked.user().loginId(), linked.user().id()));
		return withNext(DONE_PATH, next);
	}

	private void recordFailure(String loginId, ErrorCode code) {
		eventPublisher.publishEvent(LoginAttemptedEvent.failed(loginId, code.getCode()));
	}

	/**
	 * 회원이 없는 소셜 계정의 접속 이력 아이디 (잠정, research R8): 제공자 경로 값 + ":" + subject 앞 8자.
	 * 신원을 확인하지 못했으면 제공자 경로 값 + ":"만. spec US4-AC1 [NEEDS CLARIFICATION]이 정해지면 바꾼다
	 */
	static String unlinkedLoginId(SocialProvider provider, String subject) {
		String prefix = provider.pathValue() + ":";
		if (subject == null) {
			return prefix;
		}
		return prefix + subject.substring(0, Math.min(SUBJECT_PREFIX_LENGTH, subject.length()));
	}

	/**
	 * moa 010 US5: 연결(LINK) 콜백 (contracts "콜백 mode=link", research R6). 여기서는 연결하지 않는다.
	 * 콜백은 제공자에서 넘어오는 사이트 간 이동이라 로그인 쿠키(Strict)·토큰이 없다. 미리 보기를 통과하면 신원과 시작한 회원을
	 * oauth_connect 쿠키에 담아 계정 관리 탭으로 보내고, 탭의 로그인한 complete가 회원을 맞춰 본 뒤 연결한다
	 */
	private String connectCallback(String provider, String code, String state, String error, OAuthState saved,
		HttpServletResponse response) {
		if (ACCESS_DENIED.equals(error)) {
			return MANAGE_PATH;
		}
		Optional<OAuthProviderClient> client = providerRegistry.find(provider);
		if (error != null || client.isEmpty() || client.get().provider() != saved.provider() || code == null
			|| !saved.state().equals(state) || saved.userId() == null) {
			return connectResult("failed", saved.provider());
		}
		Optional<OAuthIdentity> identity = client.get().exchange(code, state, saved.codeVerifier(), saved.nonce());
		if (identity.isEmpty()) {
			return connectResult("failed", saved.provider());
		}
		OAuthIdentity verified = identity.get();
		ConnectCheck check = socialConnectService.preview(saved.userId(), verified);
		return switch (check.result()) {
			case EMAIL_UNVERIFIED -> connectResult("emailUnverified", saved.provider());
			case IN_USE -> connectResult("inUse", saved.provider());
			case EMAIL_IN_USE -> connectResult("emailInUse", saved.provider());
			case OK -> {
				oauthCookies.writeConnect(response, new OAuthConnectPending(verified.provider(), verified.subject(),
					check.email(), verified.name(), saved.userId()));
				yield connectResult("confirm", saved.provider());
			}
		};
	}

	private static String connectResult(String code, SocialProvider provider) {
		return MANAGE_PATH + "?socialLink=" + code + "&provider=" + provider.pathValue();
	}

	private static String signInWithError(String code) {
		return SIGN_IN_PATH + "?oauthError=" + code;
	}

	/** moa 021: 접속 차단 정지 안내 주소. 끝 시각은 ISO-8601(오프셋 포함)이라 인코딩한다 (specs/021-member-suspension P5) */
	static String suspendedPath(@Nullable LocalDateTime until) {
		String path = signInWithError("suspended");
		return until == null ? path
			: path + "&suspendedUntil=" + URLEncoder.encode(String.valueOf(ApiTimes.of(until)), StandardCharsets.UTF_8);
	}

	private static String withNext(String path, String next) {
		if (next == null) {
			return path;
		}
		return UriComponentsBuilder.fromPath(path).queryParam("next", next).encode().build().toUriString();
	}
}
