package com.moa.api.application.v1.user;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.moa.api.dto.user.MySuspensionDto;
import com.moa.api.dto.user.NoticeChannel;
import com.moa.api.dto.user.SuspensionDto;
import com.moa.api.dto.user.SuspensionHistoryDto;
import com.moa.api.dto.user.SuspensionPeriod;
import com.moa.api.dto.user.SuspensionType;
import com.moa.api.realtime.RealtimeSessions;
import com.moa.api.service.user.SuspensionNoticeService;
import com.moa.api.service.user.UserSuspensionService;
import com.moa.api.service.user.UserSuspensionService.Suspended;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.token.AuthTokenService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 회원 정지 (specs/021-member-suspension contracts/suspension-api.md, research R4·R8·R9).
 * 관리자 정지·해제·이력은 002 사용자 관리(권한 USER_MANAGE)에 더하고, 회원은 자기 정지만 읽는다.
 * 로그에는 회원 ID와 종류만 남긴다. 사유·이메일을 남기지 않는다 (FR-018)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserSuspensionApplication {

	private final UserSuspensionService userSuspensionService;
	private final SuspensionNoticeService suspensionNoticeService;
	private final AuthTokenService authTokenService;
	private final RealtimeSessions realtimeSessions;
	private final TransactionTemplate transactionTemplate;

	/** 내 정지 (정지 띠, research R11). 정지 중이 아니면 비었다. 관리자 계정은 정지되지 않아 늘 비었다 */
	@Transactional(readOnly = true)
	public Optional<MySuspensionDto> mine(Long userId) {
		return userSuspensionService.findMine(userId, LocalDateTime.now());
	}

	/** 지금 걸린 정지 (관리자 드로어). 없으면 비었다 */
	@Transactional(readOnly = true)
	public Optional<SuspensionDto> current(Long userId) {
		return userSuspensionService.findActive(userId, LocalDateTime.now());
	}

	/**
	 * 정지하거나 바꾼다 (spec D6). 한 트랜잭션에서 정지를 저장하고, 접속 차단이면 리프레시 토큰을 모두 지운다. 커밋된 뒤 메일을 보내고,
	 * 접속 차단이면 실시간 연결을 닫는다 (018 탈퇴와 같은 순서, research R4)
	 */
	public SuspensionDto suspend(AuthPrincipal admin, Long userId, SuspensionType type, SuspensionPeriod period,
		String reason) {
		// DB(DATETIME(6))와 같은 정밀도로 맞춘다
		LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
		Suspended suspended = transactionTemplate.execute(status -> {
			Suspended result = userSuspensionService.suspend(userId, type, period, reason, admin.userId(), now);
			if (type == SuspensionType.ACCESS_BLOCKED) {
				authTokenService.revokeAll(userId);
			}
			suspensionNoticeService.requestSuspended(userId, result.suspension());
			return result;
		});
		if (type == SuspensionType.ACCESS_BLOCKED) {
			realtimeSessions.closeAll(userId);
		}
		log.info("회원 정지: userId={} type={} period={} replaced={}", userId, type, period, suspended.replaced());
		return suspended.suspension();
	}

	/** 관리자가 푼다. 커밋된 뒤 해제 메일 */
	@Transactional
	public void release(AuthPrincipal admin, Long userId) {
		LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
		userSuspensionService.release(userId, admin.userId(), now);
		suspensionNoticeService.requestReleased(userId, now);
		log.info("회원 정지 해제: userId={}", userId);
	}

	/** 정지 이력, 최근 것부터 */
	@Transactional(readOnly = true)
	public Page<SuspensionHistoryDto> history(Long userId, Pageable pageable) {
		return userSuspensionService.history(userId, pageable, LocalDateTime.now());
	}

	/** 정지 창의 알림 메일 미리 보기 (주소 원문은 주지 않는다) */
	@Transactional(readOnly = true)
	public NoticeChannel noticeChannel(Long userId) {
		return suspensionNoticeService.channelOf(userId);
	}
}
