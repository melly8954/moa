package com.moa.api.service.shortform;

import java.time.Duration;
import java.time.ZoneId;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 숏폼 설정 (specs/015-game-shortform FR-002, FR-003, FR-006). 처음 값은 스펙의 값이다.
 *
 * @param dir 영상 파일을 두는 폴더
 * @param minSeconds 가장 짧은 길이 (초)
 * @param maxSeconds 가장 긴 길이 (초)
 * @param maxBytes 원본 파일 상한
 * @param dailyLimit 한 회원이 하루에 올릴 수 있는 수 (지운 것도 센다)
 * @param processingTimeout 이 시간이 넘도록 처리 중이면 실패로 바꾼다
 * @param popularDays 인기 탭이 좋아요를 세는 날 수
 * @param zone 하루를 나누는 시간대 (하루 한도·하루 1회 조회)
 */
@ConfigurationProperties("app.shortform")
public record ShortformProperties(String dir, Integer minSeconds, Integer maxSeconds, Long maxBytes,
	Integer dailyLimit, Duration processingTimeout, Integer popularDays, String zone) {

	public ShortformProperties {
		dir = dir == null || dir.isBlank() ? "./data/shortforms" : dir;
		minSeconds = minSeconds == null ? 3 : minSeconds;
		maxSeconds = maxSeconds == null ? 60 : maxSeconds;
		maxBytes = maxBytes == null ? 200L * 1024 * 1024 : maxBytes;
		dailyLimit = dailyLimit == null ? 10 : dailyLimit;
		processingTimeout = processingTimeout == null ? Duration.ofMinutes(10) : processingTimeout;
		popularDays = popularDays == null ? 7 : popularDays;
		zone = zone == null || zone.isBlank() ? "Asia/Seoul" : zone;
	}

	public ZoneId zoneId() {
		return ZoneId.of(zone);
	}
}
