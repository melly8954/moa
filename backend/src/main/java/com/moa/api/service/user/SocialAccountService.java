package com.moa.api.service.user;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.moa.api.dto.user.CodeLinkTarget;
import com.moa.api.dto.user.SocialLoginUserDto;
import com.moa.api.dto.user.SocialSignUpCheck;
import com.moa.api.dto.user.TermsAgreementDto;
import com.moa.api.dto.user.UserDto;
import com.moa.api.entity.user.User;
import com.moa.api.entity.user.UserProfile;
import com.moa.api.entity.user.UserSocialAccount;
import com.moa.api.repository.reader.user.UserEmailReader;
import com.moa.api.repository.reader.user.UserProfileReader;
import com.moa.api.repository.reader.user.UserReader;
import com.moa.api.repository.reader.user.UserSocialAccountReader;
import com.moa.api.repository.writer.user.UserSocialAccountWriter;
import com.moa.api.repository.writer.user.UserWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.security.LoginAttemptedEvent;
import com.moa.common.security.Role;
import com.moa.common.security.oauth.OAuthEmailPending;
import com.moa.common.security.oauth.OAuthIdentity;
import com.moa.common.security.oauth.OAuthLinkPending;
import com.moa.common.security.oauth.OAuthSignup;
import com.moa.common.security.oauth.SocialProvider;
import com.moa.common.terms.TermsType;

import lombok.RequiredArgsConstructor;

/**
 * 외부(소셜) 계정 연결: 찾기, 가입 확인, 가입 (specs/010-social-login research R5·R12·R14).
 * 연결·해제와 관리자·운영자 판단은 US5에서 더한다. 재가입 제한(FR-015)은 다음 단계에서 더한다.
 */
@Service
@RequiredArgsConstructor
public class SocialAccountService {

	/** 소셜 가입 회원의 로그인 아이디 접두사. 화면에 보이지 않는다 (잠정, FR-004 (c)) */
	static final String LOGIN_ID_PREFIX = "s_";
	private static final int LOGIN_ID_RANDOM_LENGTH = 12;
	private static final String LOGIN_ID_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789";
	private static final String SOCIAL_ACCOUNT_CONSTRAINT = "uk_user_social_account_provider_subject";
	private static final SecureRandom RANDOM = new SecureRandom();
	/** moa 010 FR-016: 대상을 찾지 못해도 비교 시간을 같게 하는 해시 (키트 UserService와 같은 값) */
	private static final String DUMMY_HASH = "{bcrypt}$2a$10$Q6j5vCfAfvKEAvADya60o.e0YeVnlmy.w1oEXksje43SQt56/PWli";

	private final UserReader userReader;
	// moa 019 T039·010 FR-016: 이메일 점유, 회원 이메일, 연동 비밀번호 확인
	private final EmailClaims emailClaims;
	private final UserEmailReader userEmailReader;
	private final PasswordEncoder passwordEncoder;
	private final ApplicationEventPublisher eventPublisher;
	private final UserWriter userWriter;
	private final UserSocialAccountReader userSocialAccountReader;
	private final UserSocialAccountWriter userSocialAccountWriter;
	// moa 019: 약관·프로필은 두 가입이 함께 쓴다 (specs/019-basic-signup research R9)
	private final MemberSignupSupport memberSignupSupport;
	// moa 018 US5: 관리자가 지운 회원 안내의 유예 기간 (specs/018-member-withdrawal FR-027)
	private final WithdrawalProperties withdrawalProperties;
	// moa 022: 코드 연동 안내의 닉네임 태그 (specs/022-naver-login US3-AC2)
	private final UserProfileReader userProfileReader;

	/** 이 소셜 계정이 연결된 회원 (FR-003). moa 018: 탈퇴(유예 중·파기 대기)한 회원도 나온다 (관리자가 지운 회원은 아니다) */
	public Optional<SocialLoginUserDto> findLinkedUser(OAuthIdentity identity) {
		return userSocialAccountReader.findByProviderAndSubject(identity.provider(), identity.subject())
			.flatMap(account -> userReader.findIncludingWithdrawn(account.getUserId()))
			.map(user -> new SocialLoginUserDto(UserDto.from(user), user.isLocked(), user.getWithdrawnAt()));
	}

