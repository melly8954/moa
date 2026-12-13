package com.moa.api.service.user;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.moa.api.dto.user.MySuspensionDto;
import com.moa.api.dto.user.SuspensionDto;
import com.moa.api.dto.user.SuspensionEndType;
import com.moa.api.dto.user.SuspensionHistoryDto;
import com.moa.api.dto.user.SuspensionPeriod;
import com.moa.api.dto.user.SuspensionType;
import com.moa.api.entity.user.User;
import com.moa.api.entity.user.UserSuspension;
import com.moa.api.entity.user.UserSuspensionHistory;
import com.moa.api.repository.reader.user.UserReader;
import com.moa.api.repository.reader.user.UserSuspensionReader;
import com.moa.api.repository.writer.user.UserSuspensionWriter;
import com.moa.common.audit.AuditProperties;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.mail.AuthMailProperties;
import com.moa.common.response.ApiTimes;
import com.moa.common.security.LoginAttemptedEvent;
import com.moa.common.security.Role;

import lombok.RequiredArgsConstructor;

/**
 * 회원 정지 걸기·풀기·바꾸기·조회 (specs/021-member-suspension FR-001~FR-005·FR-017, research R1).
 *
 * <p>
 * 지금 정지 = tb_user_suspension 행이 있고 끝 시각이 없거나(영구) 지금보다 뒤다. 끝 시각이 지난 행은 남아도 정지가 아니고 다음 걸기·풀기 때
 * 덮이거나 지워진다(spec D7, 따로 정리하지 않는다). 걸기·풀기는 회원 행을 먼저 잠근다(탈퇴·관리자 삭제·파기와 같은 잠금).
 * 사유는 로그에 남기지 않는다 (FR-018).
 * </p>
 */
@Service
@RequiredArgsConstructor
public class UserSuspensionService {

	private final UserReader userReader;
	private final UserSuspensionReader suspensionReader;
	private final UserSuspensionWriter suspensionWriter;
	private final AuditProperties auditProperties;
	private final AuthMailProperties authMailProperties;
	private final ApplicationEventPublisher eventPublisher;

	/** 지금 걸린 정지. 없거나 끝 시각이 지났으면 비었다 */
	public Optional<SuspensionDto> findActive(Long userId, LocalDateTime now) {
		return suspensionReader.find(userId)
			.filter(suspension -> suspension.isActive(now))
			.flatMap(suspension -> suspensionReader.findHistory(suspension.getHistoryId()))
			.map(SuspensionDto::from);
	}

	/** 여러 회원의 지금 정지 (사용자 관리 목록, research R8). 정지 중인 회원만 들어 있다. 쿼리는 둘이다 */
	public Map<Long, SuspensionDto> findActiveAll(Collection<Long> userIds, LocalDateTime now) {
		if (userIds.isEmpty()) {
			return Map.of();
		}
		Map<Long, Long> historyIdByUser = suspensionReader.findAll(userIds).stream()
			.filter(suspension -> suspension.isActive(now))
			.collect(Collectors.toMap(UserSuspension::getUserId, UserSuspension::getHistoryId));
		if (historyIdByUser.isEmpty()) {
			return Map.of();
		}
		return suspensionReader.findHistories(historyIdByUser.values()).stream()
			.collect(Collectors.toMap(UserSuspensionHistory::getUserId, SuspensionDto::from));
	}

	/**
	 * moa 002·018: 영구 정지 계정은 관리자가 지울 수 없다 (FR-013, spec D4). 한꺼번에 지우기는 하나라도 있으면 아무것도 지우지 않는다.
	 * 부르는 쪽이 대상 회원 행을 먼저 잠근다(정지도 같은 행을 잠가 둘이 차례로 돈다). 정지 행은 잠금 읽기로 최신을 본다
	 *
	 * @throws ServiceException 영구 정지 계정이 있으면 A407(details.ids)
	 */
	public void requireNoPermanent(Collection<Long> userIds) {
		List<Long> permanent = suspensionReader.findAllForUpdate(userIds).stream()
			.filter(UserSuspension::isPermanent)
			.map(UserSuspension::getUserId)
			.sorted()
			.toList();
		if (!permanent.isEmpty()) {
			throw ServiceException.withDetails(ErrorCode.SUSPENSION_PERMANENT,
				Map.<String, Object>of("ids", permanent));
		}
	}

	/** 회원 본인의 지금 정지와 운영 이메일 (정지 띠, research R11). 정지 중이 아니면 비었다 */
	public Optional<MySuspensionDto> findMine(Long userId, LocalDateTime now) {
		return findActive(userId, now).map(suspension -> new MySuspensionDto(suspension.type(), suspension.endsAt(),
			suspension.reason(), authMailProperties.supportContact()));
	}

