package com.moa.api.service.forbiddenword;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;

/**
 * 금칙어 맞추기 (specs/025-forbidden-words FR-004~FR-006, research R7·R8). Spring 없는 순수 클래스다.
 * <ul>
 * <li>글을 NFC·소문자로 맞추고 두 보기를 만든다: 숫자 없는 보기(한글 완성형·자모, 영문자), 숫자 있는 보기(위 + 숫자).
 * 보기의 글자마다 원래 글(NFC 뒤 코드 포인트)에서의 자리를 기억한다</li>
 * <li>숫자가 든 키워드는 숫자 있는 보기, 아니면 숫자 없는 보기에서 찾는다 (단순 반복, R7)</li>
 * <li>영문자만 있는 키워드는 원래 글에서 첫 글자 바로 앞이 영문자면 버린다 (앞쪽 경계만)</li>
 * <li>숫자로 시작·끝나는 키워드는 숫자 있는 보기에서 바로 앞·뒤가 숫자면 버린다 (더 긴 숫자의 일부)</li>
 * <li>걸린 자리의 원래 범위가 예외 단어 한 자리의 원래 범위 안에 다 들어가면 통과다</li>
 * <li>막기가 하나라도 있으면 막는다. 아니면 가리기 범위를 합쳐 줄바꿈이 아닌 글자를 코드 포인트마다 * 하나로 바꾼다</li>
 * </ul>
 */
public final class ForbiddenWordMatcher {

	private ForbiddenWordMatcher() {
	}

	/**
	 * 키워드의 비교 값. 욕설·예외 단어는 숫자가 있으면 숫자 있는 보기, 없으면 숫자 없는 보기를 이은 값이다.
	 * 예약어는 닉네임 키와 같이 NFC·앞뒤 공백 제거·소문자다. 비면 등록할 수 없다
	 */
	public static String compareKey(ForbiddenWordType type, String keyword) {
		if (type == ForbiddenWordType.RESERVED) {
			return reservedKey(keyword);
		}
		Views views = Views.of(keyword);
		return hasDigit(views.withDigits) ? views.withDigits : views.plain;
	}

	/** 예약어 비교 키 (지금 NicknamePolicy.key와 같은 규칙: NFC → 앞뒤 공백 제거 → 소문자) */
	public static String reservedKey(@Nullable String text) {
		if (text == null) {
			return "";
		}
		return Normalizer.normalize(text, Normalizer.Form.NFC).strip().toLowerCase(Locale.ROOT);
	}

	/**
	 * 글을 검사한다.
	 *
	 * @param maskAsBlock 가리기도 막기로 본다 (닉네임)
	 */
	public static Result check(ForbiddenWordSet set, String text, boolean maskAsBlock) {
		if (text.isEmpty() || set.profanities().isEmpty()) {
			return Result.pass(text);
		}
		Views views = Views.of(text);
		List<Span> exceptions = new ArrayList<>();
		for (ForbiddenWordSet.Entry exception : set.exceptions()) {
			find(views, exception, exceptions);
		}
		List<Span> masks = new ArrayList<>();
		for (ForbiddenWordSet.Entry profanity : set.profanities()) {
			List<Span> hits = new ArrayList<>();
			find(views, profanity, hits);
			for (Span hit : hits) {
				if (covered(hit, exceptions)) {
					continue;
				}
				if (maskAsBlock || profanity.action() == ForbiddenWordAction.BLOCK) {
					return Result.blocked(text);
				}
				masks.add(hit);
			}
		}
		if (masks.isEmpty()) {
			return Result.pass(text);
		}
		return Result.masked(mask(views.source, masks));
	}

	/** 닉네임 전체가 예약어와 같은가 */
	public static boolean isReserved(ForbiddenWordSet set, @Nullable String nickname) {
		return set.reservedKeys().contains(reservedKey(nickname));
	}

