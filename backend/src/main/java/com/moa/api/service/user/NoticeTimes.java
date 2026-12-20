package com.moa.api.service.user;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * moa 018: 계정 안내 메일에 넣는 시각 모양 (Asia/Seoul, yyyy-MM-dd HH:mm). 관리자 삭제·복구 알림과 가입 코드 대신 보내는 관리자 삭제 안내가
 * 같은 모양을 쓴다 (specs/018-member-withdrawal contracts "메일")
 */
final class NoticeTimes {

	private static final ZoneId NOTICE_ZONE = ZoneId.of("Asia/Seoul");
	private static final DateTimeFormatter NOTICE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

	private NoticeTimes() {
	}

	static String format(LocalDateTime time) {
		return time.atZone(ZoneId.systemDefault()).withZoneSameInstant(NOTICE_ZONE).format(NOTICE_TIME);
	}
}
