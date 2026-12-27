package com.moa.common.export;

/**
 * 표의 칸 하나 (specs/026-history-export contracts "칸").
 *
 * @param name 칸 이름 (머리줄에 쓴다)
 * @param width 너비 비율. PDF는 비율 그대로, 엑셀은 글자 수로 바꾼다
 * @param numeric 숫자 칸이면 true. 엑셀은 숫자로 쓴다
 */
public record TableColumn(String name, float width, boolean numeric) {

	public static TableColumn text(String name, float width) {
		return new TableColumn(name, width, false);
	}

	public static TableColumn number(String name, float width) {
		return new TableColumn(name, width, true);
	}
}
