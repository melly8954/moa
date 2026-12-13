package com.moa.api.service.user;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.moa.api.dto.user.ConnectCheck;
import com.moa.api.dto.user.SocialAccountDto;
import com.moa.api.dto.user.SocialAccountsDto;
import com.moa.api.entity.user.User;
import com.moa.api.entity.user.UserEmail;
import com.moa.api.entity.user.UserSocialAccount;
import com.moa.api.repository.reader.user.UserEmailReader;
import com.moa.api.repository.reader.user.UserReader;
import com.moa.api.repository.reader.user.UserSocialAccountReader;
import com.moa.api.repository.writer.user.UserSocialAccountWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.security.Role;
import com.moa.common.security.oauth.OAuthConnectPending;
import com.moa.common.security.oauth.OAuthIdentity;
import com.moa.common.security.oauth.SocialProvider;

import lombok.RequiredArgsConstructor;

/**
 * moa 010 US5: 마이페이지 계정 관리 탭의 소셜 연결·해제 (specs/010-social-login FR-006, US5, research R6·R12, 결정 D1~D14).
 * <p>
 * 연결은 세 단계다: 로그인한 시작(관리자 아님, 그 제공자 미연결) → 콜백의 미리 보기(이메일 인증·다른 회원 연결·점유 주인) →
 * 로그인한 complete(연결 대기 쿠키의 회원 = 토큰의 회원, 그리고 다시 확인한 뒤 저장). 이메일은 019 이메일 점유로 본다:
 * 주인이 다른 회원이면 A015, 이 회원이면 그대로, 없으면 연결과 함께 점유한다. 해제는 회원 행을 잠가 마지막 로그인 수단을 지키고,
 * 그 이메일을 회원 이메일·남은 연결이 쓰지 않으면 점유를 푼다. 파기 이력·접속 이력은 남기지 않는다(D5·D10).
 * 부르는 쪽의 트랜잭션에서 부른다. 이메일 원문을 로그에 남기지 않는다
 */
@Service
@RequiredArgsConstructor
public class SocialConnectService {

	private static final String SOCIAL_ACCOUNT_CONSTRAINT = "uk_user_social_account_provider_subject";
	private static final String USER_PROVIDER_CONSTRAINT = "uk_user_social_account_user_id_provider";

	private final UserReader userReader;
	private final UserEmailReader userEmailReader;
	private final UserSocialAccountReader userSocialAccountReader;
	private final UserSocialAccountWriter userSocialAccountWriter;
	private final EmailClaims emailClaims;

	/**
	 * 연결 화면을 쓸 수 있는 회원인지 본다. 관리자·운영자 판단은 009 MemberActivityPolicy와 같은 기준(계정 종류 ADMIN)이다
	 * (FR-007, 결정 D8. MemberActivityPolicy는 여러 기능이 함께 쓰는 판단이라 고치지 않고 같은 규칙을 여기서 본다)
	 *
	 * @throws ServiceException 회원이 없으면(탈퇴·지움 포함) R001, 관리자·운영자면 A010
	 */
	public void requireConnectable(Long userId) {
		User user = userReader.find(userId).orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		if (user.getRole() == Role.ADMIN) {
			throw new ServiceException(ErrorCode.SOCIAL_LINK_NOT_ALLOWED);
		}
	}

	/**
	 * 주소의 제공자 이름(google 등)을 제공자로. 연결 시작·마침은 켜진 제공자만 받는다
	 *
	 * @param enabled 설정이 있는 제공자. 해제처럼 꺼진 제공자도 받는 곳은 null
	 * @throws ServiceException 모르는 이름이면 R001, 꺼진 제공자면 A008
	 */
	public SocialProvider requireProvider(String pathValue, List<SocialProvider> enabled) {
		SocialProvider provider = SocialProvider.fromPathValue(pathValue)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		if (enabled != null && !enabled.contains(provider)) {
			throw new ServiceException(ErrorCode.OAUTH_PROVIDER_DISABLED);
		}
		return provider;
	}

	/** @throws ServiceException 그 제공자가 이미 연결돼 있으면 B001 (제공자마다 하나, FR-006) */
	public void requireNotConnected(Long userId, SocialProvider provider) {
		if (userSocialAccountReader.findByUserIdAndProvider(userId, provider).isPresent()) {
			throw new ServiceException(ErrorCode.INVALID_STATE);
		}
	}

