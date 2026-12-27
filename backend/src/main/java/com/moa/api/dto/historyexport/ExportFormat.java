package com.moa.api.dto.historyexport;

import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

/**
 * 내려받기 형식 (specs/026-history-export FR-002, research R6). 쿼리 값은 소문자 확장자(xlsx, pdf)이고 대소문자를 가리지 않는다.
 * 최대 줄 수는 HistoryExportService에 둔다(research R1).
 */
public enum ExportFormat {

	XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
	PDF("pdf", "application/pdf");

	private final String extension;
	private final String contentType;

	ExportFormat(String extension, String contentType) {
		this.extension = extension;
		this.contentType = contentType;
	}

	public String extension() {
		return extension;
	}

	public String contentType() {
		return contentType;
	}

	/** xlsx·pdf (대소문자 무시). 없거나 다른 값이면 빈 값 */
	public static Optional<ExportFormat> parse(@Nullable String value) {
		if (value == null) {
			return Optional.empty();
		}
		String lower = value.strip().toLowerCase(Locale.ROOT);
		for (ExportFormat format : values()) {
			if (format.extension.equals(lower)) {
				return Optional.of(format);
			}
		}
		return Optional.empty();
	}
}
