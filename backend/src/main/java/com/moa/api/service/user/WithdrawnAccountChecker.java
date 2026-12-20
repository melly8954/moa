package com.moa.api.service.user;

import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import com.moa.api.repository.reader.user.UserReader;
import com.moa.common.security.access.AccountAccessChecker;

import lombok.RequiredArgsConstructor;

/**
 * 탈퇴한 회원의 요청을 막는다 (specs/018-member-withdrawal FR-006).
 * moa 021: 접속 차단 정지 중인 회원도 막는다. 조회 하나로 두 조건을 본다 (specs/021-member-suspension FR-011, research R4)
 */
@Component
@RequiredArgsConstructor
public class WithdrawnAccountChecker implements AccountAccessChecker {

	private final UserReader userReader;

	@Override
	public boolean isBlocked(Long userId) {
		return userReader.existsBlocked(userId, LocalDateTime.now());
	}
}
