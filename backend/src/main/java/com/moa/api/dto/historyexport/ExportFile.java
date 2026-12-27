package com.moa.api.dto.historyexport;

/**
 * 만든 파일 (specs/026-history-export contracts "200"). 컨트롤러가 응답 본문·헤더로 바꾼다.
 *
 * @param content 파일 바이트
 * @param fileName 영문 파일 이름 ({history}-{yyyyMMdd-HHmm}.{xlsx|pdf}, Asia/Seoul)
 * @param contentType 응답 Content-Type
 * @param rowCount 파일에 쓴 줄 수 (머리 정보·칸 이름 줄은 세지 않는다)
 */
public record ExportFile(byte[] content, String fileName, String contentType, int rowCount) {

	@Override
	public String toString() {
		return "ExportFile[fileName=" + fileName + ", bytes=" + content.length + ", rowCount=" + rowCount + "]";
	}
}
