package com.moa.api.dto.actionhistory;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.historyexport.ExportConditions;
import com.moa.api.dto.historyexport.ExportFormat;
import com.moa.api.dto.historyexport.ExportHistory;

/**
 * 작업 이력의 이력 내려받기 칸 (specs/026-history-export data-model). 이력 내려받기가 아니면 모두 null이다.
 * 조건에는 아이디가 들 수 있어 toString에 넣지 않는다.
 *
 * @param conditions 내려받을 때의 검색 조건 JSON 글 ({@link ExportConditions#toJson()})
 * @param rowCount 파일에 쓴 줄 수 (0 포함)
 */
public record HistoryExportDetails(@Nullable ExportHistory history, @Nullable ExportFormat format,
	@Nullable String conditions, @Nullable Integer rowCount) {

	public static final HistoryExportDetails NONE = new HistoryExportDetails(null, null, null, null);

	public static HistoryExportDetails of(ExportHistory history, ExportFormat format, ExportConditions conditions,
		int rowCount) {
		return new HistoryExportDetails(history, format, conditions.toJson(), rowCount);
	}

	@Override
	public String toString() {
		return "HistoryExportDetails[history=" + history + ", format=" + format + ", rowCount=" + rowCount + "]";
	}
}