	/** 켜진 제공자 중 연결된 것과 비밀번호 유무. 먼저 연결한 순서 */
	public SocialAccountsDto list(Long userId, List<SocialProvider> enabled) {
		User user = userReader.find(userId).orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		List<SocialAccountDto> accounts = userSocialAccountReader.findAllByUserId(userId).stream()
			.filter(account -> enabled.contains(account.getProvider()))
			.map(account -> new SocialAccountDto(account.getProvider(), account.getEmail(), account.getCreatedAt()))
			.toList();
		return new SocialAccountsDto(accounts, user.hasPassword());
	}

	/**
	 * 콜백(LINK)의 미리 보기 (contracts "콜백 mode=link"). 통과해도 연결하지 않는다. 마칠 때 다시 본다
	 *
	 * @param userId 연결을 시작한 회원 (oauth_state)
	 */
	public ConnectCheck preview(Long userId, OAuthIdentity identity) {
		String email = EmailNormalizer.normalize(identity.email());
		// moa 022: 이메일을 확인하지 않는 제공자(네이버)는 이메일 확인·중복을 보지 않는다. 연결해도 점유하지 않는다
		// (specs/022-naver-login US5-AC2·AC4·AC5, plan P5)
		if (!identity.provider().verifiesEmail()) {
			boolean inUse = userSocialAccountReader.findByProviderAndSubject(identity.provider(), identity.subject())
				.isPresent();
			return new ConnectCheck(inUse ? ConnectCheck.Result.IN_USE : ConnectCheck.Result.OK, email);
		}
		if (email == null || !identity.emailVerified()) {
			return new ConnectCheck(ConnectCheck.Result.EMAIL_UNVERIFIED, null);
		}
		Optional<UserSocialAccount> linked = userSocialAccountReader.findByProviderAndSubject(identity.provider(),
			identity.subject());
		if (linked.isPresent()) {
			return new ConnectCheck(ConnectCheck.Result.IN_USE, email);
		}
		boolean ownedByOther = emailClaims.ownerOf(email).map(owner -> !owner.userId().equals(userId)).orElse(false);
		return new ConnectCheck(ownedByOther ? ConnectCheck.Result.EMAIL_IN_USE : ConnectCheck.Result.OK, email);
	}

	/**
	 * 연결 대기 쿠키가 지금 로그인한 회원의 것인지 (연결 CSRF 막기, US5-AC11, research R6)
	 *
	 * @throws ServiceException 쿠키가 없거나 만료·위조, 제공자가 다르거나 시작한 회원이 아니면 A009
	 */
	public OAuthConnectPending requireConnectPending(Optional<OAuthConnectPending> cookie, Long userId,
		SocialProvider provider) {
		return cookie.filter(pending -> pending.userId() != null && pending.userId().equals(userId))
			.filter(pending -> pending.provider() == provider)
			.orElseThrow(() -> new ServiceException(ErrorCode.OAUTH_FAILED));
	}

	/**
	 * 연결한다 (US5-AC1·AC3·AC8, 결정 D2·D3). 회원 행을 잠가 다시 보고, 같은 트랜잭션에서 점유와 연결을 저장한다
	 *
	 * @throws ServiceException 회원이 활동 중이 아니면 A009, 그 제공자가 이미 연결이면 B001, 그 소셜 계정이 다른 회원에 연결이면 A012,
	 *     그 이메일의 점유 주인이 다른 회원이면 A015
	 */
	public SocialAccountDto connect(Long userId, OAuthConnectPending pending) {
		userReader.findForUpdateIncludingWithdrawn(userId).filter(user -> !user.isWithdrawn())
			.orElseThrow(() -> new ServiceException(ErrorCode.OAUTH_FAILED));
		requireNotConnected(userId, pending.provider());
		if (userSocialAccountReader.findByProviderAndSubject(pending.provider(), pending.subject()).isPresent()) {
			throw new ServiceException(ErrorCode.SOCIAL_ACCOUNT_IN_USE);
		}
		LocalDateTime now = LocalDateTime.now();
		if (!pending.provider().verifiesEmail()) {
			return connectUnverified(userId, pending, now);
		}
		Optional<EmailClaims.Owner> owner = emailClaims.ownerOf(pending.email());
		if (owner.isPresent() && !owner.get().userId().equals(userId)) {
			throw new ServiceException(ErrorCode.SOCIAL_EMAIL_IN_USE);
		}
		UserSocialAccount saved = save(new UserSocialAccount(userId, pending.provider(), pending.subject(),
			pending.email(), pending.name(), now));
		// 점유가 없으면 이 회원이 잡는다. 같은 순간 다른 가입이 먼저 잡았으면 연결도 되돌린다 (A015)
		if (owner.isEmpty() && !emailClaims.claim(userId, pending.email())) {
			throw new ServiceException(ErrorCode.SOCIAL_EMAIL_IN_USE);
		}
		return new SocialAccountDto(saved.getProvider(), saved.getEmail(), saved.getCreatedAt());
	}

