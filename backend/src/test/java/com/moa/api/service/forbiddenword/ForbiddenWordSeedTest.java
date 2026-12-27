package com.moa.api.service.forbiddenword;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;

/**
 * 처음 목록 (V26 마이그레이션, specs/025-forbidden-words FR-015·research R3) 확인.
 * SQL에 적은 비교 값이 Java 맞추기와 같고, 오탐·우회 목록대로 걸리고 안 걸리는지 본다.
 */
class ForbiddenWordSeedTest {

	private static final String MIGRATION = "/db/migration/V26__forbidden_words.sql";
	private static final Pattern ROW = Pattern.compile(
		"\\('([^']*)', '([^']*)', '(PROFANITY|RESERVED|EXCEPTION)', (?:'(BLOCK|MASK)'|NULL), NOW\\(6\\)");

	private static final List<Row> ROWS = new ArrayList<>();
	private static ForbiddenWordSet seed;

	private record Row(String keyword, String compareKey, ForbiddenWordType type, ForbiddenWordAction action) {
	}

	@BeforeAll
	static void readMigration() throws IOException {
		String sql;
		try (InputStream in = ForbiddenWordSeedTest.class.getResourceAsStream(MIGRATION)) {
			assertThat(in).as(MIGRATION).isNotNull();
			sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
		Matcher matcher = ROW.matcher(sql);
		while (matcher.find()) {
			ROWS.add(new Row(matcher.group(1), matcher.group(2), ForbiddenWordType.valueOf(matcher.group(3)),
				matcher.group(4) == null ? null : ForbiddenWordAction.valueOf(matcher.group(4))));
		}
		seed = ForbiddenWordSet.of(ROWS.stream()
			.map(row -> new ForbiddenWordSet.Source(row.compareKey(), row.type(), row.action()))
			.toList());
	}

	@Test
	@DisplayName("처음 목록은 84줄(막기 44, 가리기 12, 예외 단어 19, 예약어 9)이고 비교 값이 Java 맞추기와 같으며 겹치지 않는다")
	void seedMatchesJava() {
		assertThat(ROWS).hasSize(84);
		assertThat(ROWS).filteredOn(row -> row.action() == ForbiddenWordAction.BLOCK
			&& row.type() == ForbiddenWordType.PROFANITY).hasSize(44);
		assertThat(ROWS).filteredOn(row -> row.action() == ForbiddenWordAction.MASK).hasSize(12);
		assertThat(ROWS).filteredOn(row -> row.type() == ForbiddenWordType.EXCEPTION).hasSize(19)
			.allMatch(row -> row.action() == null);
		assertThat(ROWS).filteredOn(row -> row.type() == ForbiddenWordType.RESERVED).hasSize(9)
			.allMatch(row -> row.action() == ForbiddenWordAction.BLOCK);
		for (Row row : ROWS) {
			assertThat(row.compareKey()).as(row.keyword())
				.isEqualTo(ForbiddenWordMatcher.compareKey(row.type(), row.keyword()));
		}
		assertThat(ROWS).extracting(Row::compareKey).doesNotHaveDuplicates();
	}

	@Test
	@DisplayName("FR-015 처음 목록에 숫자만 있는 키워드는 없다")
	void noNumberOnlyKeyword() {
		assertThat(ROWS).noneMatch(row -> row.compareKey().chars().allMatch(Character::isDigit));
	}

	@Test
	@DisplayName("SC-006 지금 막히는 예약어 9개가 처음 목록에 그대로 있다")
	void reservedWordsKept() {
		assertThat(seed.reservedKeys()).containsExactlyInAnyOrder("admin", "administrator", "root", "system", "moa",
			"운영자", "관리자", "운영팀", "관리팀");
	}

	@ParameterizedTest(name = "오탐 아님 [{0}]")
	@ValueSource(strings = {"불이 꺼져", "위기가 닥쳐", "5개년 계획", "등신대", "끈을 졸라매다", "조개 새우", "보존 나무", "Dickens",
		"assembly", "assumption", "association", "assurance", "class", "cocktail", "scrap", "시발점"})
	@DisplayName("SC-002 처음 목록으로 평범한 말은 걸리지 않는다 (research R3 오탐 확인)")
	void noFalsePositive(String text) {
		ForbiddenWordMatcher.Result result = ForbiddenWordMatcher.check(seed, text, false);

		assertThat(result.blocked()).isFalse();
		assertThat(result.masked()).isFalse();
	}

	@ParameterizedTest(name = "걸림 [{0}]")
	@ValueSource(strings = {"ㅅ 1 ㅂ", "fuckyou", "시.발"})
	@DisplayName("SC-001 처음 목록으로 우회형도 막힌다 (research R3 우회 확인)")
	void catchesBypass(String text) {
		assertThat(ForbiddenWordMatcher.check(seed, text, false).blocked()).isTrue();
	}
}
