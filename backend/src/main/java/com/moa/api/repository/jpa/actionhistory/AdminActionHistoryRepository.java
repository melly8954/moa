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

	/*
	 * moa 026: 이력 내려받기 기록의 검색 조건 JSON에서 그 키의 값이 이 아이디와 같으면 그 값만 바꾼다 (023 FR-013,
	 * specs/026-history-export research R10). 아이디가 드는 키마다 하나씩(JSON 경로는 글자 그대로 둔다). 바꾼 행 수
	 */
	String ERASE_EXPORT_SET = "update tb_admin_action_history set updated_at = :now, "
		+ "export_conditions = JSON_REPLACE(export_conditions, ";
	String ERASE_EXPORT_WHERE = " where action_type = 'HISTORY_EXPORT' and export_conditions is not null "
		+ "and JSON_VALUE(export_conditions, ";

	@Modifying(clearAutomatically = true)
	@Query(
		value = ERASE_EXPORT_SET + "'$.actorLoginId', :replacement)" + ERASE_EXPORT_WHERE
			+ "'$.actorLoginId') = :loginId",
		nativeQuery = true)
	int eraseExportActorLoginId(@Param("loginId") String loginId, @Param("replacement") String replacement,
		@Param("now") LocalDateTime now);

	@Modifying(clearAutomatically = true)
	@Query(
		value = ERASE_EXPORT_SET + "'$.targetLoginId', :replacement)" + ERASE_EXPORT_WHERE
			+ "'$.targetLoginId') = :loginId",
		nativeQuery = true)
	int eraseExportTargetLoginId(@Param("loginId") String loginId, @Param("replacement") String replacement,
		@Param("now") LocalDateTime now);

	@Modifying(clearAutomatically = true)
	@Query(value = ERASE_EXPORT_SET + "'$.loginId', :replacement)" + ERASE_EXPORT_WHERE + "'$.loginId') = :loginId",
		nativeQuery = true)
	int eraseExportLoginId(@Param("loginId") String loginId, @Param("replacement") String replacement,
		@Param("now") LocalDateTime now);
}
