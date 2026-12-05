package com.moa.api.application.v1.user;

import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.moa.api.dto.user.SocialAccountsDto;
import com.moa.api.service.user.SocialConnectService;
import com.moa.common.security.oauth.OAuthConnectPending;
import com.moa.common.security.oauth.OAuthCookies;
import com.moa.common.security.oauth.OAuthMode;
import com.moa.common.security.oauth.OAuthProviderRegistry;
import com.moa.common.security.oauth.OAuthSecrets;
import com.moa.common.security.oauth.OAuthState;
import com.moa.common.security.oauth.SocialProvider;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * moa 010 US5: 마이페이지 계정 관리 탭의 소셜 연결·해제 (specs/010-social-login FR-006, research R6, 결정 D1·D9).
 * <ol>
 *   <li>시작(로그인한 POST): 관리자 아님·그 제공자 미연결을 보고, 이 회원 id를 담은 LINK oauth_state를 심고 이동 주소를 준다</li>
 *   <li>콜백(SocialLoginApplication): 연결하지 않고 미리 보기만 한 뒤 oauth_connect 쿠키로 계정 관리 탭에 보낸다</li>
 *   <li>마침(로그인한 POST): 쿠키의 회원 = 토큰의 회원일 때만 다시 확인하고 연결한다</li>
 * </ol>
 * 연결·해제는 로그인이 아니라 접속 이력을 남기지 않는다(D10). state·쿠키 값과 이메일을 로그에 남기지 않는다
 */
@Component
@RequiredArgsConstructor
public class SocialConnectApplication {

	static final String AUTHORIZE_PATH = "/api/v1/auth/oauth/%s/authorize?mode=link";

	private final SocialConnectService socialConnectService;
	private final OAuthProviderRegistry providerRegistry;
	private final OAuthCookies oauthCookies;

	@Transactional(readOnly = true)
	public SocialAccountsDto list(Long userId) {
		socialConnectService.requireConnectable(userId);
		return socialConnectService.list(userId, providerRegistry.enabledProviders());
	}

	/**
	 * 연결을 시작한다. GET으로 시작하지 않는다(남의 페이지가 링크로 시작하지 못하게)
	 *
	 * @return 브라우저가 이동할 주소 (authorize mode=link)
	 */
	@Transactional(readOnly = true)
	public String start(Long userId, String providerPath, HttpServletResponse response) {
		SocialProvider provider = socialConnectService.requireProvider(providerPath,
			providerRegistry.enabledProviders());
		socialConnectService.requireConnectable(userId);
		socialConnectService.requireNotConnected(userId, provider);
		oauthCookies.writeState(response, new OAuthState(provider, OAuthSecrets.random(), OAuthSecrets.random(),
			OAuthSecrets.random(), OAuthMode.LINK, null, userId));
		return AUTHORIZE_PATH.formatted(provider.pathValue());
	}

	/** 콜백이 심은 연결 대기를 지금 로그인한 회원에 잇는다. 성공하면 연결 목록 */
	@Transactional
	public SocialAccountsDto complete(Long userId, String providerPath, Optional<OAuthConnectPending> cookie) {
		SocialProvider provider = socialConnectService.requireProvider(providerPath,
			providerRegistry.enabledProviders());
		OAuthConnectPending pending = socialConnectService.requireConnectPending(cookie, userId, provider);
		socialConnectService.requireConnectable(userId);
		socialConnectService.connect(userId, pending);
		return socialConnectService.list(userId, providerRegistry.enabledProviders());
	}

	/** 해제한다. 꺼진 제공자의 연결도 해제할 수 있다 */
	@Transactional
	public void disconnect(Long userId, String providerPath) {
		SocialProvider provider = socialConnectService.requireProvider(providerPath, null);
		socialConnectService.requireConnectable(userId);
		socialConnectService.disconnect(userId, provider);
	}
}
