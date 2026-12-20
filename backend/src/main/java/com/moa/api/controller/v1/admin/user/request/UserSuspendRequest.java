package com.moa.api.controller.v1.admin.user.request;

import com.moa.api.dto.user.SuspensionPeriod;
import com.moa.api.dto.user.SuspensionType;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * moa 021: 회원 정지 요청 (specs/021-member-suspension FR-001, contracts "POST /api/v1/admin/users/{id}/suspension").
 * 사유는 개인정보라 toString에 넣지 않는다 (FR-018)
 */
@Schema(description = "moa 021: 회원 정지 (이미 정지 중이면 바꾸기)")
public record UserSuspendRequest(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "정지 종류",
		example = "READ_ONLY") @NotNull SuspensionType type,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "정지 기간",
		example = "DAYS_7") @NotNull SuspensionPeriod period,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED,
		description = "정지 사유. 앞뒤 공백을 뺀 2~200자. 회원에게 메일·정지 띠 자세히로 보인다",
		example = "욕설 반복") @NotBlank @Size(min = 2, max = 200) String reason) {

	/** 사유의 앞뒤 공백을 지운 뒤 길이를 본다 */
	public UserSuspendRequest {
		reason = reason == null ? null : reason.strip();
	}

	@Override
	public String toString() {
		return "UserSuspendRequest[type=" + type + ", period=" + period + ", reason=***]";
	}
}
