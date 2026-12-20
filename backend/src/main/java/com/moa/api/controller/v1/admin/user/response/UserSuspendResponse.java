package com.moa.api.controller.v1.admin.user.response;

import com.moa.api.dto.user.NoticeChannel;

import io.swagger.v3.oas.annotations.media.Schema;

/** moa 021: 정지 결과 (specs/021-member-suspension contracts "POST /api/v1/admin/users/{id}/suspension") */
@Schema(description = "moa 021: 정지 결과")
public record UserSuspendResponse(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "건 정지") UserSuspensionResponse suspension,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED,
		description = "알림 메일을 보낸 곳 (MEMBER_EMAIL·SOCIAL_EMAIL·NONE). 주소 원문은 없다") NoticeChannel noticeChannel) {
}
