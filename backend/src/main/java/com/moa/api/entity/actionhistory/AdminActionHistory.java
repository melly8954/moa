package com.moa.api.entity.actionhistory;

import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.actionhistory.AdminActionRecord;
import com.moa.api.dto.actionhistory.AdminActionType;
import com.moa.api.dto.actionhistory.RestoreLock;
import com.moa.api.dto.user.SuspensionPeriod;
import com.moa.api.dto.user.SuspensionType;
import com.moa.common.entity.BaseTimeEntity;
import com.moa.common.entity.HardDelete;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 관리자 작업 이력 (specs/023-admin-action-history data-model). 작업 한 번·대상 계정 하나에 한 행이고 작업 시각은 created_at이다.
 * 고치지 않는다 (FR-008). 계정이 파기되면 그 사람의 아이디·닉네임#태그·사유만 지운다 (FR-013, 벌크 갱신).
 * 아이디·닉네임·사유는 개인정보라 toString을 두지 않는다.
 */
@Getter
@Entity
@Table(name = "tb_admin_action_history")
@HardDelete(reason = "보관 기간(1년)이 지난 작업 이력은 정리기가 지우고 파기 이력을 남긴다 (specs/023-admin-action-history FR-012)")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminActionHistory extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(name = "action_type", nullable = false, length = 30)
	private AdminActionType actionType;

	@Column(name = "actor_user_id", nullable = false)
	private Long actorUserId;

	@Column(name = "actor_login_id", length = 50)
	private @Nullable String actorLoginId;

	@Column(name = "target_user_id", nullable = false)
	private Long targetUserId;

	@Column(name = "target_login_id", length = 50)
	private @Nullable String targetLoginId;

	@Column(name = "target_nickname", length = 50)
	private @Nullable String targetNickname;

	@Column(name = "target_nickname_tag", length = 4)
	private @Nullable String targetNicknameTag;

	@Column(length = 200)
	private @Nullable String reason;

	@Enumerated(EnumType.STRING)
	@Column(name = "suspension_type", length = 20)
	private @Nullable SuspensionType suspensionType;

	@Enumerated(EnumType.STRING)
	@Column(name = "suspension_period", length = 20)
	private @Nullable SuspensionPeriod suspensionPeriod;

	@Column(name = "suspension_ends_at")
	private @Nullable LocalDateTime suspensionEndsAt;

	@Enumerated(EnumType.STRING)
	@Column(name = "previous_suspension_type", length = 20)
	private @Nullable SuspensionType previousSuspensionType;

	@Enumerated(EnumType.STRING)
	@Column(name = "previous_suspension_period", length = 20)
	private @Nullable SuspensionPeriod previousSuspensionPeriod;

	@Enumerated(EnumType.STRING)
	@Column(name = "restore_lock", length = 20)
	private @Nullable RestoreLock restoreLock;

	/** 작업 종류별 칸 규칙은 {@link AdminActionRecord}의 생성 메서드가 지킨다 */
	public AdminActionHistory(AdminActionRecord record) {
		this.actionType = record.type();
		this.actorUserId = record.actor().userId();
		this.actorLoginId = record.actor().loginId();
		this.targetUserId = record.target().userId();
		this.targetLoginId = record.target().loginId();
		this.targetNickname = record.target().nickname();
		this.targetNicknameTag = record.target().nicknameTag();
		this.reason = record.reason();
		this.suspensionType = record.details().suspensionType();
		this.suspensionPeriod = record.details().suspensionPeriod();
		this.suspensionEndsAt = record.details().suspensionEndsAt();
		this.previousSuspensionType = record.details().previousSuspensionType();
		this.previousSuspensionPeriod = record.details().previousSuspensionPeriod();
		this.restoreLock = record.details().restoreLock();
	}
}
