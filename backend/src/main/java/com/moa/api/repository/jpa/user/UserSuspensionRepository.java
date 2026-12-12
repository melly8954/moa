package com.moa.api.repository.jpa.user;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.hibernate.jpa.HibernateHints;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import com.moa.api.entity.user.UserSuspension;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

/** 지금 걸린 회원 정지 (specs/021-member-suspension research R1) */
public interface UserSuspensionRepository extends JpaRepository<UserSuspension, Long> {

	/** 걸기·풀기·바꾸기 전에 잠가 읽는다 (회원 행 잠금 다음, research R1 "동시") */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from UserSuspension s where s.userId = :userId")
	Optional<UserSuspension> findForUpdate(@Param("userId") Long userId);

	/**
	 * 지금 이 종류로 정지 중이면 1. 쓰기 요청마다·STOMP 프레임마다 부르므로 PK로 한 행만 본다.
	 * 다른 기능의 트랜잭션 중간에서 불려도 대기 변경을 내보내지 않는다(COMMIT, 018 UserRepository.countWithdrawn과 같다)
	 */
	@QueryHints(@QueryHint(name = HibernateHints.HINT_FLUSH_MODE, value = "COMMIT"))
	@Query(value = "select count(*) from tb_user_suspension where user_id = :userId and type = :type "
		+ "and (ends_at is null or ends_at > :now)", nativeQuery = true)
	long countActive(@Param("userId") Long userId, @Param("type") String type, @Param("now") LocalDateTime now);

	/**
	 * 관리자 지우기 전에 잠가 읽는다 (회원 행 잠금 다음, spec D4). 잠금 읽기라 다른 트랜잭션이 막 커밋한 정지도 본다
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from UserSuspension s where s.userId in :userIds order by s.userId")
	List<UserSuspension> findAllForUpdate(@Param("userIds") Collection<Long> userIds);
}
