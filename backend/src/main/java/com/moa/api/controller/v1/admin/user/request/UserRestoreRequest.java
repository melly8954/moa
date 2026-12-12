package com.moa.api.controller.v1.admin.user.request;

import org.jspecify.annotations.Nullable;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * moa 018: 관리자가 지운 회원 복구 요청 (specs/018-member-withdrawal US5-AC15, 2026-12-13). 본문은 없어도 된다(예전 호출과 같다).
 *
 * @param unlock 관리자 잠금도 함께 풀지. 없으면 false
 */
@Schema(description = "moa 018: 지운 사용자 복구 요청. 본문 없이 보내도 된다")
public record UserRestoreRequest(
	@Schema(description = "관리자 잠금도 같이 풀지. 없으면 false(잠금은 그대로)", nullable = true,
		example = "true") @Nullable Boolean unlock) {

	public boolean unlockRequested() {
		return Boolean.TRUE.equals(unlock);
	}
}
