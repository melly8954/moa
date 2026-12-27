package com.moa.api.service.forbiddenword;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import com.moa.api.dto.forbiddenword.CheckedText;
import com.moa.api.dto.forbiddenword.FilterResult;
import com.moa.api.repository.reader.forbiddenword.ForbiddenWordReader;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.response.ErrorResponse.FieldError;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 회원 글의 금칙어 검사 (specs/025-forbidden-words FR-002~FR-006·FR-016). 글을 받는 Application이 자기 Service보다 먼저 부른다.
 * 검사는 메모리 묶음만 읽는다. 묶음은 시작할 때, 관리 작업 커밋 뒤, 30초마다 다시 읽는다 (research R6).
 * 걸린 키워드는 응답·로그 어디에도 넣지 않는다 (SC-004).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ForbiddenWordFilterService {

	/**
	 * 금칙어에 걸린 칸의 오류 문구. 프론트가 이 문구로 금칙어 오류를 구별한다 (contracts "검사 오류").
	 * 이 문구는 여기 한곳에만 둔다. 바꾸면 프론트 lib/forbidden-word.ts의 FORBIDDEN_WORD_MESSAGE도 함께 바꾼다
	 */
	public static final String BLOCKED_MESSAGE = "사용할 수 없는 말이 있습니다.";

	private final ForbiddenWordReader forbiddenWordReader;
	private final AtomicReference<ForbiddenWordSet> current = new AtomicReference<>(ForbiddenWordSet.EMPTY);

	/** 금칙어 표 전체를 읽어 묶음을 바꾼다. 실패하면 이전 묶음을 그대로 쓴다 */
	public void reload() {
		try {
			current.set(ForbiddenWordSet.of(forbiddenWordReader.findAll().stream()
				.map(word -> new ForbiddenWordSet.Source(word.getCompareKey(), word.getType(), word.getAction()))
				.toList()));
		} catch (RuntimeException e) {
			log.warn("금칙어 묶음을 다시 읽지 못했습니다. 이전 묶음을 씁니다: {}", e.getClass().getSimpleName());
		}
	}

	/**
	 * 닉네임 검사: 예약어(전체 일치)와 욕설(가리기도 막기). 형식 검사(NicknamePolicy)는 부르는 쪽이 먼저 한다.
	 *
	 * @throws ServiceException 걸리면 V001 (칸 field)
	 */
	public void checkNickname(String field, @Nullable String nickname) {
		if (nickname == null || nickname.isBlank()) {
			return;
		}
		ForbiddenWordSet set = current.get();
		if (ForbiddenWordMatcher.isReserved(set, nickname)
			|| ForbiddenWordMatcher.check(set, nickname, true).blocked()) {
			throw blocked(List.of(field));
		}
	}

	/**
	 * 욕설 검사: 막기에 걸린 칸을 모두 모아 알리고, 아니면 가린 글을 돌려준다. 예약어는 보지 않는다.
	 *
	 * @throws ServiceException 막기에 걸린 칸이 있으면 V001 (그 칸들)
	 */
	public FilterResult filter(List<CheckedText> texts) {
		ForbiddenWordSet set = current.get();
		Map<String, @Nullable String> values = new LinkedHashMap<>();
		List<String> blockedFields = new ArrayList<>();
		for (CheckedText text : texts) {
			String value = text.value();
			if (value == null || value.isEmpty()) {
				values.put(text.field(), value);
				continue;
			}
			ForbiddenWordMatcher.Result result = ForbiddenWordMatcher.check(set, value, false);
			if (result.blocked()) {
				blockedFields.add(text.field());
			}
			values.put(text.field(), result.text());
		}
		if (!blockedFields.isEmpty()) {
			throw blocked(blockedFields);
		}
		return new FilterResult(values);
	}

	/** 칸 하나 검사. 저장할 글(가렸으면 가린 글)을 돌려준다 */
	public @Nullable String filter(String field, @Nullable String value) {
		return filter(List.of(new CheckedText(field, value))).valueOf(field);
	}

	private static ServiceException blocked(List<String> fields) {
		return new ServiceException(ErrorCode.INVALID_INPUT, ErrorCode.INVALID_INPUT.getMessage(),
			fields.stream().map(field -> new FieldError(field, BLOCKED_MESSAGE)).toList());
	}
}
