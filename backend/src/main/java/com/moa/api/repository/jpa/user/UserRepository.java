package com.moa.api.repository.jpa.user;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.hibernate.jpa.HibernateHints;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import com.moa.api.entity.user.User;
import com.moa.common.repository.SoftDeleteRepository;
import com.moa.common.security.Role;

import jakarta.persistence.QueryHint;

/**
 * moa 018 (specs/018-member-withdrawal research R8): JPQL·메서드 이름 쿼리는 활동 중인 회원만 본다(User.ACTIVE).
 * native 쿼리는 그 조건을 타지 않는다. 유예 중인 회원을 봐야 하는 곳(로그인, 복구, 탈퇴 확인)만 쓴다.
 */
public interface UserRepository extends SoftDeleteRepository<User, Long> {

	/** 이 로그인 아이디를 쓰는 회원. 유예 중인 회원도 나온다 (아이디는 파기할 때까지 붙잡는다, FR-012) */
	@Query(value = "select * from tb_user where login_id = :loginId and deleted_at is null", nativeQuery = true)
	Optional<User> findByLoginId(@Param("loginId") String loginId);

	/** moa 018: 유예 중인 회원도 나온다. 관리자가 지운 회원은 나오지 않는다 */
	@Query(value = "select * from tb_user where id = :id and deleted_at is null", nativeQuery = true)
	Optional<User> findIncludingWithdrawn(@Param("id") Long id);

	/** moa 018: 탈퇴·복구 전에 행을 잠근다. 유예 중인 회원도 나온다 */
	@Query(value = "select * from tb_user where id = :id and deleted_at is null for update", nativeQuery = true)
	Optional<User> findForUpdateIncludingWithdrawn(@Param("id") Long id);

	/** moa 018: 지운 회원과 파기된 회원까지 (회원 상태 조회) */
	@Query(value = "select * from tb_user where id = :id", nativeQuery = true)
	Optional<User> findInAnyState(@Param("id") Long id);

	/**
	 * moa 018: 스스로 탈퇴한 회원이면 1. 요청마다 부르므로 PK로 한 행만 본다.
	 * native 쿼리는 Hibernate가 무엇을 읽는지 몰라 부르기 전에 대기 변경을 모두 DB로 내보낸다(AUTO). 다른 기능의 트랜잭션 중간(notify 등)에서
	 * 불리므로 내보내지 않게 한다(COMMIT). withdrawn_at은 탈퇴·복구 트랜잭션만 바꾸고, 같은 트랜잭션에서 바꾼 뒤 이것을 부르는 곳은 없다
	 */
	@QueryHints(@QueryHint(name = HibernateHints.HINT_FLUSH_MODE, value = "COMMIT"))
	@Query(value = "select count(*) from tb_user where id = :id and withdrawn_at is not null", nativeQuery = true)
	long countWithdrawn(@Param("id") Long id);

	/**
	 * moa 021: 막힌 계정이면 1. 스스로 탈퇴했거나(018) 지금 접속 차단 정지 중이다(specs/021-member-suspension FR-011, research R4).
	 * 요청마다 부르므로 PK 조회 하나로 두 조건을 함께 본다. 대기 변경을 내보내지 않는 이유는 {@link #countWithdrawn}과 같다
	 */
	@QueryHints(@QueryHint(name = HibernateHints.HINT_FLUSH_MODE, value = "COMMIT"))
	@Query(value = "select count(*) from tb_user u where u.id = :id and (u.withdrawn_at is not null or exists ("
		+ "select 1 from tb_user_suspension s where s.user_id = u.id and s.type = 'ACCESS_BLOCKED' "
		+ "and (s.ends_at is null or s.ends_at > :now)))", nativeQuery = true)
	long countBlocked(@Param("id") Long id, @Param("now") LocalDateTime now);