	private static void find(Views views, ForbiddenWordSet.Entry entry, List<Span> into) {
		String view = entry.hasDigit() ? views.withDigits : views.plain;
		int[] origin = entry.hasDigit() ? views.withDigitsOrigin : views.plainOrigin;
		String key = entry.compareKey();
		if (key.isEmpty()) {
			return;
		}
		for (int at = view.indexOf(key); at >= 0; at = view.indexOf(key, at + 1)) {
			int end = at + key.length() - 1;
			if (entry.latinOnly()) {
				int first = origin[at];
				if (first > 0 && isLatin(views.source[first - 1])) {
					continue;
				}
			}
			if (entry.startsWithDigit() && at > 0 && isDigit(view.charAt(at - 1))) {
				continue;
			}
			if (entry.endsWithDigit() && end + 1 < view.length() && isDigit(view.charAt(end + 1))) {
				continue;
			}
			into.add(new Span(origin[at], origin[end]));
		}
	}

	private static boolean covered(Span hit, List<Span> exceptions) {
		for (Span exception : exceptions) {
			if (exception.start <= hit.start && hit.end <= exception.end) {
				return true;
			}
		}
		return false;
	}

	private static String mask(int[] source, List<Span> spans) {
		List<Span> sorted = new ArrayList<>(spans);
		sorted.sort(Comparator.comparingInt(Span::start));
		boolean[] hidden = new boolean[source.length];
		for (Span span : sorted) {
			for (int i = span.start; i <= span.end; i++) {
				hidden[i] = true;
			}
		}
		StringBuilder masked = new StringBuilder(source.length);
		for (int i = 0; i < source.length; i++) {
			int cp = source[i];
			if (hidden[i] && cp != '\n' && cp != '\r') {
				masked.append('*');
			} else {
				masked.appendCodePoint(cp);
			}
		}
		return masked.toString();
	}

	static boolean isLatin(int cp) {
		return (cp >= 'a' && cp <= 'z') || (cp >= 'A' && cp <= 'Z');
	}

	static boolean isDigit(int cp) {
		return cp >= '0' && cp <= '9';
	}

	static boolean isHangul(int cp) {
		return (cp >= 0xAC00 && cp <= 0xD7A3) || (cp >= 0x3131 && cp <= 0x318E);
	}

	static boolean hasDigit(String text) {
		return text.chars().anyMatch(ForbiddenWordMatcher::isDigit);
	}

	/** 원래 글(NFC 뒤 코드 포인트)과 두 보기. 보기의 글자는 모두 BMP라 char 하나가 글자 하나다 */
	private static final class Views {

		private final int[] source;
		private final String plain;
		private final int[] plainOrigin;
		private final String withDigits;
		private final int[] withDigitsOrigin;

		private Views(int[] source, String plain, int[] plainOrigin, String withDigits, int[] withDigitsOrigin) {
			this.source = source;
			this.plain = plain;
			this.plainOrigin = plainOrigin;
			this.withDigits = withDigits;
			this.withDigitsOrigin = withDigitsOrigin;
		}

		static Views of(String text) {
			int[] source = Normalizer.normalize(text, Normalizer.Form.NFC).codePoints().toArray();
			StringBuilder plain = new StringBuilder(source.length);
			StringBuilder withDigits = new StringBuilder(source.length);
			int[] plainOrigin = new int[source.length];
			int[] withDigitsOrigin = new int[source.length];
			for (int i = 0; i < source.length; i++) {
				int cp = Character.toLowerCase(source[i]);
				if (isHangul(cp) || (cp >= 'a' && cp <= 'z')) {
					plainOrigin[plain.length()] = i;
					plain.append((char)cp);
					withDigitsOrigin[withDigits.length()] = i;
					withDigits.append((char)cp);
				} else if (isDigit(cp)) {
					withDigitsOrigin[withDigits.length()] = i;
					withDigits.append((char)cp);
				}
			}
			return new Views(source, plain.toString(), plainOrigin, withDigits.toString(), withDigitsOrigin);
		}
	}

	private record Span(int start, int end) {
	}

	/**
	 * 검사 결과. 막혔으면 text는 넘긴 글 그대로다
	 *
	 * @param text 저장할 글 (가렸으면 가린 글)
	 */
	public record Result(boolean blocked, boolean masked, String text) {

		static Result pass(String text) {
			return new Result(false, false, text);
		}

		static Result blocked(String text) {
			return new Result(true, false, text);
		}

		static Result masked(String text) {
			return new Result(false, true, text);
		}

		@Override
		public String toString() {
			return "Result[blocked=" + blocked + ", masked=" + masked + "]";
		}
	}
}
