package com.moa.api.dto.user;

import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;

/**
 * 회원 본인의 지금 정지 (specs/021-member-suspension research R11, 정지 띠). 사유는 본인에게만 보이고 toString에 넣지 않는다.
 *
 * @param endsAt 끝 시각. 영구면 null
 * @param supportEmail 운영 이메일. 설정이 없으면 null
 */
public record MySuspensionDto(SuspensionType type, @Nullable LocalDateTime endsAt, String reason,
	@Nullable String supportEmail) {

	@Override
	public String toString() {
		return "MySuspensionDto[type=" + type + ", reason=***]";
	}
}
