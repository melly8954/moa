package com.moa.api.controller.v1.admin.forbiddenword.request;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 금칙어 추가·수정 (specs/025-forbidden-words contracts). 키워드·처리 방식 규칙은 서버가 본다 */
@Schema(description = "금칙어 추가·수정")
public record ForbiddenWordSaveRequest(
	@Schema(description = "키워드 (앞뒤 공백은 지운다, 30자까지)") @Nullable String keyword,
	@Schema(description = "종류") @NotNull ForbiddenWordType type,
	@Schema(description = "처리 방식. 욕설은 필수, 예약어는 BLOCK만, 예외 단어는 비운다") @Nullable ForbiddenWordAction action) {
}
