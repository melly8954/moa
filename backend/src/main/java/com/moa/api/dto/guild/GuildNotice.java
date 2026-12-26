package com.moa.api.dto.guild;

import java.util.List;

/**
 * 알림과 실시간 이벤트를 보낼 상대 (신청, 거절, 신청 취소, 초대).
 *
 * @param guildName 알림 제목에 쓴다
 * @param userId 일을 한 회원이나 당한 회원 (신청한 회원, 거절된 회원, 초대받은 회원)
 * @param managerUserIds 그 길드의 길드장과 운영진
 */
public record GuildNotice(Long guildId, String guildName, Long userId, List<Long> managerUserIds) {
}
