package com.moa.api.controller.v1.admin.forbiddenword;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moa.api.application.v1.forbiddenword.ForbiddenWordAdminApplication;
import com.moa.api.controller.v1.admin.forbiddenword.request.ForbiddenWordBulkRequest;
import com.moa.api.controller.v1.admin.forbiddenword.request.ForbiddenWordSaveRequest;
import com.moa.api.controller.v1.admin.forbiddenword.request.ForbiddenWordSearchRequest;
import com.moa.api.controller.v1.admin.forbiddenword.response.ForbiddenWordBulkResponse;
import com.moa.api.controller.v1.admin.forbiddenword.response.ForbiddenWordResponse;
import com.moa.api.permission.ForbiddenWordPermissions;
import com.moa.common.response.PageResponse;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.CurrentUser;
import com.moa.common.security.permission.RequirePermission;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/**
 * 금칙어 관리 (moa, specs/025-forbidden-words US5·US6). FORBIDDEN_WORD_MANAGE 권한. 화면 경로는 /admin/forbidden-words.
 */
@Tag(name = "관리자 금칙어 API")
@RequirePermission(ForbiddenWordPermissions.MANAGE)
@RestController
@RequestMapping("/api/v1/admin/forbidden-words")
@RequiredArgsConstructor
public class ApiAdminForbiddenWordController {

	private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.BASIC_ISO_DATE;

	private final ForbiddenWordAdminApplication forbiddenWordAdminApplication;

	@Operation(summary = "금칙어 목록", description = "바꾼 시각 최신 순. 조건(keyword, type, action)은 모두 선택이고 함께 주면 AND")
	@GetMapping
	public ResponseEntity<PageResponse<ForbiddenWordResponse>> getPage(
		@Valid @ModelAttribute ForbiddenWordSearchRequest search,
		@RequestParam(defaultValue = "0") @Min(0) int page,
		@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return ResponseEntity.ok(PageResponse.from(
			forbiddenWordAdminApplication.getPage(search.toFilter(), PageRequest.of(page, size)),
			ForbiddenWordResponse::from));
	}

	@Operation(summary = "금칙어 추가",
		description = "키워드가 비었거나 30자를 넘거나 맞춘 뒤 글자가 없으면 V001(keyword), 처리 방식 규칙에 안 맞으면 V001(action), "
			+ "맞춘 값이 같은 키워드가 있으면 B601")
	@PostMapping
	public ResponseEntity<ForbiddenWordResponse> create(@CurrentUser AuthPrincipal actor,
		@Valid @RequestBody ForbiddenWordSaveRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ForbiddenWordResponse.from(
			forbiddenWordAdminApplication.create(actor.userId(), request.keyword(), request.type(), request.action())));
	}

	@Operation(summary = "금칙어 수정", description = "오류는 추가와 같다. 없으면 R001")
	@PutMapping("/{id}")
	public ResponseEntity<ForbiddenWordResponse> update(@CurrentUser AuthPrincipal actor, @PathVariable Long id,
		@Valid @RequestBody ForbiddenWordSaveRequest request) {
		return ResponseEntity.ok(ForbiddenWordResponse.from(forbiddenWordAdminApplication.update(actor.userId(), id,
			request.keyword(), request.type(), request.action())));
	}

	@Operation(summary = "금칙어 삭제", description = "하드 삭제. 작업 이력에 키워드가 남는다. 없으면 R001")
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@CurrentUser AuthPrincipal actor, @PathVariable Long id) {
		forbiddenWordAdminApplication.delete(actor.userId(), id);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "금칙어 일괄 등록",
		description = "한 줄에 하나. 이미 있는 키워드·겹친 줄·글자가 없는 줄·30자 넘는 줄은 건너뛴다. "
			+ "줄이 없거나 500줄을 넘으면 V001(text)이고 아무것도 등록하지 않는다")
	@PostMapping("/bulk")
	public ResponseEntity<ForbiddenWordBulkResponse> bulkCreate(@CurrentUser AuthPrincipal actor,
		@Valid @RequestBody ForbiddenWordBulkRequest request) {
		return ResponseEntity.ok(ForbiddenWordBulkResponse.from(
			forbiddenWordAdminApplication.bulkCreate(actor.userId(), request.text(), request.type(),
				request.action())));
	}

	@Operation(summary = "금칙어 내려받기",
		description = "조건에 맞는 키워드를 바꾼 시각 최신 순으로 한 줄에 하나씩 쓴 UTF-8 txt. 종류·처리 방식은 넣지 않는다",
		responses = @ApiResponse(responseCode = "200", description = "txt 파일",
			content = @Content(mediaType = "text/plain;charset=UTF-8", schema = @Schema(type = "string"))))
	// produces를 두지 않는다: 두면 권한 오류(A005)·V001의 JSON 응답을 만들지 못한다. Content-Type은 아래에서 정한다
	@GetMapping("/download")
	public ResponseEntity<String> download(@Valid @ModelAttribute ForbiddenWordSearchRequest search) {
		StringBuilder body = new StringBuilder();
		forbiddenWordAdminApplication.getKeywords(search.toFilter())
			.forEach(keyword -> body.append(keyword).append('\n'));
		String fileName = "forbidden-words-" + LocalDate.now().format(FILE_DATE) + ".txt";
		return ResponseEntity.ok()
			.contentType(new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8))
			.header(HttpHeaders.CONTENT_DISPOSITION,
				ContentDisposition.attachment().filename(fileName).build().toString())
			.body(body.toString());
	}
}