	/**
	 * moa 018 US5: 연결된 회원이 관리자가 지운 지 유예 기간 안이고 스스로 탈퇴하지 않은 계정이면 그 아이디 (접속 이력용).
	 * 제공자가 이 소셜 계정의 주인임을 확인한 뒤에만 부른다. 30일이 지났으면 지금처럼 비어 있다(연결 없음 길)
	 * (specs/018-member-withdrawal FR-027, research R18, plan D8)
	 */
	public Optional<String> findAdminDeletedLoginId(OAuthIdentity identity) {
		LocalDateTime cutoff = withdrawalProperties.purgeCutoff(LocalDateTime.now());
		return userSocialAccountReader.findByProviderAndSubject(identity.provider(), identity.subject())
			.flatMap(account -> userReader.findAdminDeletedSince(account.getUserId(), cutoff))
			.map(User::getLoginId);
	}

	/** 소셜 계정이 하나라도 연결된 회원인지 (FR-007) */
	public boolean isSocialMember(Long userId) {
		return userSocialAccountReader.existsByUserId(userId);
	}

	/** 회원마다 연결된 제공자. 연결이 없는 회원은 빠진다 (specs/002-admin-users FR-004, research R17) */
	public Map<Long, List<SocialProvider>> providersOf(Collection<Long> userIds) {
		return userSocialAccountReader.providersOf(userIds);
	}

	/**
	 * 연결된 회원이 없는 소셜 계정으로 가입해도 되는지 (FR-014). 콜백이 결과대로 화면을 고른다.
	 */
	public SocialSignUpCheck checkSignUp(OAuthIdentity identity) {
		String email = EmailNormalizer.normalize(identity.email());
		if (email == null || !identity.emailVerified()) {
			return new SocialSignUpCheck(SocialSignUpCheck.Result.EMAIL_UNVERIFIED, email);
		}
		// moa 019 T039: 회원 이메일(019)과 소셜 이메일을 함께 붙잡는 이메일 점유 표로 본다 (019 research R2)
		Optional<EmailClaims.Owner> owner = emailClaims.ownerOf(email);
		if (owner.isPresent()) {
			// moa 010 FR-016: 연동할 수 있는 기본 회원의 회원 이메일이면 막지 않고 연동 화면으로 (research R15, 2026-12-04)
			if (owner.get().memberEmail() && findLinkTarget(owner.get().userId()).isPresent()) {
				return new SocialSignUpCheck(SocialSignUpCheck.Result.LINK_REQUIRED, email, owner.get().userId());
			}
			return new SocialSignUpCheck(SocialSignUpCheck.Result.EMAIL_IN_USE, email);
		}
		if (userSocialAccountReader.existsByEmail(email)) {
			return new SocialSignUpCheck(SocialSignUpCheck.Result.EMAIL_IN_USE, email);
		}
		return new SocialSignUpCheck(SocialSignUpCheck.Result.ALLOWED, email);
	}

	/**
	 * moa 010 FR-016: 연동 대상 회원을 지금 상태로 다시 확인한다 (연동 화면을 열 때, 비밀번호를 보기 전).
	 * 회원 이메일이 쿠키의 이메일이고, 연동할 수 있는 기본 회원이어야 한다.
	 *
	 * @return 그 회원의 로그인 아이디
	 * @throws ServiceException 대상이 연동할 수 없게 되었으면 A015 (사유를 가리지 않는다, US6-AC6·AC8)
	 */
	public String requireLinkTarget(Long userId, String email) {
		return findLinkTarget(userId)
			.filter(user -> isMemberEmailOf(user.getId(), email))
			.map(User::getLoginId)
			.orElseThrow(() -> new ServiceException(ErrorCode.SOCIAL_EMAIL_IN_USE));
	}

	/**
	 * moa 010 FR-016: 연동 대기 쿠키가 있어야 한다.
	 *
	 * @throws ServiceException 쿠키가 없거나 만료·위조면 A009
	 */
	public OAuthLinkPending requireLinkPending(Optional<OAuthLinkPending> pending) {
		return pending.orElseThrow(() -> new ServiceException(ErrorCode.OAUTH_FAILED));
	}

