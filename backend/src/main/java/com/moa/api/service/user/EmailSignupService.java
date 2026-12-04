package com.moa.api.service.user;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.moa.api.dto.user.TermsAgreementDto;
import com.moa.api.dto.user.UserDto;
import com.moa.api.entity.user.User;
import com.moa.api.entity.user.UserEmail;
import com.moa.api.repository.reader.user.UserReader;
import com.moa.api.repository.writer.user.UserEmailWriter;
import com.moa.api.repository.writer.user.UserWriter;
import com.moa.api.service.auth.LoginIdPolicy;
import com.moa.api.service.auth.PasswordPolicy;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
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

	private final UserReader userReader;
	private final UserWriter userWriter;
	private final UserEmailWriter userEmailWriter;
	private final EmailClaims emailClaims;
	private final MemberSignupSupport memberSignupSupport;
	private final PasswordEncoder passwordEncoder;

	/** 이 이메일을 이미 회원(019 회원 이메일·010 소셜 연결, 탈퇴 유예 포함)이 쓰는지. 코드 받기 때 보낼 메일을 가른다 */
	public boolean isEmailInUse(String normalizedEmail) {
		return emailClaims.ownerOf(normalizedEmail).isPresent();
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
		LocalDateTime now = LocalDateTime.now();

		User user = userWriter.save(new User(loginId, passwordEncoder.encode(password), nickname, Role.USER));
		// 점유 표가 유일성의 기준이다. 남의 것이면 트랜잭션을 되돌린다 (B506·B507 가르기는 T040)
		if (!emailClaims.claim(user.getId(), email)) {
			throw new ServiceException(ErrorCode.EMAIL_ALREADY_REGISTERED);
		}
		saveUserEmail(new UserEmail(user.getId(), email, verifiedAt));
		memberSignupSupport.saveProfile(user.getId(), nickname, lastAttempt);
		memberSignupSupport.saveAgreements(user.getId(), agreed, now);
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
