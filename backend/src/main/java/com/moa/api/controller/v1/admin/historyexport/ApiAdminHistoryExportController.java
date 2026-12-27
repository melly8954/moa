package com.moa.api.controller.v1.admin.historyexport;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.historyexport.HistoryExportApplication;
import com.moa.api.controller.v1.admin.actionhistory.request.AdminActionHistorySearchRequest;
import com.moa.api.controller.v1.admin.loginhistory.request.LoginHistorySearchRequest;
import com.moa.api.controller.v1.admin.purgelog.request.PurgeLogSearchRequest;
import com.moa.api.dto.historyexport.ExportFile;
import com.moa.api.permission.AdminActionHistoryPermissions;
import com.moa.api.permission.LoginHistoryPermissions;
import com.moa.api.permission.PurgeLogPermissions;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.CurrentUser;
import com.moa.common.security.permission.RequirePermission;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * 이력 내보내기 (moa, specs/026-history-export contracts/history-export-api.md). 각 목록 API 옆 /export에 둔다.
 * 검색 조건은 목록과 같고 쪽은 받지 않는다. 권한은 그 이력의 조회 권한이다(메서드마다).
 *
 * <p>
 * produces를 두지 않는다: 두면 권한 오류(A005)·V001·B801의 JSON 응답을 만들지 못한다(025에서 겪음). Content-Type은 응답에서 정한다.
 * </p>
 */
@Tag(name = "관리자 이력 내보내기 API")
@RestController
@RequiredArgsConstructor
public class ApiAdminHistoryExportController {

	private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
	private static final String DESCRIPTION = "조건에 맞는 결과 전부를 화면과 같은 칸·순서로. 엑셀 10,000줄·PDF 2,000줄을 넘으면 B801"
		+ "(파일·기록 없음). 받으면 작업 이력에 이력 내려받기가 남는다. 파일 이름은 Content-Disposition";

	private final HistoryExportApplication historyExportApplication;

	@Operation(summary = "작업 이력 내려받기", description = DESCRIPTION, responses = @ApiResponse(responseCode = "200",
		description = "엑셀 또는 PDF 파일",
		content = {@Content(mediaType = XLSX, schema = @Schema(type = "string", format = "binary")),
			@Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary"))}))
	@RequirePermission(AdminActionHistoryPermissions.READ)
	@GetMapping("/api/v1/admin/action-histories/export")
	public ResponseEntity<byte[]> exportActionHistories(@CurrentUser AuthPrincipal actor,
		@Valid @ModelAttribute AdminActionHistorySearchRequest search, @Parameter(description = "형식 (xlsx, pdf)",
			required = true) @RequestParam(required = false) String format) {
		return file(historyExportApplication.exportActionHistories(search.toQuery(), format, actor.userId()));
	}

	@Operation(summary = "접속 이력 내려받기", description = DESCRIPTION, responses = @ApiResponse(responseCode = "200",
		description = "엑셀 또는 PDF 파일",
		content = {@Content(mediaType = XLSX, schema = @Schema(type = "string", format = "binary")),
			@Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary"))}))
	@RequirePermission(LoginHistoryPermissions.READ)
	@GetMapping("/api/v1/admin/login-histories/export")
	public ResponseEntity<byte[]> exportLoginHistories(@CurrentUser AuthPrincipal actor,
		@Valid @ModelAttribute LoginHistorySearchRequest search, @Parameter(description = "형식 (xlsx, pdf)",
			required = true) @RequestParam(required = false) String format) {
		return file(historyExportApplication.exportLoginHistories(search.toQuery(), format, actor.userId()));
	}

	@Operation(summary = "파기 이력 내려받기", description = DESCRIPTION, responses = @ApiResponse(responseCode = "200",
		description = "엑셀 또는 PDF 파일",
		content = {@Content(mediaType = XLSX, schema = @Schema(type = "string", format = "binary")),
			@Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary"))}))
	@RequirePermission(PurgeLogPermissions.READ)
	@GetMapping("/api/v1/admin/purge-logs/export")
	public ResponseEntity<byte[]> exportPurgeLogs(@CurrentUser AuthPrincipal actor,
		@Valid @ModelAttribute PurgeLogSearchRequest search, @Parameter(description = "형식 (xlsx, pdf)",
			required = true) @RequestParam(required = false) String format) {
		return file(historyExportApplication.exportPurgeLogs(search.toQuery(), format, actor.userId()));
	}

	private static ResponseEntity<byte[]> file(ExportFile file) {
		return ResponseEntity.ok()
			.contentType(MediaType.parseMediaType(file.contentType()))
			.header(HttpHeaders.CONTENT_DISPOSITION,
				ContentDisposition.attachment().filename(file.fileName()).build().toString())
			.body(file.content());
	}
}
