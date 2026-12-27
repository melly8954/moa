package com.moa.api.controller.v1.admin.forbiddenword.request;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 금칙어 일괄 등록 (specs/025-forbidden-words FR-011) */
@Schema(description = "금칙어 일괄 등록")
public record ForbiddenWordBulkRequest(
	@Schema(description = "한 줄에 키워드 하나. 빈 줄은 세지 않고, 500줄까지") @Nullable String text,
	@Schema(description = "종류") @NotNull ForbiddenWordType type,
	@Schema(description = "처리 방식. 추가와 같은 규칙") @Nullable ForbiddenWordAction action) {
}
