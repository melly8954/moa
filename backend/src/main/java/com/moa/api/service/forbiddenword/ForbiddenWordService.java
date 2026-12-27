package com.moa.api.service.forbiddenword;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordBulkResult;
import com.moa.api.dto.forbiddenword.ForbiddenWordDto;
import com.moa.api.dto.forbiddenword.ForbiddenWordFilter;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;
import com.moa.api.dto.forbiddenword.ForbiddenWordUpdate;
import com.moa.api.entity.forbiddenword.ForbiddenWord;
import com.moa.api.repository.reader.forbiddenword.ForbiddenWordReader;
import com.moa.api.repository.writer.forbiddenword.ForbiddenWordWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.response.ErrorResponse.FieldError;

import lombok.RequiredArgsConstructor;

/**
 * 금칙어 관리 (specs/025-forbidden-words FR-009~FR-012). 맞춘 비교 값이 같은 키워드는 종류와 상관없이 하나만 둔다.
 * 지우기는 하드 삭제다 (research R5).
 */
@Service
@RequiredArgsConstructor
public class ForbiddenWordService {

	/** 키워드 원래 글 최대 길이 (코드 포인트, research R4) */
	public static final int MAX_KEYWORD_LENGTH = 30;
	/** 일괄 등록 최대 줄 수 (빈 줄 제외, research R4) */
	public static final int MAX_BULK_LINES = 500;

	private final ForbiddenWordReader forbiddenWordReader;
	private final ForbiddenWordWriter forbiddenWordWriter;

	public Page<ForbiddenWordDto> getPage(ForbiddenWordFilter filter, Pageable pageable) {
		return forbiddenWordReader.findPage(filter, pageable).map(ForbiddenWordDto::from);
	}

	public List<String> getKeywords(ForbiddenWordFilter filter) {
		return forbiddenWordReader.findKeywords(filter);
	}

	/**
	 * @throws ServiceException 칸 오류 V001(keyword, action), 겹침 B601
	 */
	public ForbiddenWordDto create(@Nullable String rawKeyword, ForbiddenWordType type,
		@Nullable ForbiddenWordAction action) {
		Validated word = validate(rawKeyword, type, action);
		if (forbiddenWordReader.existsCompareKey(word.compareKey())) {
			throw duplicate();
		}
		try {
			return ForbiddenWordDto.from(forbiddenWordWriter.saveAndFlush(
				new ForbiddenWord(word.keyword(), word.compareKey(), type, action)));
		} catch (DataIntegrityViolationException e) {
			throw duplicate();
		}
	}

	/**
	 * @throws ServiceException 없으면 R001, 칸 오류 V001, 겹침 B601
	 */
	public ForbiddenWordUpdate update(Long id, @Nullable String rawKeyword, ForbiddenWordType type,
		@Nullable ForbiddenWordAction action) {
		ForbiddenWord found = require(id);
		ForbiddenWordDto before = ForbiddenWordDto.from(found);
		Validated word = validate(rawKeyword, type, action);
		if (forbiddenWordReader.existsCompareKeyOtherThan(word.compareKey(), id)) {
			throw duplicate();
		}
		found.change(word.keyword(), word.compareKey(), type, action);
		try {
			forbiddenWordWriter.flush();
		} catch (DataIntegrityViolationException e) {
			throw duplicate();
		}
		return new ForbiddenWordUpdate(before, ForbiddenWordDto.from(found));
	}

	/**
	 * @return 지운 금칙어 (작업 이력용)
	 * @throws ServiceException 없으면 R001
	 */
	public ForbiddenWordDto delete(Long id) {
		ForbiddenWord found = require(id);
		ForbiddenWordDto deleted = ForbiddenWordDto.from(found);
		forbiddenWordWriter.delete(found);
		return deleted;
	}

	/**
	 * 여러 줄을 한 번에 등록한다 (FR-011). 줄마다 앞뒤 공백을 지우고 빈 줄은 세지 않는다.
	 * 이미 있음·요청 안 겹침·맞춘 뒤 빈 줄·30자 넘는 줄은 건너뛴다.
	 *
	 * @throws ServiceException 줄이 없거나 500줄을 넘으면 V001(text), 처리 방식 규칙 V001(action), 동시에 같은 키워드가 들어오면 B601
	 */
	public ForbiddenWordBulkResult bulkCreate(@Nullable String text, ForbiddenWordType type,
		@Nullable ForbiddenWordAction action) {
		validateAction(type, action);
		List<String> lines = text == null ? List.of()
			: text.lines().map(String::strip).filter(line -> !line.isEmpty()).toList();
		if (lines.isEmpty()) {
			throw invalid("text", "등록할 키워드를 입력해 주세요.");
		}
		if (lines.size() > MAX_BULK_LINES) {
			throw invalid("text", "한 번에 " + MAX_BULK_LINES + "줄까지 등록할 수 있습니다.");
		}
		Set<String> taken = new HashSet<>(forbiddenWordReader.findAllCompareKeys());
		List<ForbiddenWord> words = new ArrayList<>();
		for (String line : lines) {
			String compareKey = ForbiddenWordMatcher.compareKey(type, line);
			if (line.codePointCount(0, line.length()) > MAX_KEYWORD_LENGTH || compareKey.isEmpty()
				|| !taken.add(compareKey)) {
				continue;
			}
			words.add(new ForbiddenWord(line, compareKey, type, action));
		}
		try {
			forbiddenWordWriter.saveAllAndFlush(words);
		} catch (DataIntegrityViolationException e) {
			throw duplicate();
		}
		return new ForbiddenWordBulkResult(words.size(), lines.size() - words.size());
	}

	private ForbiddenWord require(Long id) {
		return forbiddenWordReader.find(id).orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
	}

	private static Validated validate(@Nullable String rawKeyword, ForbiddenWordType type,
		@Nullable ForbiddenWordAction action) {
		String keyword = rawKeyword == null ? "" : rawKeyword.strip();
		if (keyword.isEmpty()) {
			throw invalid("keyword", "키워드를 입력해 주세요.");
		}
		if (keyword.codePointCount(0, keyword.length()) > MAX_KEYWORD_LENGTH) {
			throw invalid("keyword", "키워드는 " + MAX_KEYWORD_LENGTH + "자까지 쓸 수 있습니다.");
		}
		String compareKey = ForbiddenWordMatcher.compareKey(type, keyword);
		if (compareKey.isEmpty()) {
			throw invalid("keyword", "글자가 없는 키워드는 등록할 수 없습니다.");
		}
		validateAction(type, action);
		return new Validated(keyword, compareKey);
	}

	private static void validateAction(ForbiddenWordType type, @Nullable ForbiddenWordAction action) {
		switch (type) {
			case PROFANITY -> {
				if (action == null) {
					throw invalid("action", "욕설은 처리 방식을 골라야 합니다.");
				}
			}
			case RESERVED -> {
				if (action != ForbiddenWordAction.BLOCK) {
					throw invalid("action", "예약어는 막기만 쓸 수 있습니다.");
				}
			}
			case EXCEPTION -> {
				if (action != null) {
					throw invalid("action", "예외 단어는 처리 방식이 없습니다.");
				}
			}
		}
	}

	private static ServiceException invalid(String field, String message) {
		return new ServiceException(ErrorCode.INVALID_INPUT, ErrorCode.INVALID_INPUT.getMessage(),
			List.of(new FieldError(field, message)));
	}

	private static ServiceException duplicate() {
		return new ServiceException(ErrorCode.FORBIDDEN_WORD_DUPLICATE);
	}

	private record Validated(String keyword, String compareKey) {
	}
}
