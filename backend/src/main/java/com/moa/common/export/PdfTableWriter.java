package com.moa.common.export;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.BaseFont;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfPageEventHelper;
import org.openpdf.text.pdf.PdfTemplate;
import org.openpdf.text.pdf.PdfWriter;

/**
 * PDF 표 (specs/026-history-export research R4·R5). 가로 A4, Noto Sans KR 8pt(쓴 글자만 포함), 첫 쪽 위에 머리 정보,
 * 칸 이름 줄은 회색 배경으로 쪽마다 반복, 아래 가운데 "n / 전체".
 * 표는 {@value #FLUSH_ROWS}줄마다 문서로 내보내 메모리에 줄이 쌓이지 않게 한다(PdfPTable의 큰 표 방식).
 */
public final class PdfTableWriter implements TableWriter {

	static final String FONT_PATH = "fonts/NotoSansKR-Regular.ttf";
	static final int FLUSH_ROWS = 100;
	private static final float FONT_SIZE = 8f;
	private static final float TITLE_SIZE = 12f;
	private static final float MARGIN = 24f;
	private static final float FOOTER_Y = 14f;
	private static final Color HEADER_BACKGROUND = new Color(0xE5, 0xE7, 0xEB);

	private final ByteArrayOutputStream out = new ByteArrayOutputStream();
	private final Document document = new Document(PageSize.A4.rotate(), MARGIN, MARGIN, MARGIN, MARGIN + 8);
	private final BaseFont baseFont;
	private final Font font;
	private final PdfPTable table;
	private final int columnCount;
	private int pendingRows;
	private int writtenRows;
	private boolean finished;

	public PdfTableWriter(String title, List<HeaderLine> header, List<TableColumn> columns) {
		this.columnCount = columns.size();
		try {
			baseFont = BaseFont.createFont(FONT_PATH, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, fontBytes(), null);
			font = new Font(baseFont, FONT_SIZE);
			PdfWriter writer = PdfWriter.getInstance(document, out);
			writer.setPageEvent(new PageNumbers(baseFont));
			document.addTitle(title);
			document.open();

			document.add(new Paragraph(title, new Font(baseFont, TITLE_SIZE)));
			for (HeaderLine line : header) {
				document.add(new Paragraph(line.label() + ": " + line.value(), font));
			}
			Paragraph gap = new Paragraph(" ", font);
			gap.setSpacingAfter(4f);
			document.add(gap);

			table = new PdfPTable(columnCount);
			float[] widths = new float[columnCount];
			for (int i = 0; i < columnCount; i++) {
				widths[i] = columns.get(i).width();
			}
			table.setWidths(widths);
			table.setWidthPercentage(100);
			table.setComplete(false);
			for (TableColumn column : columns) {
				PdfPCell cell = cell(column.name());
				cell.setBackgroundColor(HEADER_BACKGROUND);
				table.addCell(cell);
			}
			table.setHeaderRows(1);
		} catch (DocumentException | IOException ex) {
			document.close();
			throw new UncheckedIOException(new IOException("PDF를 만들지 못했다", ex));
		}
	}

	@Override
	public void writeRow(List<? extends @Nullable Object> cells) {
		if (cells.size() != columnCount) {
			throw new IllegalArgumentException("칸 수가 다르다: " + cells.size() + " != " + columnCount);
		}
		for (Object value : cells) {
			PdfPCell cell = cell(value == null ? "" : value.toString());
			if (value instanceof Number) {
				cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
			}
			table.addCell(cell);
		}
		writtenRows++;
		if (++pendingRows >= FLUSH_ROWS) {
			flush();
		}
	}

	@Override
	public byte[] finish() {
		if (writtenRows == 0) {
			// 칸 이름 줄만 있는 표는 머리줄로 두면 그려지지 않는다
			table.setHeaderRows(0);
		}
		table.setComplete(true);
		flush();
		finished = true;
		document.close();
		return out.toByteArray();
	}

	@Override
	public void close() {
		if (!finished && document.isOpen()) {
			document.close();
		}
	}

	private void flush() {
		try {
			document.add(table);
			pendingRows = 0;
		} catch (DocumentException ex) {
			throw new UncheckedIOException(new IOException("PDF를 만들지 못했다", ex));
		}
	}

	private PdfPCell cell(String text) {
		PdfPCell cell = new PdfPCell(new Phrase(text, font));
		cell.setPadding(3f);
		cell.setBorderColor(Color.LIGHT_GRAY);
		return cell;
	}

	private static byte[] fontBytes() throws IOException {
		return FontHolder.bytes();
	}

	/** 글꼴 파일은 한 번만 읽는다 (약 6MB) */
	private static final class FontHolder {

		private static final byte[] BYTES = load();

		static byte[] bytes() {
			return BYTES;
		}

		private static byte[] load() {
			try (InputStream in = PdfTableWriter.class.getClassLoader().getResourceAsStream(FONT_PATH)) {
				if (in == null) {
					throw new IllegalStateException("글꼴이 없다: " + FONT_PATH);
				}
				return in.readAllBytes();
			} catch (IOException ex) {
				throw new UncheckedIOException(ex);
			}
		}
	}

	/** 아래 가운데 "n / 전체". 전체 쪽 수는 문서를 닫을 때 틀(template)에 채운다 */
	private static final class PageNumbers extends PdfPageEventHelper {

		private final BaseFont baseFont;
		private @Nullable PdfTemplate total;

		PageNumbers(BaseFont baseFont) {
			this.baseFont = baseFont;
		}

		@Override
		public void onOpenDocument(PdfWriter writer, Document document) {
			total = writer.getDirectContent().createTemplate(40, FONT_SIZE + 4);
		}

		@Override
		public void onEndPage(PdfWriter writer, Document document) {
			PdfContentByte content = writer.getDirectContent();
			String text = writer.getPageNumber() + " / ";
			Rectangle page = document.getPageSize();
			float textWidth = baseFont.getWidthPoint(text, FONT_SIZE);
			float left = (page.getLeft() + page.getRight()) / 2 - textWidth;
			content.beginText();
			content.setFontAndSize(baseFont, FONT_SIZE);
			content.setTextMatrix(left, FOOTER_Y);
			content.showText(text);
			content.endText();
			if (total != null) {
				content.addTemplate(total, left + textWidth, FOOTER_Y);
			}
		}

		@Override
		public void onCloseDocument(PdfWriter writer, Document document) {
			if (total == null) {
				return;
			}
			total.beginText();
			total.setFontAndSize(baseFont, FONT_SIZE);
			total.setTextMatrix(0, 0);
			total.showText(String.valueOf(writer.getPageNumber() - 1));
			total.endText();
		}
	}
}
