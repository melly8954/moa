package com.moa.common.export;

import java.util.List;

import org.jspecify.annotations.Nullable;

/**
 * 머리 정보·칸 이름·줄을 받아 파일 하나를 만든다 (specs/026-history-export research R3~R5). 무슨 이력인지 모른다.
 * 만들 때 머리 정보와 칸 이름을 쓰고, {@link #writeRow}로 줄을 더한 뒤 {@link #finish}로 바이트를 받는다. 다 쓰면 닫는다(임시 파일을 지운다).
 */
public interface TableWriter extends AutoCloseable {

	/**
	 * 줄 하나. 칸 수는 칸 정의와 같다. 값은 글이나 숫자이고 null은 빈칸이다.
	 *
	 * @throws java.io.UncheckedIOException 쓰기에 실패하면
	 */
	void writeRow(List<? extends @Nullable Object> cells);

	/**
	 * 파일을 마무리해 바이트로 돌려준다. 한 번만 부른다.
	 *
	 * @throws java.io.UncheckedIOException 쓰기에 실패하면
	 */
	byte[] finish();

	@Override
	void close();
}
