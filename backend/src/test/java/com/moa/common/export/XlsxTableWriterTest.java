package com.moa.common.export;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 엑셀 표 쓰기 (specs/026-history-export research R3, tasks T029). 머리 정보 다섯 줄 + 빈 줄 + 칸 이름 + 줄, 숫자 칸,
 * 10,000줄을 쓰고 닫으면 임시 파일이 남지 않는다. 10,000줄 쓰는 시간을 출력한다(quickstart 1-7, 파일 만들기만).
 */
class XlsxTableWriterTest {

	private static final List<HeaderLine> HEADER = List.of(new HeaderLine("이력", "파기 이력"),
		new HeaderLine("조건", "전체"), new HeaderLine("만든 시각", "2026-12-27 18:30:05 (Asia/Seoul)"),
		new HeaderLine("만든 관리자", "admin"), new HeaderLine("줄 수", "2"));
	private static final List<TableColumn> COLUMNS = List.of(TableColumn.text("파기 시각", 20),
		TableColumn.text("대상", 30), TableColumn.number("건수", 10));

	@Test
	@DisplayName("머리 정보 다섯 줄, 빈 줄, 굵은 칸 이름 줄(틀 고정), 그다음 줄들이고 숫자 칸은 숫자로 쓴다")
	void layout() throws IOException {
		byte[] bytes;
		try (XlsxTableWriter writer = new XlsxTableWriter("파기 이력", HEADER, COLUMNS)) {
			writer.writeRow(List.of("2026-12-27 04:00:00", "접속 이력", 12));
			writer.writeRow(new ArrayList<>(java.util.Arrays.asList("2026-12-26 04:00:00", null, 3)));
			bytes = writer.finish();
		}

		try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
			XSSFSheet sheet = workbook.getSheetAt(0);
			assertThat(workbook.getSheetName(0)).isEqualTo("파기 이력");
			assertThat(cells(sheet.getRow(0))).containsExactly("이력", "파기 이력");
			assertThat(cells(sheet.getRow(4))).containsExactly("줄 수", "2");
			assertThat(sheet.getRow(5) == null).isTrue();
			assertThat(cells(sheet.getRow(6))).containsExactly("파기 시각", "대상", "건수");
			assertThat(workbook.getFontAt(sheet.getRow(6).getCell(0).getCellStyle().getFontIndex()).getBold()).isTrue();
			assertThat(sheet.getPaneInformation().getHorizontalSplitPosition()).isEqualTo((short)7);
			assertThat(cells(sheet.getRow(7))).containsExactly("2026-12-27 04:00:00", "접속 이력", "12");
			assertThat(sheet.getRow(7).getCell(2).getCellType()).isEqualTo(CellType.NUMERIC);
			assertThat(cells(sheet.getRow(8))).containsExactly("2026-12-26 04:00:00", "", "3");
			assertThat(sheet.getLastRowNum()).isEqualTo(8);
		}
	}

	@Test
	@DisplayName("줄이 없으면 머리 정보와 칸 이름 줄만 있다")
	void empty() throws IOException {
		byte[] bytes;
		try (XlsxTableWriter writer = new XlsxTableWriter("파기 이력", HEADER, COLUMNS)) {
			bytes = writer.finish();
		}

		try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
			XSSFSheet sheet = workbook.getSheetAt(0);
			assertThat(cells(sheet.getRow(6))).containsExactly("파기 시각", "대상", "건수");
			assertThat(sheet.getLastRowNum()).isEqualTo(6);
		}
	}

	@Test
	@DisplayName("10,000줄을 써도 열리고 줄 수가 맞으며, 닫으면 SXSSF 임시 파일이 남지 않는다")
	void tenThousandRows() throws IOException {
		Set<String> before = tempFiles();
		long started = System.nanoTime();
		byte[] bytes;
		try (XlsxTableWriter writer = new XlsxTableWriter("작업 이력", HEADER, COLUMNS)) {
			for (int i = 0; i < 10_000; i++) {
				writer.writeRow(List.of("2026-12-27 04:00:00", "관리자 작업 이력 · 줄 " + i, i));
			}
			bytes = writer.finish();
		}
		long elapsedMillis = (System.nanoTime() - started) / 1_000_000;
		System.out.println("[026 측정] 엑셀 10,000줄 쓰기 " + elapsedMillis + "ms, " + bytes.length + " bytes");

		assertThat(tempFiles()).isSubsetOf(before);
		try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
			XSSFSheet sheet = workbook.getSheetAt(0);
			assertThat(sheet.getLastRowNum()).isEqualTo(7 + 9_999);
			assertThat(cells(sheet.getRow(7 + 9_999)).getLast()).isEqualTo("9999");
		}
	}

	private static List<String> cells(Row row) {
		DataFormatter formatter = new DataFormatter();
		List<String> values = new ArrayList<>();
		for (int i = 0; i < row.getLastCellNum(); i++) {
			values.add(row.getCell(i) == null ? "" : formatter.formatCellValue(row.getCell(i)));
		}
		return values;
	}

	/** POI 임시 파일 폴더(java.io.tmpdir/poifiles)의 SXSSF 시트 파일 */
	private static Set<String> tempFiles() {
		File dir = new File(System.getProperty("java.io.tmpdir"), "poifiles");
		File[] files = dir.listFiles();
		if (files == null) {
			return Set.of();
		}
		return Stream.of(files).map(File::getName).filter(name -> name.startsWith("poi-sxssf"))
			.collect(Collectors.toSet());
	}
}
