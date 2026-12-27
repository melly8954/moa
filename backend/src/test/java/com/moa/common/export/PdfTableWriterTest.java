package com.moa.common.export;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

/**
 * PDF 표 쓰기 (specs/026-history-export research R4·R5, tasks T030). 한글이 그대로 뽑히고 글꼴이 들어 있으며, 가로 A4이고,
 * 여러 쪽이면 쪽마다 칸 이름 줄과 "n / 전체"가 있다. 2,000줄 쓰는 시간을 출력한다(quickstart 1-7, 파일 만들기만).
 */
class PdfTableWriterTest {

	private static final List<HeaderLine> HEADER = List.of(new HeaderLine("이력", "접속 이력"),
		new HeaderLine("조건", "결과 실패, 아이디 김철수"), new HeaderLine("만든 시각", "2026-12-27 18:30:05 (Asia/Seoul)"),
		new HeaderLine("만든 관리자", "admin"), new HeaderLine("줄 수", "200"));
	private static final List<TableColumn> COLUMNS = List.of(TableColumn.text("접속 시각", 16),
		TableColumn.text("아이디", 16), TableColumn.text("결과", 18), TableColumn.text("IP", 14),
		TableColumn.text("기기", 36));

	@Test
	@DisplayName("한글 머리 정보·칸 이름·값이 글로 뽑히고, 글꼴이 포함되며 가로 A4다")
	void koreanTextAndFont() throws IOException {
		byte[] bytes;
		try (PdfTableWriter writer = new PdfTableWriter("접속 이력", HEADER, COLUMNS)) {
			writer.writeRow(List.of("2026-12-27 09:00:00", "김철수", "비밀번호 불일치", "203.0.113.7", "PC · Windows · Chrome"));
			bytes = writer.finish();
		}

		List<String> pages = pages(bytes);
		assertThat(pages).hasSize(1);
		assertThat(pages.getFirst()).contains("접속 이력", "조건: 결과 실패, 아이디 김철수", "만든 관리자: admin", "접속 시각", "기기",
			"김철수", "비밀번호 불일치", "203.0.113.7", "1 / 1");
		String raw = new String(bytes, StandardCharsets.ISO_8859_1);
		assertThat(raw).contains("/FontFile2").contains("NotoSansKR-Regular");
		PdfReader reader = new PdfReader(bytes);
		Rectangle size = reader.getPageSizeWithRotation(1);
		assertThat(size.getWidth()).isGreaterThan(size.getHeight());
		reader.close();
	}

	@Test
	@DisplayName("여러 쪽이면 쪽마다 칸 이름 줄과 아래 \"n / 전체\"가 있다")
	void repeatsHeaderAndPageNumbers() throws IOException {
		byte[] bytes;
		try (PdfTableWriter writer = new PdfTableWriter("접속 이력", HEADER, COLUMNS)) {
			for (int i = 0; i < 200; i++) {
				writer
					.writeRow(List.of("2026-12-27 09:00:00", "user" + i, "성공", "203.0.113.7", "PC · Windows · Chrome"));
			}
			bytes = writer.finish();
		}

		List<String> pages = pages(bytes);
		assertThat(pages).hasSizeGreaterThan(1);
		for (int i = 0; i < pages.size(); i++) {
			assertThat(pages.get(i)).contains("접속 시각", "아이디", "결과", "기기").contains((i + 1) + " / " + pages.size());
		}
		assertThat(String.join("\n", pages)).contains("user0", "user199");
	}

	@Test
	@DisplayName("줄이 없으면 머리 정보와 칸 이름 줄만 있는 한 쪽이다")
	void empty() throws IOException {
		byte[] bytes;
		try (PdfTableWriter writer = new PdfTableWriter("파기 이력", HEADER, COLUMNS)) {
			bytes = writer.finish();
		}

		List<String> pages = pages(bytes);
		assertThat(pages).hasSize(1);
		assertThat(pages.getFirst()).contains("파기 이력", "접속 시각", "기기", "1 / 1");
	}

	@Test
	@DisplayName("2,000줄을 써도 열리고 마지막 줄이 있다")
	void twoThousandRows() throws IOException {
		long started = System.nanoTime();
		byte[] bytes;
		try (PdfTableWriter writer = new PdfTableWriter("접속 이력", HEADER, COLUMNS)) {
			for (int i = 0; i < 2_000; i++) {
				writer.writeRow(List.of("2026-12-27 09:00:00", "사용자" + i, "비밀번호 불일치", "203.0.113.7",
					"PC · Windows · Chrome"));
			}
			bytes = writer.finish();
		}
		long elapsedMillis = (System.nanoTime() - started) / 1_000_000;

		List<String> pages = pages(bytes);
		System.out.println("[026 측정] PDF 2,000줄 쓰기 " + elapsedMillis + "ms, " + bytes.length + " bytes, "
			+ pages.size() + "쪽");
		assertThat(pages.getLast()).contains("사용자1999", pages.size() + " / " + pages.size());
	}

	private static List<String> pages(byte[] bytes) throws IOException {
		PdfReader reader = new PdfReader(bytes);
		try {
			PdfTextExtractor extractor = new PdfTextExtractor(reader);
			List<String> pages = new ArrayList<>();
			for (int i = 1; i <= reader.getNumberOfPages(); i++) {
				// 전체 쪽 수는 따로 그린 틀이라 뽑으면 줄이 갈린다. 보이는 모양("n / 전체")으로 붙인다
				pages.add(extractor.getTextFromPage(i).replaceAll(" / \\s+", " / "));
			}
			return pages;
		} finally {
			reader.close();
		}
	}
}
