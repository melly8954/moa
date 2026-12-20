package com.moa.api.dto.actionhistory;

import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.user.SuspensionDto;
import com.moa.api.dto.user.SuspensionPeriod;
import com.moa.api.dto.user.SuspensionType;

/**
 * 작업 이력의 세부 (specs/023-admin-action-history FR-005, data-model "작업 종류별로 채우는 칸"). 쓰지 않는 칸은 null이다.
 * 개인정보가 없다.
 */
public record AdminActionDetails(@Nullable SuspensionType suspensionType, @Nullable SuspensionPeriod suspensionPeriod,
	@Nullable LocalDateTime suspensionEndsAt, @Nullable SuspensionType previousSuspensionType,
	@Nullable SuspensionPeriod previousSuspensionPeriod, @Nullable RestoreLock restoreLock) {

	public static final AdminActionDetails NONE = new AdminActionDetails(null, null, null, null, null, null);

	/** 정지: 종류·기간·끝 시각 */
	public static AdminActionDetails suspended(SuspensionDto suspension) {
		return new AdminActionDetails(suspension.type(), suspension.period(), suspension.endsAt(), null, null, null);
	}

	/** 정지 변경: 새 정지와 바뀌기 전 종류·기간 */
	public static AdminActionDetails changed(SuspensionDto suspension, SuspensionDto previous) {
		return new AdminActionDetails(suspension.type(), suspension.period(), suspension.endsAt(), previous.type(),
			previous.period(), null);
	}

	/** 정지 해제: 푼 정지의 종류·기간 (끝 시각은 비운다) */
	public static AdminActionDetails released(SuspensionDto released) {
		return new AdminActionDetails(released.type(), released.period(), null, null, null, null);
	}

	/** 복구: 잠금 처리 */
	public static AdminActionDetails restored(RestoreLock restoreLock) {
		return new AdminActionDetails(null, null, null, null, null, restoreLock);
	}
}
