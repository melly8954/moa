package com.moa.api.service.auth;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.response.ErrorResponse.FieldError;

/**
 * 이메일 가입의 로그인 아이디 규칙 (specs/019-basic-signup FR-003, 잠정). 관리자가 만드는 계정(002)의 규칙은 바꾸지 않는다.
 */
public final class LoginIdPolicy {

	public static final String FIELD = "loginId";

	/** 소문자로 바꾼 뒤: 영문 소문자로 시작, 영문 소문자·숫자·_, 4~20자 */
	private static final Pattern PATTERN = Pattern.compile("^[a-z][a-z0-9_]{3,19}$");

	/** 이것으로 시작하는 아이디는 쓰지 못한다 (잠정) */
	private static final List<String> RESERVED_PREFIXES = List.of("admin", "administrator", "root", "system", "moa",
		"operator", "support", "test");

	private LoginIdPolicy() {
	}

	/** 앞뒤 공백을 지우고 소문자로 바꾼다. null은 빈 문자열 */
	public static String normalize(String raw) {
		return raw == null ? "" : raw.strip().toLowerCase(Locale.ROOT);
	}

	/**
	 * @return 정규화한 아이디
	 * @throws ServiceException 규칙에 맞지 않거나 예약 아이디면 V001 (칸 loginId)
	 */
	public static String validate(String raw) {
		String loginId = normalize(raw);
		if (loginId.isEmpty()) {
			throw invalid("아이디를 입력해 주세요.");
		}
		if (!PATTERN.matcher(loginId).matches()) {
			throw invalid("아이디는 영문 소문자로 시작하는 4~20자의 영문 소문자, 숫자, _만 쓸 수 있습니다.");
		}
		if (RESERVED_PREFIXES.stream().anyMatch(loginId::startsWith)) {
			throw invalid("쓸 수 없는 아이디입니다.");
		}
		return loginId;
	}

	private static ServiceException invalid(String message) {
		return new ServiceException(ErrorCode.INVALID_INPUT, ErrorCode.INVALID_INPUT.getMessage(),
			List.of(new FieldError(FIELD, message)));
	}
}
