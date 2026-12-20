package com.moa.api.repository.jpa.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.moa.api.entity.user.UserSuspensionHistory;

/** 회원 정지 이력 (specs/021-member-suspension data-model) */
public interface UserSuspensionHistoryRepository extends JpaRepository<UserSuspensionHistory, Long> {

	/** 최근 것부터 (인덱스 user_id, started_at) */
	Page<UserSuspensionHistory> findByUserIdOrderByStartedAtDescIdDesc(Long userId, Pageable pageable);
}
