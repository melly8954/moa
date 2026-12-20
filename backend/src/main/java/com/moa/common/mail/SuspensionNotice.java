package com.moa.common.mail;

import org.jspecify.annotations.Nullable;

/**
 * moa 021: 정지·해제 알림 메일에 넣을 값 (specs/021-member-suspension FR-012, contracts "메일").
 * 시각은 보낼 모양(Asia/Seoul, yyyy-MM-dd HH:mm)으로 만든 글이다. 사유가 들어 있으므로 toString을 막는다 (FR-018)
 *
 * @param type 정지 종류 이름(예: "읽기 전용"). 해제 메일은 null
 * @param typeMeaning 종류의 뜻 한 줄. 해제 메일은 null
 * @param processedAt 정지 시작 시각 또는 해제 시각
 * @param endsAt 정지 끝 시각. 영구면 null. 해제 메일은 null
 * @param reason 정지 사유. 해제 메일은 null
 * @param supportAddress 운영 이메일. 설정이 없으면 null
 */
public record SuspensionNotice(@Nullable String type, @Nullable String typeMeaning, String processedAt,
	@Nullable String endsAt, @Nullable String reason, @Nullable String supportAddress) {

	@Override
	public String toString() {
		return "SuspensionNotice[type=" + type + ", processedAt=" + processedAt + "]";
	}
}
