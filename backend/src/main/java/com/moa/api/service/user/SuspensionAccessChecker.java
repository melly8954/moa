package com.moa.api.service.user;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.moa.api.dto.user.SuspensionType;
import com.moa.api.entity.user.UserSuspension;
import com.moa.api.repository.reader.user.UserSuspensionReader;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.response.ApiTimes;
import com.moa.common.security.access.WriteAccessChecker;

import lombok.RequiredArgsConstructor;

/**
 * 읽기 전용 정지 회원의 쓰기를 막는다 (specs/021-member-suspension FR-006~FR-008, research R2·R3).
 * 쓰기 요청(허용 목록 밖)과 STOMP SEND 프레임마다 부른다. 지금 정지 행을 PK로 한 번 읽는다.
 */
@Component
@RequiredArgsConstructor
public class SuspensionAccessChecker implements WriteAccessChecker {

	private final UserSuspensionReader suspensionReader;

	@Override
	public boolean isReadOnly(Long userId) {
		return suspensionReader.isActive(userId, SuspensionType.READ_ONLY, LocalDateTime.now());
	}

	/**
	 * @throws ServiceException 읽기 전용 정지 중이면 A406. details.until은 끝 시각(영구면 없음)
	 */
	@Override
	public void requireWritable(Long userId) {
		LocalDateTime now = LocalDateTime.now();
		Optional<UserSuspension> readOnly = suspensionReader.find(userId)
			.filter(suspension -> suspension.getType() == SuspensionType.READ_ONLY && suspension.isActive(now));
		if (readOnly.isEmpty()) {
			return;
		}
		LocalDateTime until = readOnly.get().getEndsAt();
		throw until == null ? new ServiceException(ErrorCode.ACCOUNT_READ_ONLY)
			: ServiceException.withDetails(ErrorCode.ACCOUNT_READ_ONLY,
				Map.<String, Object>of("until", String.valueOf(ApiTimes.of(until))));
	}
}
