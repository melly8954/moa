package com.moa.api.application.v1.auth;

import java.time.LocalDateTime;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.moa.api.dto.user.CodeLinkTarget;
import com.moa.api.entity.auth.MailKind;
import com.moa.api.entity.auth.VerificationPurpose;
import com.moa.api.service.auth.EmailVerificationService;
import com.moa.api.service.auth.EmailVerificationService.Requested;
import com.moa.api.service.auth.EmailVerificationService.Verified;
import com.moa.api.service.auth.EmailVerificationService.VerifyOutcome;
import com.moa.api.service.user.SocialAccountService;
import com.moa.api.service.user.UserSuspensionService;
import com.moa.common.security.oauth.OAuthCookies;
import com.moa.common.security.oauth.OAuthEmailPending;
import com.moa.common.security.oauth.OAuthLinkPending;
import com.moa.common.security.oauth.OAuthSignup;
import com.moa.common.security.oauth.SocialProvider;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * moa 022: 이메일을 확인하지 않는 제공자(네이버)로 처음 들어온 사람의 이메일 확인 (specs/022-naver-login plan P3,
 * contracts "email-code"). 019 인증 코드(쓰임 SOCIAL_EMAIL)를 다시 쓴다.
 * <p>
 * 클래스에 @Transactional을 두지 않는다. 코드 확인은 틀린 횟수가 남도록 확인 결과를 먼저 커밋한 뒤 오류를 던진다(019와 같다).
 * 접속 이력을 남기지 않는다: 아직 로그인 시도가 아니다(로그인 시도는 가입·연동을 마칠 때다).
 */
@Component
@RequiredArgsConstructor
public class SocialEmailApplication {

	private final OAuthCookies oauthCookies;
	private final SocialAccountService socialAccountService;
	private final EmailVerificationService emailVerificationService;
	private final UserSuspensionService userSuspensionService;
	private final TransactionTemplate transactionTemplate;

	/** 코드를 맞힌 뒤 갈 곳 */
	public enum Next {
		SIGN_UP,
		LINK
	}

	/**
	 * 이메일 확인 화면 값
	 *
	 * @param next 같은 식별자로 코드를 이미 맞힌 가입 대기가 있으면 SIGN_UP (US1-AC8). 아니면 null
	 */
	public record Pending(String email, SocialProvider provider, @Nullable Next next) {

		@Override
		public String toString() {
			return "Pending[provider=" + provider + ", next=" + next + "]";
		}
	}

	/** 코드 받기 응답. 그 이메일을 쓰는 회원이 있든 없든 같다 (spec FR-003) */
	public record CodeRequested(long expiresInSeconds, long resendAfterSeconds) {
	}

	/**
	 * 화면 값. 같은 사이트 요청이라 SameSite=Strict인 가입 대기(oauth_signup)도 함께 읽는다 (plan P3 "US1-AC8 이어 가기")
	 *
	 * @throws com.moa.common.exception.ServiceException 이메일 확인 대기 쿠키가 없거나 만료·위조면 A009
	 */
	public Pending pending(HttpServletRequest request) {
		OAuthEmailPending pending = socialAccountService.requireEmailPending(oauthCookies.readEmail(request));
		boolean verified = oauthCookies.readSignup(request)
			.filter(signup -> signup.provider() == pending.provider() && signup.subject().equals(pending.subject()))
			.filter(signup -> signup.verificationId() != null)
			.isPresent();
		return new Pending(pending.email(), pending.provider(), verified ? Next.SIGN_UP : null);
	}

	/**
	 * 코드를 보낸다(다시 받기도 같다). 메일은 늘 코드 메일이다: 코드를 맞혀야 다음으로 간다 (plan P3)
	 *
	 * @throws com.moa.common.exception.ServiceException 쿠키가 없으면 A009, 메일이 꺼졌으면 A504, 간격 안이면 B504,
	 *     1시간 한도면 B505
	 */
	public CodeRequested requestCode(HttpServletRequest request) {
		OAuthEmailPending pending = socialAccountService.requireEmailPending(oauthCookies.readEmail(request));
		Requested requested = transactionTemplate.execute(status -> emailVerificationService.request(
			VerificationPurpose.SOCIAL_EMAIL, pending.email(), MailKind.CODE, null));
		return new CodeRequested(requested.expiresInSeconds(), requested.resendAfterSeconds());
	}

	/**
	 * 코드를 확인하고 그 이메일의 주인으로 다음 화면을 정한다 (US1-AC3, US3-AC1·AC6·AC7). 맞으면 이메일 확인 대기를 지우고
	 * 가입 대기(30분) 또는 코드 연동 대기(10분)를 심는다
	 *
	 * @throws com.moa.common.exception.ServiceException 쿠키가 없으면 A009, 코드 B501·B502·B503, 주인이 연동할 수 없으면 A015,
	 *     주인이 정지 중이면 A405·A406
	 */
	public Next verifyCode(String code, HttpServletRequest request, HttpServletResponse response) {
		OAuthEmailPending pending = socialAccountService.requireEmailPending(oauthCookies.readEmail(request));
		VerifyOutcome outcome = transactionTemplate.execute(
			status -> emailVerificationService.verify(VerificationPurpose.SOCIAL_EMAIL, pending.email(), code));
		Verified verified = emailVerificationService.requireVerified(outcome);
		Optional<CodeLinkTarget> owner = transactionTemplate.execute(status -> {
			Optional<CodeLinkTarget> found = socialAccountService.findCodeLinkOwner(pending.provider(),
				pending.email());
			found.ifPresent(
				target -> userSuspensionService.requireLinkableWithoutHistory(target.userId(), LocalDateTime.now()));
			return found;
		});
		oauthCookies.clearEmail(response);
		if (owner.isPresent()) {
			oauthCookies.writeLink(response, new OAuthLinkPending(pending.provider(), pending.subject(),
				pending.email(), null, owner.get().userId(), pending.next(), verified.verificationId(),
				OAuthLinkPending.Method.CODE));
			return Next.LINK;
		}
		oauthCookies.writeSignup(response, new OAuthSignup(pending.provider(), pending.subject(), pending.email(),
			null, pending.next(), verified.verificationId()), emailVerificationService.verifiedTtl());
		return Next.SIGN_UP;
	}
}
