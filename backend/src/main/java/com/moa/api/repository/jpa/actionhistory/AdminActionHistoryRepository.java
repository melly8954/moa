package com.moa.api.repository.jpa.actionhistory;

import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.moa.api.entity.actionhistory.AdminActionHistory;

/** 관리자 작업 이력 (specs/023-admin-action-history). 목록 조회는 Reader가 QueryDSL로 한다 */
public interface AdminActionHistoryRepository extends JpaRepository<AdminActionHistory, Long> {

	@Modifying
	@Query("delete from AdminActionHistory h where h.createdAt < :cutoff")
	int deleteCreatedBefore(@Param("cutoff") LocalDateTime cutoff);

	/** 대상이 이 계정인 행의 아이디·닉네임#태그·사유를 지운다. 지울 값이 있던 행 수 (FR-013) */
	@Modifying(clearAutomatically = true)
	@Query("update AdminActionHistory h set h.targetLoginId = null, h.targetNickname = null, "
		+ "h.targetNicknameTag = null, h.reason = null, h.updatedAt = :now where h.targetUserId = :userId "
		+ "and (h.targetLoginId is not null or h.targetNickname is not null or h.targetNicknameTag is not null "
		+ "or h.reason is not null)")
	int eraseTarget(@Param("userId") Long userId, @Param("now") LocalDateTime now);

	/** 작업자가 이 계정인 행의 작업자 아이디를 지운다. 지울 값이 있던 행 수 (FR-013) */
	@Modifying(clearAutomatically = true)
	@Query("update AdminActionHistory h set h.actorLoginId = null, h.updatedAt = :now where h.actorUserId = :userId "
		+ "and h.actorLoginId is not null")
	int eraseActor(@Param("userId") Long userId, @Param("now") LocalDateTime now);
}
