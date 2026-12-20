package com.moa.api.service.user;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.moa.api.dto.user.CredentialTarget;
import com.moa.api.dto.user.TermsAgreementDto;
import com.moa.api.dto.user.UserDto;
import com.moa.api.entity.auth.MailKind;
import com.moa.api.entity.user.User;
import com.moa.api.entity.user.UserEmail;
import com.moa.api.entity.user.UserProfile;
import com.moa.api.repository.reader.user.UserProfileReader;
import com.moa.api.repository.reader.user.UserReader;
import com.moa.api.repository.reader.user.UserSocialAccountReader;
import com.moa.api.repository.writer.user.UserEmailWriter;
import com.moa.api.repository.writer.user.UserWriter;
import com.moa.api.service.auth.LoginIdPolicy;
import com.moa.api.service.auth.PasswordPolicy;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.mail.AccountNotice;
import com.moa.common.mail.AuthMailProperties;
import com.moa.common.security.Role;
import com.moa.common.terms.TermsType;

import lombok.RequiredArgsConstructor;

/**
 * 아이디·비밀번호 가입의 회원 쪽 (specs/019-basic-signup FR-001·FR-003·FR-004·FR-009·FR-010, research R8·R9).
 * 인증 코드를 한 번 쓰는 것(auth)은 Application이 먼저 부르고, 회원·이메일 점유·회원 이메일·프로필·약관은 여기서
 * 부르는 쪽의 한 트랜잭션에 만든다.
 */
@Service
@RequiredArgsConstructor
public class EmailSignupService {

	private static final String PASSWORD_FIELD = "password";
	private static final String USER_EMAIL_CONSTRAINT = "uk_user_email_email";
	private static final String LOGIN_ID_CONSTRAINT = "uk_user_login_id_active_key";

	private final UserReader userReader;
	private final UserWriter userWriter;
	private final UserEmailWriter userEmailWriter;
	private final EmailClaims emailClaims;
	private final MemberSignupSupport memberSignupSupport;
	private final PasswordEncoder passwordEncoder;
	// moa 019 FR-025: 아이디·비밀번호를 더할 소셜 회원의 닉네임 태그·제공자 (2026-12-04)
	private final UserProfileReader userProfileReader;
	private final UserSocialAccountReader userSocialAccountReader;
	private final WithdrawalProperties withdrawalProperties;
	private final AuthMailProperties authMailProperties;

	/**
	 * 코드 받기 때 보낼 메일.
	 *
	 * @param kind 인증 요청 행에 남길 메일 종류
	 * @param notice 관리자 삭제 안내에 넣을 값. 그 밖의 메일은 null
	 */
	public record SignupMail(MailKind kind, @Nullable AccountNotice notice) {
	}

	/**
	 * 코드 받기 때 보낼 메일을 고른다 (FR-005, research R2 "메일 종류와 연동"). 아무도 쓰지 않는 이메일과 아이디·비밀번호를 더할 수 있는
	 * 소셜 회원(FR-025)의 이메일이면 코드, 관리자가 지운 지 유예 기간 안의 회원이면 관리자 삭제 안내(018 US5-AC14, 2026-12-13),
	 * 그 밖(회원 이메일, 탈퇴 유예, 더할 수 없는 회원)이면 안내 메일이다.
	 * <p>
	 * 주인이 있으면 갈래와 상관없이 그 회원 행을 상태와 상관없이 한 번 읽는다(`findInAnyState`). 메일 종류만 가르면 되므로 닉네임 태그·제공자는
	 * 읽지 않는다. 갈래마다 조회 수 차이를 늘리지 않아 응답 시간으로 드러나지 않게 한다(주인 없음 1번, 주인 있음 3번)
	 */
	public SignupMail signupMail(String normalizedEmail) {
		Optional<EmailClaims.Owner> owner = emailClaims.ownerOf(normalizedEmail);
		if (owner.isEmpty()) {
			return new SignupMail(MailKind.CODE, null);
		}
		Optional<User> user = userReader.findInAnyState(owner.get().userId());
		LocalDateTime now = LocalDateTime.now();
		Optional<User> deleted = user.filter(found -> isAdminDeletedInGrace(found, now));
		if (deleted.isPresent()) {
			LocalDateTime deletedAt = deleted.get().getDeletedAt();
			return new SignupMail(MailKind.DELETED_BY_ADMIN, new AccountNotice(null, NoticeTimes.format(deletedAt),
				NoticeTimes.format(withdrawalProperties.purgeAt(deletedAt)), authMailProperties.supportContact()));
		}
		boolean addable = !owner.get().memberEmail()
			&& user.filter(found -> !found.isDeleted() && isAddable(found)).isPresent();
		return new SignupMail(addable ? MailKind.CODE : MailKind.ALREADY_REGISTERED, null);
	}

