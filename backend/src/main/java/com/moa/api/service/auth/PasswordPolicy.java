package com.moa.api.service.auth;

import java.util.List;

import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.response.ErrorResponse.FieldError;

/**
 * 이메일 가입·비밀번호 재설정의 비밀번호 규칙 (specs/019-basic-signup FR-004, 잠정).
 * 지금 비밀번호 변경 화면(키트)의 규칙은 바꾸지 않는다 (plan D4, 후속).
 */
public final class PasswordPolicy {

	public static final int MIN_LENGTH = 8;
	public static final int MAX_LENGTH = 100;

	private PasswordPolicy() {
	}

	/**
	 * @param field 오류를 달 칸 (가입 password, 재설정 newPassword)
	 * @param loginId 정규화한 아이디. 같으면 막는다
	 * @throws ServiceException 8~100자가 아니거나, 영문·숫자가 각각 하나 이상 없거나, 아이디와 같으면 V001
	 */
	public static void validate(String password, String loginId, String field) {
		if (password == null || password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
			throw invalid(field, "비밀번호는 8~100자여야 합니다.");
		}
		boolean letter = password.chars().anyMatch(c -> (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z'));
		boolean digit = password.chars().anyMatch(c -> c >= '0' && c <= '9');
		if (!letter || !digit) {
			throw invalid(field, "비밀번호에 영문과 숫자를 하나 이상씩 넣어 주세요.");
		}
		if (loginId != null && password.equalsIgnoreCase(loginId)) {
			throw invalid(field, "아이디와 같은 비밀번호는 쓸 수 없습니다.");
		}
	}

	private static ServiceException invalid(String field, String message) {
		return new ServiceException(ErrorCode.INVALID_INPUT, ErrorCode.INVALID_INPUT.getMessage(),
			List.of(new FieldError(field, message)));
	}
}
