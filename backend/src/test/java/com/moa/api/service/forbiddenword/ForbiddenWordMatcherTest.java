package com.moa.api.service.forbiddenword;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;

/**
 * 금칙어 맞추기 단위 테스트 (specs/025-forbidden-words FR-004~FR-006, research R7·R8). US4-AC3~AC7은 여기서 확인한다.
 */
class ForbiddenWordMatcherTest {

	private static ForbiddenWordSet.Source block(String keyword) {
		return source(ForbiddenWordType.PROFANITY, ForbiddenWordAction.BLOCK, keyword);
	}

	private static ForbiddenWordSet.Source mask(String keyword) {
		return source(ForbiddenWordType.PROFANITY, ForbiddenWordAction.MASK, keyword);
	}

	private static ForbiddenWordSet.Source exception(String keyword) {
		return source(ForbiddenWordType.EXCEPTION, null, keyword);
	}

	private static ForbiddenWordSet.Source source(ForbiddenWordType type, ForbiddenWordAction action, String keyword) {
		return new ForbiddenWordSet.Source(ForbiddenWordMatcher.compareKey(type, keyword), type, action);
	}

	private static ForbiddenWordSet set(ForbiddenWordSet.Source... sources) {
		return ForbiddenWordSet.of(List.of(sources));
	}

	private static boolean blocked(ForbiddenWordSet set, String text) {
		return ForbiddenWordMatcher.check(set, text, false).blocked();
	}

	private static String masked(ForbiddenWordSet set, String text) {
		return ForbiddenWordMatcher.check(set, text, false).text();
	}

	@ParameterizedTest(name = "US1-AC5 [{0}]")
	@ValueSource(strings = {"시발", "오늘 시발 짜증", "시 발", "시.발", "시1발", "시\n발", "ㅡ시-발ㅡ"})
	@DisplayName("US1-AC5 띄어쓰기·특수문자·숫자·줄바꿈을 끼워도 막기 욕설은 걸린다")
	void catchesBypass(String text) {
		assertThat(blocked(set(block("시발")), text)).isTrue();
	}

	@ParameterizedTest(name = "US1-AC5 대소문자 [{0}]")
	@ValueSource(strings = {"FUCK", "Fuck", "f.U.c.K"})
	@DisplayName("US1-AC5 대소문자를 바꿔도 걸린다")
	void ignoresCase(String text) {
		assertThat(blocked(set(block("fuck")), text)).isTrue();
	}

	@Test
	@DisplayName("US2-AC1 가리기 욕설은 그 글자 수만큼 *로 가린다")
	void masksKeyword() {
		assertThat(masked(set(mask("존나")), "이거 존나 어렵네")).isEqualTo("이거 ** 어렵네");
	}

	@Test
	@DisplayName("US2-AC2 사이에 끼운 띄어쓰기도 가리고, 줄바꿈은 그대로 둔다")
	void masksInsertedCharsButKeepsNewline() {
		ForbiddenWordSet set = set(mask("존나"));

		assertThat(masked(set, "존 나 좋아")).isEqualTo("*** 좋아");
		assertThat(masked(set, "존\n나 좋아")).isEqualTo("*\n* 좋아");
	}

	@Test
	@DisplayName("Edge 겹치거나 이어진 가리기 범위는 합쳐 가린다. 이모지는 글자 하나로 센다")
	void mergesOverlappingMasks() {
		ForbiddenWordSet set = set(mask("존나"), mask("나게"));

		assertThat(masked(set, "존나게 😀 좋아")).isEqualTo("*** 😀 좋아");
		assertThat(masked(set(mask("존나")), "존😀나")).isEqualTo("***");
	}

	@Test
	@DisplayName("US2-AC4 닉네임은 가리기 욕설도 막는다")
	void maskAsBlockForNickname() {
		assertThat(ForbiddenWordMatcher.check(set(mask("존나")), "존나좋아", true).blocked()).isTrue();
	}

	@Test
	@DisplayName("US2-AC5 막기와 가리기가 함께 걸리면 막는다")
	void blockWinsOverMask() {
		assertThat(blocked(set(mask("존나"), block("시발")), "존나 시발")).isTrue();
	}

	@Test
	@DisplayName("US4-AC1·AC2 예외 단어 안에서 걸린 욕설은 통과하고, 예외 단어 밖의 욕설은 걸린다")
	void exceptionWordPasses() {
		ForbiddenWordSet set = set(block("시발"), exception("시발점"));

		assertThat(blocked(set, "여기가 시발점이다")).isFalse();
		assertThat(blocked(set, "시발점에서 시발")).isTrue();
	}

	@Test
	@DisplayName("US4-AC3 영문 키워드는 바로 앞이 영문자면 걸리지 않는다(first class). 단어 처음이면 걸린다")
	void latinLeadingBoundary() {
		ForbiddenWordSet set = set(block("ass"));

		assertThat(blocked(set, "first class")).isFalse();
		assertThat(blocked(set, "ass")).isTrue();
		assertThat(blocked(set, "a.s.s")).isTrue();
		assertThat(blocked(set, "you ass!")).isTrue();
	}

