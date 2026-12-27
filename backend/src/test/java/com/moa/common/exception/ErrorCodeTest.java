package com.moa.common.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 오류 코드 값이 겹치지 않는지 본다. 프론트는 코드 값으로 화면 문구를 고르므로, 두 오류가 같은 코드를 쓰면 한쪽 문구가 다른 쪽에 보인다.
 * 2026-12-27 길드 B601과 금칙어 B601이 겹친 채 병합된 것을 다시 막는다 (금칙어는 B901로 옮김).
 */
class ErrorCodeTest {

	@Test
	@DisplayName("모든 오류 코드의 code 값은 서로 다르다")
	void codesAreUnique() {
		Map<String, List<ErrorCode>> byCode = Arrays.stream(ErrorCode.values())
			.collect(Collectors.groupingBy(ErrorCode::getCode));

		Map<String, List<ErrorCode>> duplicated = byCode.entrySet().stream()
			.filter(entry -> entry.getValue().size() > 1)
			.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

		assertThat(duplicated).as("같은 code를 쓰는 오류").isEmpty();
	}

	@Test
	@DisplayName("모든 오류 코드는 영문 대문자 한 글자(V, A, R, B, S)와 세 자리 숫자다")
	void codesFollowFormat() {
		Map<String, ErrorCode> malformed = Arrays.stream(ErrorCode.values())
			.filter(errorCode -> !errorCode.getCode().matches("[VARBS]\\d{3}"))
			.collect(Collectors.toMap(ErrorCode::getCode, Function.identity(), (a, b) -> a));

		assertThat(malformed).as("형식이 다른 code").isEmpty();
	}
}
