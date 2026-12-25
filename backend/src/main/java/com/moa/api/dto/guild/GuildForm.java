package com.moa.api.dto.guild;

/**
 * 길드를 만들거나 고칠 때 정하는 칸 (specs/024-guild FR-001, FR-003). 글자 수는 요청 검증이 보고, 이름 겹침과 게임 코드는 Service가 본다.
 *
 * @param gameCode 주 게임 (없으면 null)
 */
public record GuildForm(String name, String description, String gameCode, GuildJoinPolicy joinPolicy) {
}