	/** 지금 접속 차단 정지 중인가 (로그인·연동·복구 안내, research R5) */
	public boolean isAccessBlocked(Long userId, LocalDateTime now) {
		return suspensionReader.isActive(userId, SuspensionType.ACCESS_BLOCKED, now);
	}

	/**
	 * 본인 확인(비밀번호·복구)을 마친 회원이 접속 차단 정지 중이면 로그인시키지 않는다. 접속 이력에 실패 A405를 남긴다
	 * (specs/021-member-suspension FR-011, research R5: 018 복구, 019 연동)
	 *
	 * @throws ServiceException 접속 차단 정지 중이면 A405(details.until·supportEmail)
	 */
	public void requireNotAccessBlocked(Long userId, String loginId, LocalDateTime now) {
		Optional<UserSuspension> blocked = suspensionReader.find(userId)
			.filter(suspension -> suspension.getType() == SuspensionType.ACCESS_BLOCKED && suspension.isActive(now));
		if (blocked.isPresent()) {
			eventPublisher.publishEvent(LoginAttemptedEvent.failed(loginId, ErrorCode.ACCOUNT_SUSPENDED.getCode()));
			throw suspended(ErrorCode.ACCOUNT_SUSPENDED, blocked.get().getEndsAt(), true);
		}
	}

	/**
	 * moa 010 US6(019 연동): 정지 중(두 종류)에는 소셜 계정을 잇지 않는다 (specs/021-member-suspension FR-009, D3, plan P6).
	 * 비밀번호를 맞힌 다음에 부른다
	 *
	 * @throws ServiceException 접속 차단 정지면 A405(접속 이력 실패 A405), 읽기 전용 정지면 A406(details.until)
	 */
	public void requireLinkable(Long userId, String loginId, LocalDateTime now) {
		requireNotAccessBlocked(userId, loginId, now);
		Optional<UserSuspension> readOnly = suspensionReader.find(userId)
			.filter(suspension -> suspension.getType() == SuspensionType.READ_ONLY && suspension.isActive(now));
		if (readOnly.isPresent()) {
			throw suspended(ErrorCode.ACCOUNT_READ_ONLY, readOnly.get().getEndsAt(), false);
		}
	}

	/**
	 * moa 022: 네이버 이메일 코드를 맞힌 사람에게 점유 주인이 정지 중인지 알린다 (specs/022-naver-login US3-AC7). 아직 로그인 시도가
	 * 아니라(연동을 고르기 전) 접속 이력을 남기지 않는다. 연동을 고른 뒤에는 {@link #requireLinkable}로 다시 본다
	 *
	 * @throws ServiceException 접속 차단 정지면 A405, 읽기 전용 정지면 A406 (details는 {@link #requireLinkable}과 같다)
	 */
	public void requireLinkableWithoutHistory(Long userId, LocalDateTime now) {
		Optional<UserSuspension> active = suspensionReader.find(userId).filter(suspension -> suspension.isActive(now));
		if (active.isEmpty()) {
			return;
		}
		if (active.get().getType() == SuspensionType.ACCESS_BLOCKED) {
			throw suspended(ErrorCode.ACCOUNT_SUSPENDED, active.get().getEndsAt(), true);
		}
		throw suspended(ErrorCode.ACCOUNT_READ_ONLY, active.get().getEndsAt(), false);
	}

	/**
	 * 정지한다. 이미 정지 중이면 새 정지로 바꾼다(이전 이력 REPLACED, spec D6). 행위자(이력 created_by)는 로그인한 관리자다.
	 *
	 * @param reason 앞뒤 공백을 뺀 사유 (요청 DTO가 2~200자를 본다)
	 * @return 건 정지와, 바꾼 것인지
	 * @throws ServiceException 없는 회원이면 R001. 회원(USER)이 아니거나 시스템 계정, 탈퇴 유예 중, 관리자가 지운 계정이면 B001
	 */
	public Suspended suspend(Long userId, SuspensionType type, SuspensionPeriod period, String reason, Long adminId,
		LocalDateTime now) {
		lockSuspendable(userId);
		UserSuspensionHistory history = suspensionWriter
			.saveHistory(new UserSuspensionHistory(userId, type, period, now, reason));
		Optional<UserSuspension> current = suspensionReader.findForUpdate(userId);
		boolean replaced = current.filter(suspension -> suspension.isActive(now)).isPresent();
		@Nullable SuspensionDto previous = null;
		if (replaced) {
			Optional<UserSuspensionHistory> replacedHistory = suspensionReader
				.findHistory(current.get().getHistoryId());
			replacedHistory.ifPresent(old -> old.end(SuspensionEndType.REPLACED, now, adminId));
			// moa 023: 작업 이력의 "정지 변경" 세부 (바뀌기 전 종류·기간)
			previous = replacedHistory.map(SuspensionDto::from).orElse(null);
		}
		if (current.isPresent()) {
			current.get().replace(history.getId(), type, history.getEndsAt());
		} else {
			suspensionWriter.save(new UserSuspension(userId, history.getId(), type, history.getEndsAt()));
		}
		return new Suspended(SuspensionDto.from(history), replaced, previous);
	}