	/**
	 * moa 017: 이 시각 전에 스스로 탈퇴한 회원 ID (유예 중, 파기됨). 복구한 회원은 withdrawn_at이 비어 빠진다.
	 * 탈퇴 회원은 기본 조회에 없으므로 native로 읽는다 (specs/017-customer-center FR-017·research R10)
	 */
	@Query(value = "select id from tb_user where withdrawn_at is not null and withdrawn_at <= :cutoff",
		nativeQuery = true)
	List<Long> findIdsWithdrawnBefore(@Param("cutoff") LocalDateTime cutoff);

	// ---------- moa 018 US5: 관리자가 지운 계정 (specs/018-member-withdrawal FR-026·FR-027, research R17·R18) ----------

	/** 관리자 삭제 조건: 지움, 스스로 탈퇴하지 않음, 파기 전 */
	String ADMIN_DELETED = "deleted_at is not null and withdrawn_at is null and purged_at is null";

	/** 이 아이디로 cutoff 뒤에 관리자가 지운 계정 중 가장 최근 것 (로그인 안내 A404) */
	@Query(value = "select * from tb_user where login_id = :loginId and deleted_at > :cutoff and " + ADMIN_DELETED
		+ " order by deleted_at desc, id desc limit 1", nativeQuery = true)
	Optional<User> findAdminDeletedByLoginId(@Param("loginId") String loginId, @Param("cutoff") LocalDateTime cutoff);

	/** 이 회원이 cutoff 뒤에 관리자가 지운 계정이면 (소셜 로그인 안내 A404) */
	@Query(value = "select * from tb_user where id = :id and deleted_at > :cutoff and " + ADMIN_DELETED,
		nativeQuery = true)
	Optional<User> findAdminDeletedSince(@Param("id") Long id, @Param("cutoff") LocalDateTime cutoff);

	/** 복구 전에 행을 잠근다. 지우기·파기도 같은 행을 잠가 하나만 된다 */
	@Query(value = "select * from tb_user where id = :id and " + ADMIN_DELETED + " for update", nativeQuery = true)
	Optional<User> findAdminDeletedForUpdate(@Param("id") Long id);

	/**
	 * moa 018 US6: "파기 예정 계정" 조건과 거르기 (FR-031, 2026-12-27). 파기 전이고 스스로 탈퇴했거나 관리자가 지움.
	 * pending: WITHDRAWAL(탈퇴 예정), DELETION(관리자가 지움, 탈퇴하지 않음), null(모두)
	 */
	String PURGE_PENDING = "id <> :systemId and purged_at is null "
		+ "and (withdrawn_at is not null or deleted_at is not null) "
		+ "and (:pending is null or (:pending = 'WITHDRAWAL' and withdrawn_at is not null) "
		+ "or (:pending = 'DELETION' and withdrawn_at is null)) "
		+ "and (:keyword is null or login_id like concat('%', :keyword, '%') or name like concat('%', :keyword, '%')) "
		+ "and (:role is null or role = :role)";

	/** 관리자 목록의 "파기 예정 계정" 보기. 요청 시각(탈퇴한 때, 없으면 지운 때) 최신 순 */
	@Query(value = "select * from tb_user where " + PURGE_PENDING
		+ " order by coalesce(withdrawn_at, deleted_at) desc, id desc",
		countQuery = "select count(*) from tb_user where " + PURGE_PENDING, nativeQuery = true)
	Page<User> findPurgePending(@Param("systemId") Long systemId, @Param("keyword") String keyword,
		@Param("role") String role, @Param("pending") String pending, Pageable pageable);

	/** 관리자 복구: 지운 칸 셋을 비운다. 같은 아이디의 계정이 있으면 uk_user_login_id_active_key 위반이다 */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query(value = "update tb_user set deleted_at = null, deleted_by = null, deleted_reason = null, updated_at = :now, "
		+ "updated_by = :actorId where id = :id and " + ADMIN_DELETED, nativeQuery = true)
	int restoreDeleted(@Param("id") Long id, @Param("now") LocalDateTime now, @Param("actorId") Long actorId);

	boolean existsByRole(Role role);

	/** 활동 중인 회원만 나온다 (User.ACTIVE). 없는 ID는 빠진다 */
	List<User> findByIdIn(Collection<Long> ids);
}
