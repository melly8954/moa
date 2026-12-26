package com.moa.api.service.guild;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 길드의 상한 (specs/024-guild FR-005, FR-006, FR-012, FR-013). 처음 값은 스펙의 값이고, 쓰는 모습을 보고 설정으로 바꾼다.
 *
 * @param capacity 길드원 상한
 * @param maxPerUser 한 회원이 속할 수 있는 길드 수
 * @param maxChannels 길드 하나의 채널 수
 * @param invitationDays 초대가 유효한 날 수
 */
@ConfigurationProperties("app.guild")
public record GuildLimits(Integer capacity, Integer maxPerUser, Integer maxChannels, Integer invitationDays) {

	public GuildLimits {
		capacity = capacity == null ? 100 : capacity;
		maxPerUser = maxPerUser == null ? 5 : maxPerUser;
		maxChannels = maxChannels == null ? 20 : maxChannels;
		invitationDays = invitationDays == null ? 7 : invitationDays;
	}
}
