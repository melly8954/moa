package com.moa.api.repository.jpa.auth;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.moa.api.entity.auth.LoginFailure;

import jakarta.persistence.LockModeType;

/**
 * 로그인 실패 기록 (specs/019-basic-signup research R6). 같은 아이디의 동시 시도가 차례로 세어지게
 * 행을 먼저 만들고(없으면) 잠근 뒤 센다.
 */
public interface LoginFailureRepository extends JpaRepository<LoginFailure, Long> {

	/** 행이 없으면 0회로 만든다. 있으면 그대로 둔다 */
	@Modifying
	@Query(value = "insert into tb_login_failure (login_key, failed_count, last_failed_at, locked_until) "
		+ "values (:loginKey, 0, :now, null) on duplicate key update login_key = login_key", nativeQuery = true)
	int ensure(@Param("loginKey") String loginKey, @Param("now") LocalDateTime now);

	/** 관리자 화면의 잠금 상태 (FR-026). 잠그지 않는다 */
	Optional<LoginFailure> findByLoginKey(String loginKey);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select f from LoginFailure f where f.loginKey = :loginKey")
	Optional<LoginFailure> findForUpdate(@Param("loginKey") String loginKey);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update LoginFailure f set f.failedCount = :count, f.lastFailedAt = :now, f.lockedUntil = :lockedUntil "
		+ "where f.loginKey = :loginKey")
	int write(@Param("loginKey") String loginKey, @Param("count") int count, @Param("now") LocalDateTime now,
		@Param("lockedUntil") LocalDateTime lockedUntil);

	@Modifying
	@Query("delete from LoginFailure f where f.loginKey = :loginKey")
	int deleteByLoginKey(@Param("loginKey") String loginKey);

	/** 정리기 (FR-021) */
	@Modifying
	@Query("delete from LoginFailure f where f.lastFailedAt < :before")
	int deleteLastFailedBefore(@Param("before") LocalDateTime before);
}
