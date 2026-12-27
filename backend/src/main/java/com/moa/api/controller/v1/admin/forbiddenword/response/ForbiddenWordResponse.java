package com.moa.api.controller.v1.admin.forbiddenword.response;

import java.time.OffsetDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordDto;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "금칙어")
public record ForbiddenWordResponse(
	@Schema(description = "금칙어 ID") Long id,
	@Schema(description = "키워드") String keyword,
	@Schema(description = "종류") ForbiddenWordType type,
	@Schema(description = "처리 방식 (예외 단어는 null)") @Nullable ForbiddenWordAction action,
	@Schema(description = "바꾼 시각 (시간대 포함)") OffsetDateTime updatedAt) {

	public static ForbiddenWordResponse from(ForbiddenWordDto dto) {
		return new ForbiddenWordResponse(dto.id(), dto.keyword(), dto.type(), dto.action(),
			ApiTimes.of(dto.updatedAt()));
	}
}