	/**
	 * 관리자가 푼다. 지금 정지 행을 지우고 이력에 RELEASED와 푼 관리자·시각을 남긴다.
	 *
	 * @return 푼 정지
	 * @throws ServiceException 없는 회원이면 R001, 정지 중이 아니면(없거나 끝 시각 지남) B001
	 */
	public SuspensionDto release(Long userId, Long adminId, LocalDateTime now) {
		userReader.findForUpdateIncludingWithdrawn(userId)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		UserSuspension current = suspensionReader.findForUpdate(userId)
			.filter(suspension -> suspension.isActive(now))
			.orElseThrow(() -> new ServiceException(ErrorCode.INVALID_STATE, "정지 중이 아닙니다."));
		UserSuspensionHistory history = suspensionReader.findHistory(current.getHistoryId())
			.orElseThrow(() -> new ServiceException(ErrorCode.INVALID_STATE, "정지 중이 아닙니다."));
		history.end(SuspensionEndType.RELEASED, now, adminId);
		suspensionWriter.delete(current);
		return SuspensionDto.from(history);
	}

	/**
	 * 정지 이력, 최근 것부터. 끝난 방법 EXPIRED는 읽을 때 정한다
	 *
	 * @throws ServiceException 없는 회원이면 R001
	 */
	public Page<SuspensionHistoryDto> history(Long userId, Pageable pageable, LocalDateTime now) {
		userReader.findIncludingWithdrawn(userId).orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		Page<UserSuspensionHistory> page = suspensionReader.findHistoryPage(userId, pageable);
		Set<Long> adminIds = new HashSet<>();
		page.forEach(history -> {
			adminIds.add(history.getCreatedBy());
			if (history.getEndedBy() != null) {
				adminIds.add(history.getEndedBy());
			}
		});
		Map<Long, String> names = userReader.findAll(adminIds).stream()
			.collect(Collectors.toMap(User::getId, User::getName));
		return page.map(history -> toHistoryDto(history, names::get, now));
	}

	/** 정지 안내 오류. 끝 시각(영구면 없음)과, 접속 차단이면 운영 이메일(있으면)을 싣는다. 사유는 싣지 않는다 (spec D9) */
	private ServiceException suspended(ErrorCode code, @Nullable LocalDateTime until, boolean withSupportEmail) {
		Map<String, Object> details = new HashMap<>();
		if (until != null) {
			details.put("until", String.valueOf(ApiTimes.of(until)));
		}
		String supportEmail = authMailProperties.supportContact();
		if (withSupportEmail && supportEmail != null) {
			details.put("supportEmail", supportEmail);
		}
		return ServiceException.withDetails(code, details);
	}

	private void lockSuspendable(Long userId) {
		Optional<User> found = userReader.findForUpdateIncludingWithdrawn(userId);
		if (found.isEmpty()) {
			// 지운 회원은 잠금 조회에 없다. 있었던 회원이면 B001, 아예 없으면 R001
			throw userReader.findInAnyState(userId).isPresent()
				? new ServiceException(ErrorCode.INVALID_STATE, "정지할 수 없는 계정입니다.")
				: new ServiceException(ErrorCode.NOT_FOUND);
		}
		User user = found.get();
		if (user.getRole() != Role.USER || user.isWithdrawn() || user.getId().equals(auditProperties.systemActorId())) {
			throw new ServiceException(ErrorCode.INVALID_STATE, "정지할 수 없는 계정입니다.");
		}
	}

	private static SuspensionHistoryDto toHistoryDto(UserSuspensionHistory history,
		Function<Long, @Nullable String> names, LocalDateTime now) {
		SuspensionEndType endType = history.endTypeAt(now);
		LocalDateTime endedAt = endType == SuspensionEndType.EXPIRED ? history.getEndsAt() : history.getEndedAt();
		Long endedBy = history.getEndedBy();
		return new SuspensionHistoryDto(history.getId(), history.getType(), history.getPeriod(), history.getStartedAt(),
			history.getEndsAt(), history.getReason(), history.getCreatedBy(), names.apply(history.getCreatedBy()),
			endType, endedAt, endedBy, endedBy == null ? null : names.apply(endedBy));
	}

	/**
	 * 정지를 건 결과
	 *
	 * @param replaced 이미 걸린 정지를 바꿨는가 (spec D6)
	 * @param previous 바꾼 경우 바뀌기 전 정지 (specs/023-admin-action-history FR-005). 바꾸지 않았으면 null
	 */
	public record Suspended(SuspensionDto suspension, boolean replaced, @Nullable SuspensionDto previous) {
	}
}
