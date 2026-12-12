package com.moa.api.repository.reader.user;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.moa.api.dto.user.SuspensionType;
import com.moa.api.entity.user.UserSuspension;
import com.moa.api.entity.user.UserSuspensionHistory;
import com.moa.api.repository.jpa.user.UserSuspensionHistoryRepository;
import com.moa.api.repository.jpa.user.UserSuspensionRepository;

import lombok.RequiredArgsConstructor;

/** 회원 정지 조회 (specs/021-member-suspension research R1). 끝 시각이 지난 행도 돌려준다. 지금 정지인지는 부르는 쪽이 본다 */
@Component
@RequiredArgsConstructor
public class UserSuspensionReader {

	private final UserSuspensionRepository suspensionRepository;
	private final UserSuspensionHistoryRepository historyRepository;

	public Optional<UserSuspension> find(Long userId) {
		return suspensionRepository.findById(userId);
	}

	/** 잠가 읽는다 (SELECT … FOR UPDATE). 트랜잭션 안에서 부른다 */
	public Optional<UserSuspension> findForUpdate(Long userId) {
		return suspensionRepository.findForUpdate(userId);
	}

	/** 지금 이 종류로 정지 중인가 (PK 조회 하나) */
	public boolean isActive(Long userId, SuspensionType type, LocalDateTime now) {
		return suspensionRepository.countActive(userId, type.name(), now) > 0;
	}

	/** 여러 회원의 정지 행 (사용자 관리 목록 한 쪽) */
	public List<UserSuspension> findAllForUpdate(Collection<Long> userIds) {
		return suspensionRepository.findAllForUpdate(userIds);
	}

	public List<UserSuspension> findAll(Collection<Long> userIds) {
		return suspensionRepository.findAllById(userIds);
	}

	public List<UserSuspensionHistory> findHistories(Collection<Long> historyIds) {
		return historyRepository.findAllById(historyIds);
	}

	public Optional<UserSuspensionHistory> findHistory(Long historyId) {
		return historyRepository.findById(historyId);
	}

	/** 그 회원의 정지 이력, 최근 것부터 */
	public Page<UserSuspensionHistory> findHistoryPage(Long userId, Pageable pageable) {
		return historyRepository.findByUserIdOrderByStartedAtDescIdDesc(userId, pageable);
	}
}