	/**
	 * moa 010 FR-016: 연동할 회원의 비밀번호를 확인한다. 대상 자격은 부르기 전에 {@link #requireLinkTarget}으로,
	 * 임시 잠금은 부르는 쪽이 019 LoginFailureService로 먼저 본다 (research R15).
	 * 대상을 찾지 못해도 더미 해시와 비교해 걸리는 시간을 같게 한다. 틀리면 아이디·비밀번호 로그인과 같은 실패 이력(A006)을 남긴다.
	 *
	 * @param loginId 대상 회원의 아이디 (실패 이력과 실패 기록의 키)
	 * @throws ServiceException 비밀번호가 틀리면 A006
	 */
	public void requirePassword(Long userId, String loginId, String rawPassword) {
		Optional<User> user = userReader.find(userId).filter(User::hasPassword);
		String hash = user.map(User::getPassword).orElse(DUMMY_HASH);
		boolean matches = passwordEncoder.matches(rawPassword, hash);
		if (user.isEmpty() || !matches) {
			eventPublisher.publishEvent(LoginAttemptedEvent.failed(loginId, ErrorCode.INVALID_CREDENTIALS.getCode()));
			throw new ServiceException(ErrorCode.INVALID_CREDENTIALS);
		}
	}

	/**
	 * moa 010 FR-016: 비밀번호를 맞힌 뒤 소셜 계정을 그 회원에 잇는다. 부르는 쪽의 트랜잭션에서 부른다.
	 * 연결 직전에 대상 회원 행을 잠그고 자격·회원 이메일·이메일 점유·소셜 계정이 아직 어디에도 연결되지 않았는지를 다시 본다.
	 *
	 * @throws ServiceException 대상이 그사이 연동할 수 없게 됨 A015, 그 소셜 계정이 그사이 다른 회원에 연결됨 A012
	 */
	public UserDto link(Long userId, SocialProvider provider, String subject, String email, String name) {
		User user = userReader.findForUpdateIncludingWithdrawn(userId)
			.filter(SocialAccountService::isLinkable)
			.filter(found -> isMemberEmailOf(found.getId(), email))
			.orElseThrow(() -> new ServiceException(ErrorCode.SOCIAL_EMAIL_IN_USE));
		boolean claimedBySameUser = emailClaims.ownerOf(email).map(owner -> owner.userId().equals(userId))
			.orElse(false);
		if (!claimedBySameUser) {
			throw new ServiceException(ErrorCode.SOCIAL_EMAIL_IN_USE);
		}
		if (userSocialAccountReader.findByProviderAndSubject(provider, subject).isPresent()) {
			throw new ServiceException(ErrorCode.SOCIAL_ACCOUNT_IN_USE);
		}
		saveSocialAccount(new UserSocialAccount(userId, provider, subject, email, name, LocalDateTime.now()));
		return UserDto.from(user);
	}

	/**
	 * moa 022: 연동 대기 쿠키가 있고 본인 확인 방법이 맞아야 한다. 비밀번호 연동은 코드 쿠키를, 코드 연동은 비밀번호 쿠키를 받지 않는다
	 * (specs/022-naver-login plan P4)
	 *
	 * @throws ServiceException 쿠키가 없거나 만료·위조, 방법이 다르면 A009
	 */
	public OAuthLinkPending requireLinkPending(Optional<OAuthLinkPending> pending, OAuthLinkPending.Method method) {
		return pending.filter(found -> found.method() == method)
			.filter(found -> method != OAuthLinkPending.Method.CODE || found.verificationId() != null)
			.orElseThrow(() -> new ServiceException(ErrorCode.OAUTH_FAILED));
	}

	/** moa 022: 제공자 이메일로 쓸 수 있는 값의 길이 (019 이메일 칸과 같다) */
	private static final int EMAIL_MAX_LENGTH = 254;

	/**
	 * moa 022: 제공자가 준 이메일을 정규화한다. 없거나 이메일 모양이 아니면 빈 값 (네이버 이메일 미동의, specs/022-naver-login US4-AC1)
	 */
	public static Optional<String> usableEmail(String raw) {
		String email = EmailNormalizer.normalize(raw);
		if (email == null || email.length() > EMAIL_MAX_LENGTH || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
			return Optional.empty();
		}
		return Optional.of(email);
	}

	/**
	 * moa 022: 이메일 확인 대기 쿠키가 있어야 한다 (specs/022-naver-login contracts "email-code")
	 *
	 * @throws ServiceException 쿠키가 없거나 만료·위조면 A009
	 */
	public OAuthEmailPending requireEmailPending(Optional<OAuthEmailPending> pending) {
		return pending.orElseThrow(() -> new ServiceException(ErrorCode.OAUTH_FAILED));
	}

