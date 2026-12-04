package com.moa.api.service.user;

import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.moa.api.entity.user.User;
import com.moa.api.entity.user.UserEmail;
import com.moa.api.repository.reader.user.UserEmailReader;
import com.moa.api.repository.reader.user.UserReader;
import com.moa.api.service.auth.PasswordPolicy;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;

import lombok.RequiredArgsConstructor;

/**
 * 이메일 코드로 비밀번호 재설정 (specs/019-basic-signup US3, research R10).
 * 부르는 쪽(Application)의 트랜잭션에서 부른다. 계정이 있는지는 응답·오류로 드러내지 않는다 (FR-014).
 */
@Service
@RequiredArgsConstructor
public class PasswordResetService {

	/** 오류를 달 칸 (contracts/auth-api.md "비밀번호 재설정") */
	public static final String FIELD = "newPassword";

	private final UserReader userReader;
	private final UserEmailReader userEmailReader;
	private final PasswordEncoder passwordEncoder;

	/**
	 * 재설정 코드 메일을 받을 회원 (research R10, US3-AC2·AC8). 회원 이메일(019)로 등록돼 있고, 기본 조회로 찾히고(탈퇴·지움 아님),
	 * 비밀번호가 있고, 관리자 잠금이 아닌 회원이다. 아니면 빈 값이다(메일을 보내지 않는다).
	 *
	 * @param normalizedEmail EmailNormalizer로 정규화한 이메일
	 */
	public Optional<Long> mailTarget(String normalizedEmail) {
		return userEmailReader.findByEmail(normalizedEmail)
			.map(UserEmail::getUserId)
			.flatMap(userReader::find)
			.filter(PasswordResetService::canReset)
			.map(User::getId);
	}

	/**
	 * 코드를 맞힌 회원의 아이디 (US3-AC3). 그사이 탈퇴·관리자 잠금 등으로 재설정할 수 없게 됐으면 A503이다.
	 */
	public String loginIdOf(Long userId) {
		return resettable(userId).getLoginId();
	}

	/**
	 * 새 비밀번호로 바꾸고 비밀번호 변경 요구를 푼다 (FR-013, US3-AC4). 다른 기기 로그인 끊기는 부르는 쪽이 커밋 뒤에 한다.
	 *
	 * @return 그 회원의 아이디 (부르는 쪽이 로그인 실패 기록을 지운다, FR-016)
	 * @throws ServiceException 재설정할 수 없는 회원이면 A503, 규칙에 맞지 않으면 V001 (칸 newPassword)
	 */
	public String reset(Long userId, String newPassword) {
		User user = resettable(userId);
		PasswordPolicy.validate(newPassword, user.getLoginId(), FIELD);
		user.changePassword(passwordEncoder.encode(newPassword));
		return user.getLoginId();
	}

	private User resettable(Long userId) {
		return userReader.find(userId)
			.filter(PasswordResetService::canReset)
			.orElseThrow(() -> new ServiceException(ErrorCode.PASSWORD_RESET_EXPIRED));
	}

	private static boolean canReset(User user) {
		return user.hasPassword() && !user.isLocked();
	}
}
