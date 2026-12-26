package com.moa.api.dto.guild;

import java.util.List;

/**
 * 해산한 결과 (US6-AC5).
 *
 * @param recipients 알림 받을 회원 (길드장을 뺀 길드원과 대기 신청자)
 * @param memberUserIds 해산 직전 길드원 (구독을 끊는다)
 */
public record GuildDisbandResult(String guildName, List<Long> recipients, List<Long> memberUserIds) {
}