	/**
	 * moa 022: 이메일을 확인하지 않는 제공자(네이버)의 가입 대기는 moa 코드 확인 행이 있어야 한다 (specs/022-naver-login FR-005)
	 *
	 * @throws ServiceException 없으면 A009
	 */
	public void requireVerifiedEmail(OAuthSignup signup) {
		if (!signup.provider().verifiesEmail() && signup.verificationId() == null) {
			throw new ServiceException(ErrorCode.OAUTH_FAILED);
		}
	}

	/**
	 * moa 022: 네이버 이메일 코드를 맞힌 뒤 그 이메일의 주인을 본다 (specs/022-naver-login US1-AC3, US3-AC1·AC6, plan P3).
	 * 점유가 없으면 빈 값(새 가입), 코드로 연동할 수 있는 주인이면 그 회원. 정지는 부르는 쪽이 021로 본다
	 *
	 * @param email 정규화한 이메일 (코드를 맞힌 것)
	 * @throws ServiceException 주인이 있지만 연동할 수 없으면 A015 (사유를 가리지 않는다)
	 */
	public Optional<CodeLinkTarget> findCodeLinkOwner(SocialProvider provider, String email) {
		Optional<EmailClaims.Owner> owner = emailClaims.ownerOf(email);
		if (owner.isEmpty()) {
			if (userSocialAccountReader.existsByEmail(email)) {
				throw new ServiceException(ErrorCode.SOCIAL_EMAIL_IN_USE);
			}
			return Optional.empty();
		}
		return Optional.of(requireCodeLinkTarget(owner.get().userId(), provider, email));
	}

	/**
	 * moa 022: 코드 연동 대상을 지금 상태로 다시 본다 (연동 화면을 열 때, 연동하기 전). 그 이메일의 점유 주인이 그 회원이고,
	 * 코드로 연동할 수 있어야 한다
	 *
	 * @throws ServiceException 대상이 연동할 수 없게 되었으면 A015
	 */
	public CodeLinkTarget requireCodeLinkTarget(Long userId, SocialProvider provider, String email) {
		boolean owned = emailClaims.ownerOf(email).map(owner -> owner.userId().equals(userId)).orElse(false);
		return userReader.find(userId)
			.filter(user -> owned)
			.filter(user -> isCodeLinkable(user, provider))
			.map(user -> new CodeLinkTarget(user.getId(), user.getLoginId(), user.getName(),
				userProfileReader.find(user.getId()).map(UserProfile::getNicknameTag).orElse(null)))
			.orElseThrow(() -> new ServiceException(ErrorCode.SOCIAL_EMAIL_IN_USE));
	}

	/**
	 * moa 022: 코드로 확인한 소셜 계정을 점유 주인에 잇는다 (specs/022-naver-login US3-AC3·AC8). 부르는 쪽의 트랜잭션에서 부른다.
	 * 회원 행을 잠그고 자격·점유·이 제공자 연결 없음·소셜 계정이 어디에도 없음을 다시 본다. 이메일은 확인된 것으로 저장한다
	 *
	 * @throws ServiceException 대상이 그사이 연동할 수 없게 됨 A015, 그 소셜 계정이 그사이 다른 회원에 연결됨 A012
	 */
	public UserDto linkVerified(Long userId, SocialProvider provider, String subject, String email, String name) {
		User user = userReader.findForUpdateIncludingWithdrawn(userId)
			.filter(found -> isCodeLinkable(found, provider))
			.orElseThrow(() -> new ServiceException(ErrorCode.SOCIAL_EMAIL_IN_USE));
		boolean claimedBySameUser = emailClaims.ownerOf(email).map(owner -> owner.userId().equals(userId))
			.orElse(false);
		if (!claimedBySameUser) {
			throw new ServiceException(ErrorCode.SOCIAL_EMAIL_IN_USE);
		}
		if (userSocialAccountReader.findByProviderAndSubject(provider, subject).isPresent()) {
			throw new ServiceException(ErrorCode.SOCIAL_ACCOUNT_IN_USE);
		}
		saveSocialAccount(new UserSocialAccount(userId, provider, subject, email, true, name, LocalDateTime.now()));
		return UserDto.from(user);
	}

	/**
	 * moa 022: 코드로 연동할 수 있는 회원: 활동 중(탈퇴·지움 아님), USER, 관리자 잠금 아님, 이 제공자 연결 없음.
	 * 비밀번호·회원 이메일은 보지 않는다(소셜 회원도 대상, specs/022-naver-login plan P4)
	 */
	private boolean isCodeLinkable(User user, SocialProvider provider) {
		return !user.isWithdrawn() && user.getRole() == Role.USER && !user.isLocked()
			&& userSocialAccountReader.findByUserIdAndProvider(user.getId(), provider).isEmpty();
	}

