package com.moa.api.service.forbiddenword;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;

/**
 * 검사용 묶음 (specs/025-forbidden-words data-model "메모리 묶음", research R6). 불변이고 통째로 바꾼다.
 * 키워드는 로그에 넣지 않으므로 toString은 수만 보인다.
 */
public record ForbiddenWordSet(List<Entry> profanities, List<Entry> exceptions, Set<String> reservedKeys) {

	public static final ForbiddenWordSet EMPTY = new ForbiddenWordSet(List.of(), List.of(), Set.of());

	public ForbiddenWordSet {
		profanities = List.copyOf(profanities);
		exceptions = List.copyOf(exceptions);
		reservedKeys = Set.copyOf(reservedKeys);
	}

	/** 한 줄의 비교 값과 처리 방식. 비교 값은 저장된 compare_key다 */
	public record Source(String compareKey, ForbiddenWordType type, @Nullable ForbiddenWordAction action) {
	}

	public static ForbiddenWordSet of(List<Source> sources) {
		List<Entry> profanities = new ArrayList<>();
		List<Entry> exceptions = new ArrayList<>();
		Set<String> reserved = new HashSet<>();
		for (Source source : sources) {
			switch (source.type()) {
				case PROFANITY -> profanities.add(Entry.of(source.compareKey(), source.action()));
				case EXCEPTION -> exceptions.add(Entry.of(source.compareKey(), null));
				case RESERVED -> reserved.add(source.compareKey());
			}
		}
		return new ForbiddenWordSet(profanities, exceptions, reserved);
	}

	@Override
	public String toString() {
		return "ForbiddenWordSet[profanities=" + profanities.size() + ", exceptions=" + exceptions.size()
			+ ", reserved=" + reservedKeys.size() + "]";
	}

	/**
	 * 욕설·예외 단어 하나
	 *
	 * @param action 욕설의 처리 방식 (예외 단어는 null)
	 */
	public record Entry(String compareKey, boolean hasDigit, boolean latinOnly, boolean startsWithDigit,
		boolean endsWithDigit, @Nullable ForbiddenWordAction action) {

		static Entry of(String compareKey, @Nullable ForbiddenWordAction action) {
			boolean latinOnly = !compareKey.isEmpty() && compareKey.chars().allMatch(ForbiddenWordMatcher::isLatin);
			boolean startsWithDigit = !compareKey.isEmpty() && ForbiddenWordMatcher.isDigit(compareKey.charAt(0));
			boolean endsWithDigit = !compareKey.isEmpty()
				&& ForbiddenWordMatcher.isDigit(compareKey.charAt(compareKey.length() - 1));
			return new Entry(compareKey, ForbiddenWordMatcher.hasDigit(compareKey), latinOnly, startsWithDigit,
				endsWithDigit, action);
		}

		@Override
		public String toString() {
			return "Entry[action=" + action + "]";
		}
	}
}