	/**
	 * 해제한다 (US5-AC5·AC6·AC12, 결정 D4·D7·D13). 회원 행을 잠가 두 해제가 겹쳐도 로그인 수단이 0이 되지 않게 한다.
	 * 연결이 없으면 아무것도 하지 않는다
	 *
	 * @throws ServiceException 회원이 없으면 R001, 비밀번호가 없고 남은 연결이 이것 하나면 A013
	 */
	public void disconnect(Long userId, SocialProvider provider) {
		User user = userReader.findForUpdateIncludingWithdrawn(userId).filter(found -> !found.isWithdrawn())
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		Optional<UserSocialAccount> target = userSocialAccountReader.findByUserIdAndProvider(userId, provider);
		if (target.isEmpty()) {
			return;
		}
		List<UserSocialAccount> all = userSocialAccountReader.findAllByUserId(userId);
		if (!user.hasPassword() && all.size() <= 1) {
			throw new ServiceException(ErrorCode.SOCIAL_UNLINK_LAST_METHOD);
		}
		String email = target.get().getEmail();
		userSocialAccountWriter.delete(target.get());
		boolean memberEmail = userEmailReader.findByUserId(userId).map(UserEmail::getEmail)
			.filter(found -> found.equals(email)).isPresent();
		// moa 022: 확인된 이메일의 연결만 점유를 붙잡는다. 확인되지 않은 행은 점유하지 않았으니 풀지도 않는다 (FR-010)
		boolean otherLink = all.stream()
			.filter(account -> !account.getId().equals(target.get().getId()))
			.filter(UserSocialAccount::isEmailVerified)
			.anyMatch(account -> email != null && email.equals(account.getEmail()));
		if (email != null && target.get().isEmailVerified() && !memberEmail && !otherLink) {
			emailClaims.release(userId, email);
		}
	}

	/**
	 * moa 022: 이메일을 확인하지 않는 제공자의 연결. 이메일을 점유하지 않고, 그 이메일이 이 회원의 점유 이메일이면 확인된 것으로 둔다.
	 * 이메일이 없어도 연결한다 (specs/022-naver-login US5-AC2·AC4·AC5, plan P5)
	 */
	private SocialAccountDto connectUnverified(Long userId, OAuthConnectPending pending, LocalDateTime now) {
		String email = pending.email();
		boolean verified = email != null
			&& emailClaims.ownerOf(email).map(owner -> owner.userId().equals(userId)).orElse(false);
		UserSocialAccount saved = save(new UserSocialAccount(userId, pending.provider(), pending.subject(), email,
			verified, pending.name(), now));
		return new SocialAccountDto(saved.getProvider(), saved.getEmail(), saved.getCreatedAt());
	}

	private UserSocialAccount save(UserSocialAccount account) {
		try {
			return userSocialAccountWriter.save(account);
		} catch (DataIntegrityViolationException ex) {
			if (mentions(ex, SOCIAL_ACCOUNT_CONSTRAINT)) {
				throw new ServiceException(ErrorCode.SOCIAL_ACCOUNT_IN_USE);
			}
			if (mentions(ex, USER_PROVIDER_CONSTRAINT)) {
				throw new ServiceException(ErrorCode.INVALID_STATE);
			}
			throw ex;
		}
	}

	private static boolean mentions(Throwable ex, String constraint) {
		for (Throwable cause = ex; cause != null && cause.getCause() != cause; cause = cause.getCause()) {
			if (cause.getMessage() != null && cause.getMessage().contains(constraint)) {
				return true;
			}
		}
		return false;
	}
}
