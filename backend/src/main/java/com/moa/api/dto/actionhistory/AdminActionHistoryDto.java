package com.moa.api.dto.actionhistory;

import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.entity.actionhistory.AdminActionHistory;

/**
 * 작업 이력 한 건 (specs/023-admin-action-history contracts). 계정 파기로 지운 값은 null이다.
 * 아이디·닉네임·사유는 개인정보라 toString에 넣지 않는다.
 */
public record AdminActionHistoryDto(Long id, LocalDateTime createdAt, AdminActionType actionType, Long actorUserId,
	@Nullable String actorLoginId, @Nullable Long targetUserId, @Nullable String targetLoginId,
	@Nullable String targetNickname,
	@Nullable String targetNicknameTag, @Nullable String reason, AdminActionDetails details,
	ForbiddenWordDetails forbiddenWord, HistoryExportDetails historyExport) {

	public static AdminActionHistoryDto from(AdminActionHistory history) {
		return new AdminActionHistoryDto(history.getId(), history.getCreatedAt(), history.getActionType(),
			history.getActorUserId(), history.getActorLoginId(), history.getTargetUserId(), history.getTargetLoginId(),
			history.getTargetNickname(), history.getTargetNicknameTag(), history.getReason(),
			new AdminActionDetails(history.getSuspensionType(), history.getSuspensionPeriod(),
				history.getSuspensionEndsAt(), history.getPreviousSuspensionType(),
				history.getPreviousSuspensionPeriod(), history.getRestoreLock()),
			new ForbiddenWordDetails(history.getForbiddenWord(), history.getForbiddenWordType(),
				history.getForbiddenWordAction(), history.getPreviousForbiddenWord(),
				history.getPreviousForbiddenWordType(), history.getPreviousForbiddenWordAction(),
				history.getBulkCreatedCount(), history.getBulkSkippedCount()),
			new HistoryExportDetails(history.getExportHistory(), history.getExportFormat(),
				history.getExportConditions(), history.getExportRowCount()));
	}

	@Override
	public String toString() {
		return "AdminActionHistoryDto[id=" + id + ", actionType=" + actionType + ", actorUserId=" + actorUserId
			+ ", targetUserId=" + targetUserId + "]";
	}
}
