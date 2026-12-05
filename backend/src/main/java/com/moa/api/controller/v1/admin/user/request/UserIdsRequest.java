package com.moa.api.controller.v1.admin.user.request;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "moa: 사용자 ID 목록과 삭제 사유 (한꺼번에 지우기)")
public record UserIdsRequest(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "사용자 ID들",
		example = "[1, 2]") @NotEmpty @Size(max = 100) List<@NotNull Long> ids,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "moa 018: 삭제 사유. 앞뒤 공백을 뺀 2~200자. 모두에게 같다",
		example = "운영 정책 위반") @NotBlank @Size(min = 2, max = 200) String reason) {

	/** moa 018: 사유의 앞뒤 공백을 지운 뒤 길이를 본다 (specs/018-member-withdrawal FR-023) */
	public UserIdsRequest {
		reason = reason == null ? null : reason.strip();
	}
}