	/** 관리자가 지웠고(스스로 탈퇴 아님) 아직 파기하지 않았으며 유예 기간 안이다. 로그인 A404와 같은 기준이다 (UserRepository.ADMIN_DELETED) */
	private boolean isAdminDeletedInGrace(User user, LocalDateTime now) {
		return user.isDeleted() && !user.isWithdrawn() && user.getPurgedAt() == null
			&& withdrawalProperties.recoverable(user.getDeletedAt(), now);
	}

	/**
	 * 코드를 맞힌 뒤 갈 곳을 그 시점의 이메일 점유 주인으로 정한다 (contracts "코드 확인", US5-AC5·AC7).
	 *
	 * @return 비었으면 새 가입, 있으면 아이디·비밀번호를 더할 소셜 회원
	 * @throws ServiceException 그사이 주인이 생겼고 더할 수 없으면 B506(주인의 회원 이메일) 또는 B507
	 */
	public Optional<CredentialTarget> requireSignupTarget(String normalizedEmail) {
		Optional<EmailClaims.Owner> owner = emailClaims.ownerOf(normalizedEmail);
		if (owner.isEmpty()) {
			return Optional.empty();
		}
		return Optional.of(findCredentialTarget(owner.get()).orElseThrow(() -> emailTaken(owner.get())));
	}

	/** 더할 수 있는 소셜 회원: 회원 이메일이 아님, 활동 중(탈퇴·지움 아님), USER, 비밀번호 없음, 관리자 잠금 아님 */
	private Optional<CredentialTarget> findCredentialTarget(EmailClaims.Owner owner) {
		if (owner.memberEmail()) {
			return Optional.empty();
		}
		return userReader.find(owner.userId())
			.filter(EmailSignupService::isAddable)
			.map(user -> new CredentialTarget(user.getId(), user.getName(),
				userProfileReader.find(user.getId()).map(UserProfile::getNicknameTag).orElse(null),
				userSocialAccountReader.providersOf(List.of(user.getId())).getOrDefault(user.getId(), List.of())));
	}

	private static boolean isAddable(User user) {
		return !user.isWithdrawn() && user.getRole() == Role.USER && !user.hasPassword() && !user.isLocked();
	}

	/** B506·B507 가르기 (T040): 점유 주인의 회원 이메일이 그 이메일이면 B506, 아니면 B507 */
	private static ServiceException emailTaken(EmailClaims.Owner owner) {
		return new ServiceException(owner.memberEmail() ? ErrorCode.EMAIL_ALREADY_REGISTERED
			: ErrorCode.EMAIL_USED_BY_SOCIAL);
	}

	/**
	 * 회원을 만든다. 회원 → 이메일 점유 → 회원 이메일 → 프로필(태그) → 약관 동의 순서다 (T022).
	 * 회원 이메일은 점유가 성공(flush)한 뒤에만 저장한다.
	 * <p>
	 * 태그 유일 제약 위반(같은 닉네임 동시 가입)은 그대로 던져 부르는 쪽이 새 트랜잭션으로 다시 하게 한다.
	 *
	 * @param email 쿠키의 정규화한 이메일
	 * @param verifiedAt 코드를 맞힌 시각
	 * @param lastAttempt 태그 충돌 때 다시 하지 않을 마지막 시도인지
	 * @throws ServiceException 아이디·비밀번호·닉네임 규칙 V001, 약관 A017, 이미 쓰는 아이디 B508, 이메일을 그사이 다른 회원이 씀 B506,
	 *     태그가 다 참 B201
	 * @throws DataIntegrityViolationException 마지막 시도가 아닌데 태그 유일 제약에 걸림
	 */
	public UserDto signUp(String email, LocalDateTime verifiedAt, String rawLoginId, String password,
		String rawNickname, List<TermsAgreementDto> agreements, boolean lastAttempt) {
		String loginId = LoginIdPolicy.validate(rawLoginId);
		PasswordPolicy.validate(password, loginId, PASSWORD_FIELD);
		String nickname = NicknamePolicy.validate(rawNickname);
		Map<TermsType, String> agreed = memberSignupSupport.requireCurrentTerms(agreements);
		// 탈퇴 유예 회원의 아이디도 막는다 (research R8, T023: findByLoginId가 native·active_key=1 행·대소문자 무시)
		if (userReader.findByLoginId(loginId).isPresent()) {
			throw new ServiceException(ErrorCode.LOGIN_ID_TAKEN);
		}
		// 그사이 주인이 생겼으면 그 주인으로 B506·B507을 가른다 (T040, US5-AC5)
		Optional<EmailClaims.Owner> owner = emailClaims.ownerOf(email);
		if (owner.isPresent()) {
			throw emailTaken(owner.get());
		}
		LocalDateTime now = LocalDateTime.now();

		User user = userWriter.save(new User(loginId, passwordEncoder.encode(password), nickname, Role.USER));
		// 점유 표가 유일성의 기준이다. 남의 것이면 트랜잭션을 되돌린다.
		// 위 확인과 이 사이에 함께 가입한 경우다. 점유 저장이 실패한 세션은 다시 조회하지 않는다(Hibernate는 예외 뒤
		// flush를 보장하지 않는다). 그래서 주인을 다시 찾지 않고 B506으로 알린다
		if (!emailClaims.claim(user.getId(), email)) {
			throw new ServiceException(ErrorCode.EMAIL_ALREADY_REGISTERED);
		}
		saveUserEmail(new UserEmail(user.getId(), email, verifiedAt));
		memberSignupSupport.saveProfile(user.getId(), nickname, lastAttempt);
		memberSignupSupport.saveAgreements(user.getId(), agreed, now);
		return UserDto.from(user);
	}

