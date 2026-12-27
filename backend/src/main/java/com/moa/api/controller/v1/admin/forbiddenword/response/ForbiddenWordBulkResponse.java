package com.moa.api.controller.v1.admin.forbiddenword.response;

import com.moa.api.dto.forbiddenword.ForbiddenWordBulkResult;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "금칙어 일괄 등록 결과")
public record ForbiddenWordBulkResponse(
	@Schema(description = "등록한 수") int createdCount,
	@Schema(description = "건너뛴 수 (이미 있음, 겹친 줄, 글자가 없는 줄, 30자 넘는 줄)") int skippedCount) {

	public static ForbiddenWordBulkResponse from(ForbiddenWordBulkResult result) {
		return new ForbiddenWordBulkResponse(result.createdCount(), result.skippedCount());
	}
}
