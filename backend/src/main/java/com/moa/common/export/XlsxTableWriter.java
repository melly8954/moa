package com.moa.common.export;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.jspecify.annotations.Nullable;

/**
 * 엑셀(.xlsx) 표 (specs/026-history-export research R3). POI SXSSF로 {@value #WINDOW}줄만 메모리에 두고 나머지는 임시 파일에 쓴다.
 * 닫으면 임시 파일도 지운다(POI 5.5에서 dispose() 대신 close()가 지운다).
 * 시트 하나: 머리 정보 줄들, 빈 줄, 칸 이름 줄(굵게·회색, 틀 고정), 그다음 줄들. 칸 너비는 비율로 정한 고정 값이다(스트리밍이라 자동 맞춤을 쓰지 않는다).
 */
public final class XlsxTableWriter implements TableWriter {

	static final int WINDOW = 100;
	/** 너비 비율 1을 글자 몇 개로 볼지. 한글은 글자 하나가 넓어 넉넉히 잡는다 */
	private static final float CHARS_PER_WIDTH = 1.6f;
	private static final int MAX_COLUMN_CHARS = 80;

	private final SXSSFWorkbook workbook = new SXSSFWorkbook(WINDOW);
	private final SXSSFSheet sheet;
	private final List<TableColumn> columns;
	private final CellStyle textStyle;
	private int nextRow;

	public XlsxTableWriter(String sheetName, List<HeaderLine> header, List<TableColumn> columns) {
		this.columns = List.copyOf(columns);
		this.sheet = workbook.createSheet(WorkbookUtil.createSafeSheetName(sheetName));
		Font bold = workbook.createFont();
		bold.setBold(true);
		CellStyle labelStyle = workbook.createCellStyle();
		labelStyle.setFont(bold);
		CellStyle columnStyle = workbook.createCellStyle();
		columnStyle.setFont(bold);
		columnStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
		columnStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
		textStyle = workbook.createCellStyle();
		textStyle.setWrapText(false);

		for (HeaderLine line : header) {
			Row row = sheet.createRow(nextRow++);
			Cell label = row.createCell(0);
			label.setCellValue(line.label());
			label.setCellStyle(labelStyle);
			row.createCell(1).setCellValue(line.value());
		}
		nextRow++; // 머리 정보와 표 사이 빈 줄
		Row columnRow = sheet.createRow(nextRow++);
		for (int i = 0; i < this.columns.size(); i++) {
			TableColumn column = this.columns.get(i);
			Cell cell = columnRow.createCell(i);
			cell.setCellValue(column.name());
			cell.setCellStyle(columnStyle);
			int chars = Math.min(MAX_COLUMN_CHARS, Math.round(column.width() * CHARS_PER_WIDTH));
			sheet.setColumnWidth(i, Math.max(chars, column.name().length() * 2 + 2) * 256);
		}
		sheet.createFreezePane(0, nextRow);
	}

	@Override
	public void writeRow(List<? extends @Nullable Object> cells) {
		if (cells.size() != columns.size()) {
			throw new IllegalArgumentException("칸 수가 다르다: " + cells.size() + " != " + columns.size());
		}
		Row row = sheet.createRow(nextRow++);
		for (int i = 0; i < cells.size(); i++) {
			Object value = cells.get(i);
			Cell cell = row.createCell(i);
			if (value instanceof Number number && columns.get(i).numeric()) {
				cell.setCellValue(number.doubleValue());
			} else {
				cell.setCellValue(value == null ? "" : value.toString());
				cell.setCellStyle(textStyle);
			}
		}
	}

	@Override
	public byte[] finish() {
		try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			workbook.write(out);
			return out.toByteArray();
		} catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	@Override
	public void close() {
		try {
			workbook.close();
		} catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}
}
