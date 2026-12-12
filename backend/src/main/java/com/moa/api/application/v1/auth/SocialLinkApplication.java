package com.moa.api.application.v1.auth;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import com.moa.api.dto.user.UserDto;
import com.moa.api.service.auth.LoginFailureService;
import com.moa.api.service.auth.LoginFailureService.Attempt;
import com.moa.api.service.user.SocialAccountService;
import com.moa.api.service.user.UserSuspensionService;
import com.moa.common.security.LoginAttemptedEvent;
import com.moa.common.security.oauth.OAuthLinkPending;
import com.moa.common.security.oauth.SocialProvider;
import com.moa.common.security.token.AuthTokenService;
import com.moa.common.security.token.IssuedTokens;

import lombok.RequiredArgsConstructor;

/**
 * moa 010 FR-016: 로그인 연동 (specs/010-social-login US6, research R15, contracts "POST /api/v1/auth/oauth/link").
 * 기본 회원의 회원 이메일과 같은 소셜 계정으로 처음 로그인했을 때, 그 회원의 비밀번호를 한 번 맞히면 소셜 계정을 잇고 로그인시킨다.
 * <p>
 * 키트 UserService.authenticate·AuthTokenApplication은 쓰지 않는다. authenticate는 아이디·비밀번호 로그인 성공 이력을 남기고
 * A007·A401·A402를 알리는데, 연동은 자격을 먼저 확인하고(그래서 그 안내가 나올 일이 없다) 성공을 소셜 로그인 성공 한 줄로 남긴다.
 * 019 임시 잠금은 AuthTokenApplication.login과 같은 REQUIRES_NEW 단계로 쓴다 (019 research R6): 비밀번호를 보기 전에 시도를 세고
 * 커밋하며, 잠금 중이면 비밀번호를 보지 않는다. 실패 키는 화면이 보낸 값이 아니라 쿠키의 대상 회원 아이디다(로그인 폼과 합쳐 센다).
 * <p>
 * 클래스에 @Transactional을 두지 않는다 (AuthTokenApplication과 같은 이유: 실패 기록이 바깥 트랜잭션과 함께 롤백되지 않게).
 */
@Component
@RequiredArgsConstructor
public class SocialLinkApplication {

	private final SocialAccountService socialAccountService;
	private final LoginFailureService loginFailureService;
	private final AuthTokenService authTokenService;
	private final PlatformTransactionManager transactionManager;
	private final ApplicationEventPublisher eventPublisher;
	// moa 021: 정지 중에는 잇지 않는다 (specs/021-member-suspension FR-009, D3, plan P6)
	private final UserSuspensionService userSuspensionService;

	/** 연동 화면에 보일 값. 이메일은 싣지 않는다 */
	public record PendingLink(SocialProvider provider, String loginId) {
	}

	/**
	 * 연동 화면이 보일 대상 아이디와 제공자.
	 *
	 * 쿠키 없음·만료면 A009, 대상이 연동할 수 없게 되었으면 A015 (SocialAccountService가 던진다).
	 */
	public PendingLink pending(Optional<OAuthLinkPending> cookie) {
		OAuthLinkPending pending = socialAccountService.requireLinkPending(cookie);
		String loginId = socialAccountService.requireLinkTarget(pending.userId(), pending.email());
		return new PendingLink(pending.provider(), loginId);
	}

	/**
	 * 비밀번호를 확인하고 소셜 계정을 대상 회원에 잇는다 (research R15 순서). 돌아갈 주소는 화면 주소의 ?next=가 갖는다.
	 * <ol>
	 *   <li>쿠키와 대상 자격 (A009, A015 — 비밀번호를 보지 않는다)</li>
	 *   <li>019 시도 세기(REQUIRES_NEW 커밋)와 잠금 확인 (A501 — 비밀번호를 보지 않는다)</li>
	 *   <li>비밀번호 확인. 틀리면 실패 기록(REQUIRES_NEW) 뒤 A006, 다섯째면 A501</li>
	 *   <li>맞으면 한 트랜잭션에서 자격·회원 이메일·점유·소셜 계정 미연결을 다시 보고 연결, 실패 기록 지움 (A015, A012)</li>
	 *   <li>토큰 발급, 소셜 로그인 성공 이력</li>
	 * </ol>
	 * moa 021: 비밀번호를 맞힌 다음, 잇기 전에 정지를 본다. 접속 차단이면 A405, 읽기 전용이면 A406이고 잇지도 로그인시키지도 않는다.
	 * 비밀번호는 맞혔으니 실패 기록은 지운다 (specs/021-member-suspension research R5, plan P6)
	 */
	public IssuedTokens link(Optional<OAuthLinkPending> cookie, String password) {
		OAuthLinkPending pending = socialAccountService.requireLinkPending(cookie);
		String loginId = socialAccountService.requireLinkTarget(pending.userId(), pending.email());

		// 019: 비밀번호를 보기 전에 시도를 세고 커밋한다. 잠금 중이면 A501 (019 research R6·R7 순서 1)
		Attempt attempt = requiresNew(status -> loginFailureService.reserve(loginId));
		loginFailureService.requireNotLocked(loginId, attempt);
		try {
			socialAccountService.requirePassword(pending.userId(), loginId, password);
		} catch (RuntimeException ex) {
			// 019: 틀렸고 다섯째면 15분 잠금(A501) (R7 순서 2)
			LocalDateTime lockedUntil = requiresNew(status -> loginFailureService.recordFailure(attempt, ex));
			throw loginFailureService.failure(lockedUntil, ex);
		}
		try {
			userSuspensionService.requireLinkable(pending.userId(), loginId, LocalDateTime.now());
		} catch (RuntimeException ex) {
			requiresNew(status -> {
				loginFailureService.clear(loginId);
				return null;
			});
			throw ex;
		}
		UserDto user;
		try {
			user = requiresNew(status -> {
				UserDto linked = socialAccountService.link(pending.userId(), pending.provider(), pending.subject(),
					pending.email(), pending.name());
				loginFailureService.clear(loginId);
				return linked;
			});
		} catch (RuntimeException ex) {
			// 비밀번호는 맞혔으니 실패 기록은 지운다. 그사이 대상이 바뀐 것(A015·A012)은 그대로 알린다
			requiresNew(status -> {
				loginFailureService.clear(loginId);
				return null;
			});
			throw ex;
		}
		IssuedTokens tokens = authTokenService.issue(user.toPrincipal());
		eventPublisher.publishEvent(LoginAttemptedEvent.succeeded(user.loginId(), user.id()));
		return tokens;
	}

	/** 019 AuthTokenApplication과 같다. 단계마다 바깥 트랜잭션과 상관없이 따로 커밋하고, 오류는 커밋 뒤에 던진다 */
	private <T> T requiresNew(TransactionCallback<T> action) {
		TransactionTemplate template = new TransactionTemplate(transactionManager);
		template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		return template.execute(action);
	}
}
