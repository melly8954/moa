package com.moa.api.entity.actionhistory;

import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.actionhistory.AdminActionRecord;
import com.moa.api.dto.actionhistory.AdminActionType;
import com.moa.api.dto.actionhistory.ForbiddenWordDetails;
import com.moa.api.dto.actionhistory.HistoryExportDetails;
import com.moa.api.dto.actionhistory.RestoreLock;
import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;
import com.moa.api.dto.historyexport.ExportFormat;
import com.moa.api.dto.historyexport.ExportHistory;
import com.moa.api.dto.user.AccountSnapshot;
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

	/** 대상 계정이 없는 작업(금칙어, specs/025-forbidden-words FR-014)은 null */
	@Column(name = "target_user_id")
	private @Nullable Long targetUserId;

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

	// moa 025: 금칙어 작업의 세부 (specs/025-forbidden-words data-model). 다른 작업이면 모두 null
	@Column(name = "forbidden_word", length = 30)
	private @Nullable String forbiddenWord;

	@Enumerated(EnumType.STRING)
	@Column(name = "forbidden_word_type", length = 20)
	private @Nullable ForbiddenWordType forbiddenWordType;

	@Enumerated(EnumType.STRING)
	@Column(name = "forbidden_word_action", length = 20)
	private @Nullable ForbiddenWordAction forbiddenWordAction;

	@Column(name = "previous_forbidden_word", length = 30)
	private @Nullable String previousForbiddenWord;

	@Enumerated(EnumType.STRING)
	@Column(name = "previous_forbidden_word_type", length = 20)
	private @Nullable ForbiddenWordType previousForbiddenWordType;

	@Enumerated(EnumType.STRING)
	@Column(name = "previous_forbidden_word_action", length = 20)
	private @Nullable ForbiddenWordAction previousForbiddenWordAction;

	@Column(name = "bulk_created_count")
	private @Nullable Integer bulkCreatedCount;

	@Column(name = "bulk_skipped_count")
	private @Nullable Integer bulkSkippedCount;

	// moa 026: 이력 내려받기의 세부 (specs/026-history-export data-model). 다른 작업이면 모두 null
	@Enumerated(EnumType.STRING)
	@Column(name = "export_history", length = 20)
	private @Nullable ExportHistory exportHistory;

	@Enumerated(EnumType.STRING)
	@Column(name = "export_format", length = 10)
	private @Nullable ExportFormat exportFormat;

	/** 검색 조건 JSON 글. 계정 파기 때 조건 속 같은 아이디는 바꿔 둔다 (023 FR-013) */
	@Column(name = "export_conditions", length = 1000)
	private @Nullable String exportConditions;

	@Column(name = "export_row_count")
	private @Nullable Integer exportRowCount;

	/** 작업 종류별 칸 규칙은 {@link AdminActionRecord}의 생성 메서드가 지킨다 */
	public AdminActionHistory(AdminActionRecord record) {
		this.actionType = record.type();
		this.actorUserId = record.actor().userId();
		this.actorLoginId = record.actor().loginId();
		AccountSnapshot target = record.target();
		if (target != null) {
			this.targetUserId = target.userId();
			this.targetLoginId = target.loginId();
			this.targetNickname = target.nickname();
			this.targetNicknameTag = target.nicknameTag();
		}
		this.reason = record.reason();
		this.suspensionType = record.details().suspensionType();
		this.suspensionPeriod = record.details().suspensionPeriod();
		this.suspensionEndsAt = record.details().suspensionEndsAt();
		this.previousSuspensionType = record.details().previousSuspensionType();
		this.previousSuspensionPeriod = record.details().previousSuspensionPeriod();
		this.restoreLock = record.details().restoreLock();
		ForbiddenWordDetails word = record.forbiddenWord();
		this.forbiddenWord = word.keyword();
		this.forbiddenWordType = word.type();
		this.forbiddenWordAction = word.action();
		this.previousForbiddenWord = word.previousKeyword();
		this.previousForbiddenWordType = word.previousType();
		this.previousForbiddenWordAction = word.previousAction();
		this.bulkCreatedCount = word.bulkCreatedCount();
		this.bulkSkippedCount = word.bulkSkippedCount();
		HistoryExportDetails export = record.historyExport();
		this.exportHistory = export.history();
		this.exportFormat = export.format();
		this.exportConditions = export.conditions();
		this.exportRowCount = export.rowCount();
	}
}