	/** 연동할 수 있는 기본 회원: 활동 중(탈퇴·지움 아님), USER, 비밀번호 있음, 관리자 잠금 아님 (research R15) */
	private Optional<User> findLinkTarget(Long userId) {
		return userReader.find(userId).filter(SocialAccountService::isLinkable);
	}

	private static boolean isLinkable(User user) {
		return !user.isWithdrawn() && user.getRole() == Role.USER && user.hasPassword() && !user.isLocked();
	}

	private boolean isMemberEmailOf(Long userId, String email) {
		return userEmailReader.findByUserId(userId).map(found -> found.getEmail().equals(email)).orElse(false);
	}

	/**
	 * @throws ServiceException 가입 대기 쿠키가 없거나 만료·위조면 A009
	 */
	public OAuthSignup requireSignup(Optional<OAuthSignup> signup) {
		return signup.orElseThrow(() -> new ServiceException(ErrorCode.OAUTH_FAILED));
	}

	/**
	 * 닉네임·약관 동의를 받아 회원을 만든다 (FR-002·FR-005·FR-013, research R5·R14). 회원·프로필(태그)·연결·동의 2행을
	 * 부르는 쪽의 한 트랜잭션에서 만든다.
	 * <p>
	 * 태그 유일 제약 위반(같은 닉네임 동시 가입)은 그대로 던져 부르는 쪽이 새 트랜잭션으로 다시 하게 한다.
	 * 마지막 시도에서도 걸리면 B201로 바꾼다.
	 *
	 * @param lastAttempt 태그 충돌 때 다시 하지 않을 마지막 시도인지
	 * @throws ServiceException 닉네임 규칙 V001, 약관 A017, 이메일 중복 A015, 같은 소셜 계정이 이미 가입 A012,
	 *     태그가 다 참 B201
	 * @throws DataIntegrityViolationException 마지막 시도가 아닌데 태그 유일 제약에 걸림
	 */
	public UserDto signUp(OAuthSignup signup, String rawNickname, List<TermsAgreementDto> agreements,
		boolean lastAttempt) {
		String nickname = NicknamePolicy.validate(rawNickname);
		Map<TermsType, String> agreed = memberSignupSupport.requireCurrentTerms(agreements);
		if (emailClaims.ownerOf(signup.email()).isPresent() || userSocialAccountReader.existsByEmail(signup.email())) {
			throw new ServiceException(ErrorCode.SOCIAL_EMAIL_IN_USE);
		}
		LocalDateTime now = LocalDateTime.now();

		User user = userWriter.save(new User(newLoginId(), null, nickname, Role.USER));
		memberSignupSupport.saveProfile(user.getId(), nickname, lastAttempt);
		saveSocialAccount(new UserSocialAccount(user.getId(), signup.provider(), signup.subject(), signup.email(),
			signup.name(), now));
		// moa 019 T039: 이메일을 점유한다. 같은 소셜 계정의 동시 가입은 위 연결 유일 제약(A012)이 먼저 막는다
		if (!emailClaims.claim(user.getId(), signup.email())) {
			throw new ServiceException(ErrorCode.SOCIAL_EMAIL_IN_USE);
		}
		memberSignupSupport.saveAgreements(user.getId(), agreed, now);
		return UserDto.from(user);
	}

	private void saveSocialAccount(UserSocialAccount account) {
		try {
			userSocialAccountWriter.save(account);
		} catch (DataIntegrityViolationException ex) {
			if (mentions(ex, SOCIAL_ACCOUNT_CONSTRAINT)) {
				throw new ServiceException(ErrorCode.SOCIAL_ACCOUNT_IN_USE);
			}
			throw ex;
		}
	}

	/** s_ + 영소문자·숫자 12자. 지우지 않은 회원과 겹치면 다시 */
	private String newLoginId() {
		while (true) {
			StringBuilder id = new StringBuilder(LOGIN_ID_PREFIX);
			for (int i = 0; i < LOGIN_ID_RANDOM_LENGTH; i++) {
				id.append(LOGIN_ID_CHARS.charAt(RANDOM.nextInt(LOGIN_ID_CHARS.length())));
			}
			if (userReader.findByLoginId(id.toString()).isEmpty()) {
				return id.toString();
			}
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