	@Test
	@DisplayName("US4-AC4 영문 키워드는 뒤쪽 경계를 보지 않는다")
	void latinNoTrailingBoundary() {
		ForbiddenWordSet set = set(block("fuck"));

		assertThat(blocked(set, "fuckyou")).isTrue();
		assertThat(blocked(set, "fucking")).isTrue();
		assertThat(blocked(set, "f u c k")).isTrue();
	}

	@Test
	@DisplayName("US4-AC5 영문 오탐은 예외 단어로 통과시킨다. 예외 단어가 없으면 걸린다")
	void latinFalsePositiveByException() {
		assertThat(blocked(set(block("ass"), exception("assist")), "I assist you")).isFalse();
		assertThat(blocked(set(block("ass")), "I assist you")).isTrue();
	}

	@Test
	@DisplayName("US4-AC6 초성 욕설은 띄어 써도 걸린다")
	void initialConsonants() {
		ForbiddenWordSet set = set(block("ㅅㅂ"));

		assertThat(blocked(set, "ㅅㅂ")).isTrue();
		assertThat(blocked(set, "ㅅ ㅂ")).isTrue();
	}

	@Test
	@DisplayName("US4-AC7 숫자가 든 키워드는 숫자를 남긴 글과 비교하고, 더 긴 숫자의 일부면 걸리지 않는다")
	void digitKeywords() {
		ForbiddenWordSet set = set(block("18"), block("ㅅ1ㅂ"));

		assertThat(blocked(set, "18")).isTrue();
		assertThat(blocked(set, "1 8")).isTrue();
		assertThat(blocked(set, "ㅅ 1 ㅂ")).isTrue();
		assertThat(blocked(set, "2018년")).isFalse();
		assertThat(blocked(set, "180cm")).isFalse();
		// 알려진 오탐 (spec Edge Cases): 뒤에 숫자가 아닌 글자가 오면 걸린다
		assertThat(blocked(set, "18살")).isTrue();
	}

	@Test
	@DisplayName("US3-AC2·AC3 예약어는 닉네임 전체가 같을 때만(대소문자 무시) 걸린다")
	void reservedWholeMatch() {
		ForbiddenWordSet set = set(source(ForbiddenWordType.RESERVED, ForbiddenWordAction.BLOCK, "admin"));

		assertThat(ForbiddenWordMatcher.isReserved(set, "ADMIN")).isTrue();
		assertThat(ForbiddenWordMatcher.isReserved(set, " Admin ")).isTrue();
		assertThat(ForbiddenWordMatcher.isReserved(set, "admin_kim")).isFalse();
		assertThat(blocked(set, "admin")).isFalse();
	}

	@Test
	@DisplayName("US5-AC5 비교 값: 띄어쓰기·특수문자·대소문자를 맞추고, 글자가 없으면 빈 값, 숫자만 있으면 숫자다")
	void compareKeys() {
		assertThat(ForbiddenWordMatcher.compareKey(ForbiddenWordType.PROFANITY, "시 발")).isEqualTo("시발");
		assertThat(ForbiddenWordMatcher.compareKey(ForbiddenWordType.PROFANITY, "F.u-C k")).isEqualTo("fuck");
		assertThat(ForbiddenWordMatcher.compareKey(ForbiddenWordType.PROFANITY, "시1발")).isEqualTo("시1발");
		assertThat(ForbiddenWordMatcher.compareKey(ForbiddenWordType.PROFANITY, "!!")).isEmpty();
		assertThat(ForbiddenWordMatcher.compareKey(ForbiddenWordType.PROFANITY, "- -")).isEmpty();
		assertThat(ForbiddenWordMatcher.compareKey(ForbiddenWordType.PROFANITY, "18")).isEqualTo("18");
		assertThat(ForbiddenWordMatcher.compareKey(ForbiddenWordType.RESERVED, " Admin ")).isEqualTo("admin");
	}

	@Test
	@DisplayName("Edge 분해형 한글(NFD)도 완성형과 같이 걸린다")
	void decomposedHangul() {
		assertThat(blocked(set(block("시발")), java.text.Normalizer.normalize("시발", java.text.Normalizer.Form.NFD)))
			.isTrue();
	}

	@Test
	@DisplayName("Perf 키워드 2,000개 × 1,000자 글을 100번 검사해도 1회 평균 20ms 미만이다 (research R7)")
	void scale() {
		List<ForbiddenWordSet.Source> sources = new ArrayList<>();
		IntStream.range(0, 2000).forEach(i -> sources.add(block("키워드" + Integer.toString(i, 36) + "가")));
		ForbiddenWordSet set = ForbiddenWordSet.of(sources);
		String text = "평범한 채팅 글 abc 123 ".repeat(60).substring(0, 1000);
		for (int i = 0; i < 10; i++) {
			ForbiddenWordMatcher.check(set, text, false);
		}

		long started = System.nanoTime();
		for (int i = 0; i < 100; i++) {
			ForbiddenWordMatcher.check(set, text, false);
		}
		long averageMillis = (System.nanoTime() - started) / 100 / 1_000_000;

		assertThat(averageMillis).isLessThan(20);
	}
}
