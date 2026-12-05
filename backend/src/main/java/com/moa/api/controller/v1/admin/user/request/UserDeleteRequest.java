package com.moa.api.controller.v1.admin.user.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * moa 018 US5: 사용자 지우기 요청 (specs/018-member-withdrawal FR-023, contracts "DELETE /api/v1/admin/users/{id}")
 */
@Schema(description = "moa: 사용자 지우기 사유")
public record UserDeleteRequest(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "삭제 사유. 앞뒤 공백을 뺀 2~200자. 회원 알림 메일에 들어간다",
		example = "운영 정책 위반") @NotBlank @Size(min = 2, max = 200) String reason) {

	/** 사유의 앞뒤 공백을 지운 뒤 길이를 본다 */
	public UserDeleteRequest {
		reason = reason == null ? null : reason.strip();
	}
}