	/**
	 * moa 019 FR-025: 소셜 회원(비밀번호 없음)에 아이디·비밀번호와 회원 이메일을 더한다 (research R9 "아이디·비밀번호 더하기").
	 * 부르는 쪽의 한 트랜잭션에서 부른다. 대상 행을 잠가 두 창이 함께 더해도 하나만 된다.
	 *
	 * @param userId 쿠키가 가리키는 더할 대상
	 * @param email 쿠키의 정규화한 이메일
	 * @param verifiedAt 코드를 맞힌 시각
	 * @throws ServiceException 아이디·비밀번호 규칙 V001, 이미 쓰는 아이디 B508, 그사이 대상이 더할 수 없게 됨(비밀번호가 생김, 탈퇴,
	 *     관리자 잠금, 점유가 바뀜) A502
	 */
	public UserDto addCredentials(Long userId, String email, LocalDateTime verifiedAt, String rawLoginId,
		String password) {
		String loginId = LoginIdPolicy.validate(rawLoginId);
		PasswordPolicy.validate(password, loginId, PASSWORD_FIELD);
		if (userReader.findByLoginId(loginId).isPresent()) {
			throw new ServiceException(ErrorCode.LOGIN_ID_TAKEN);
		}
		User user = userReader.findForUpdateIncludingWithdrawn(userId)
			.filter(EmailSignupService::isAddable)
			.orElseThrow(() -> new ServiceException(ErrorCode.EMAIL_SIGNUP_EXPIRED));
		boolean socialEmailOfUser = emailClaims.ownerOf(email)
			.map(owner -> owner.userId().equals(userId) && !owner.memberEmail())
			.orElse(false);
		if (!socialEmailOfUser) {
			throw new ServiceException(ErrorCode.EMAIL_SIGNUP_EXPIRED);
		}
		user.changeLoginId(loginId);
		user.changePassword(passwordEncoder.encode(password));
		// 회원 이메일을 저장하며 함께 flush한다. 아이디 유니크(동시에 같은 아이디)도 여기서 걸린다
		try {
			userEmailWriter.save(new UserEmail(userId, email, verifiedAt));
		} catch (DataIntegrityViolationException ex) {
			if (mentions(ex, LOGIN_ID_CONSTRAINT)) {
				throw new ServiceException(ErrorCode.LOGIN_ID_TAKEN);
			}
			if (mentions(ex, USER_EMAIL_CONSTRAINT)) {
				throw new ServiceException(ErrorCode.EMAIL_SIGNUP_EXPIRED);
			}
			throw ex;
		}
		return UserDto.from(user);
	}

	/**
	 * 드라이버 문구에 이메일 원문이 들어 있으므로 원인(cause)을 붙이지 않고 B506으로 바꾼다. 스택으로 로그에 남지 않게 한다
	 * (docs/privacy.md "파기 방법" 로그 파일)
	 */
	private void saveUserEmail(UserEmail userEmail) {
		try {
			userEmailWriter.save(userEmail);
		} catch (DataIntegrityViolationException ex) {
			if (mentions(ex, USER_EMAIL_CONSTRAINT)) {
				throw new ServiceException(ErrorCode.EMAIL_ALREADY_REGISTERED);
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
