package com.moa.common.mail;

import org.jspecify.annotations.Nullable;

/**
 * moa 018 US5: 계정 알림 메일에 넣을 값 (specs/018-member-withdrawal FR-024·FR-026, contracts "메일").
 * 시각은 보낼 모양(Asia/Seoul, yyyy-MM-dd HH:mm)으로 만든 글이다. 사유가 들어 있으므로 로그에 찍히지 않게 toString을 막는다 (FR-028)
 *
 * @param reason 관리자 삭제 사유. 복구 메일은 null
 * @param processedAt 처리 시각
 * @param purgeAt 완전 삭제 예정일. 복구 메일은 null
 * @param supportAddress 운영 이메일. 설정이 없으면 null
 */
public record AccountNotice(@Nullable String reason, String processedAt, @Nullable String purgeAt,
	@Nullable String supportAddress) {

	@Override
	public String toString() {
		return "AccountNotice[processedAt=" + processedAt + "]";
	}
}
