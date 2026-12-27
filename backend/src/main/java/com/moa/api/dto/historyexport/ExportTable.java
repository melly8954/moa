package com.moa.api.dto.historyexport;

import java.util.List;

import com.moa.common.export.HeaderLine;
import com.moa.common.export.TableColumn;

/**
 * 파일 하나의 모양 (specs/026-history-export research R6, contracts "파일"): 이력 이름(시트 이름·PDF 제목), 머리 정보 다섯 줄, 칸 정의
 */
public record ExportTable(String title, List<HeaderLine> header, List<TableColumn> columns) {

	public ExportTable {
		header = List.copyOf(header);
		columns = List.copyOf(columns);
	}
}
