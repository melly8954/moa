package com.moa.api.repository.jpa.shortform;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.moa.api.dto.shortform.ShortformStatus;
import com.moa.api.entity.shortform.Shortform;

import jakarta.persistence.LockModeType;

public interface ShortformRepository extends JpaRepository<Shortform, Long> {

	/** 좋아요·조회수를 바꿀 때 행을 잡는다 (빠르게 여러 번 눌러도 수가 한 번만 바뀌게, spec.md Edge Cases) */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from Shortform s where s.id = :id")
	Optional<Shortform> findForUpdateById(@Param("id") Long id);

	List<Shortform> findByStatusAndCreatedAtBefore(ShortformStatus status, LocalDateTime before);

	/** 그 회원이 탈퇴했으면 1 (FR-015) */
	@Query(value = "select count(*) from tb_user where id = :userId and withdrawn_at is not null", nativeQuery = true)
	long countWithdrawnUser(@Param("userId") Long userId);

	/** 파기된 회원의 숏폼 (FR-015) */
	@Query(value = "select s.id from tb_shortform s join tb_user u on u.id = s.user_id where u.purged_at is not null"
		+ " order by s.id", nativeQuery = true)
	List<Long> findIdsOfPurgedUsers();
}
