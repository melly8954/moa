package com.moa.api.application.v1.auth;

import java.time.LocalDateTime;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import com.moa.api.application.v1.auth.command.LoginCommand;
import com.moa.api.dto.user.UserDto;
import com.moa.api.service.auth.LoginFailureService;
import com.moa.api.service.auth.LoginFailureService.Attempt;
import com.moa.api.service.user.UserService;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.token.AuthTokenService;
import com.moa.common.security.token.IssuedTokens;

import lombok.RequiredArgsConstructor;

/**
 * 로그인과 토큰 API의 진입점. 다른 로그인 방식(소셜 등)을 더할 때도 인증에 성공한 뒤 issue를 부른다.
 * 트랜잭션은 공통 인프라 AuthTokenService가 가진다. 여기에 @Transactional을 붙이지 않는다
 * (리프레시 토큰 재사용을 감지하면 그 사용자의 토큰 폐기를 커밋한 뒤 A004를 던져야 한다. 바깥 트랜잭션이 있으면 폐기도 롤백된다).
 */
@Component
@RequiredArgsConstructor
public class AuthTokenApplication {

	private final AuthTokenService authTokenService;
	private final UserService userService;
	// moa 019: 로그인 실패 임시 잠금 (specs/019-basic-signup research R6·R7)
	private final LoginFailureService loginFailureService;
	private final PlatformTransactionManager transactionManager;

	/**
	 * 아이디·비밀번호로 로그인한다.
	 *
	 * @throws com.moa.common.exception.ServiceException 아이디·비밀번호가 틀리면 A006
	 *         moa 019: 같은 아이디로 연속 5번 틀렸거나 잠금 중이면 A501(details.lockedUntil). 관리자 계정도 같다
	 */
	public IssuedTokens login(LoginCommand command) {
		// moa 019: 비밀번호를 보기 전에 시도를 세고 커밋한다. 잠금 중이면 A501 (R7 순서 1)
		Attempt attempt = requiresNew(status -> loginFailureService.reserve(command.loginId()));
		loginFailureService.requireNotLocked(command.loginId(), attempt);
		UserDto user;
		try {
			user = userService.authenticate(command.loginId(), command.password());
		} catch (RuntimeException ex) {
			// moa 019: 틀렸고 다섯째면 15분 잠금(A501), 비밀번호를 맞힌 뒤의 실패(A007·A401·A402)면 기록을 지운다 (R7 순서 2·3)
			LocalDateTime lockedUntil = requiresNew(status -> loginFailureService.recordFailure(attempt, ex));
			throw loginFailureService.failure(lockedUntil, ex);
		}
		// moa 019: 비밀번호를 맞혀 로그인했다. 실패 기록을 지운다 (R7 순서 3)
		requiresNew(status -> {
			loginFailureService.clear(command.loginId());
			return null;
		});
		return authTokenService.issue(user.toPrincipal());
	}

	public IssuedTokens issue(AuthPrincipal principal) {
		return authTokenService.issue(principal);
	}

	public IssuedTokens refresh(String refreshToken) {
		return authTokenService.refresh(refreshToken);
	}

	public void logout(String refreshToken) {
		authTokenService.revoke(refreshToken);
	}

	/**
	 * moa 019: 실패 기록은 바깥 트랜잭션과 상관없이 따로 커밋한다. 나중에 위에 트랜잭션이 붙어도 롤백되지 않게 한다 (research R6).
	 * 오류는 이 안에서 던지지 않고 커밋 뒤에 던진다
	 */
	private <T> T requiresNew(TransactionCallback<T> action) {
		TransactionTemplate template = new TransactionTemplate(transactionManager);
		template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		return template.execute(action);
	}
}
