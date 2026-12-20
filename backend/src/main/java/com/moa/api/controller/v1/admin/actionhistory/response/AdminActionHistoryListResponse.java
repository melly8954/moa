package com.moa.api.controller.v1.admin.actionhistory.response;

import java.time.OffsetDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.actionhistory.AdminActionDetails;
import com.moa.api.dto.actionhistory.AdminActionHistoryDto;
import com.moa.api.dto.actionhistory.AdminActionType;
import com.moa.api.dto.actionhistory.RestoreLock;
import com.moa.api.dto.user.SuspensionPeriod;
import com.moa.api.dto.user.SuspensionType;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 작업 이력 한 건 (specs/023-admin-action-history contracts). 계정 파기로 지운 값은 null이다.
 * 아이디·닉네임·사유는 개인정보라 toString에 넣지 않는다.
 */
@Schema(description = "작업 이력")
public record AdminActionHistoryListResponse(
	@Schema(description = "작업 이력 ID") Long id,
	@Schema(description = "작업 시각 (시간대 포함)") OffsetDateTime createdAt,
	@Schema(description = "작업 종류") AdminActionType actionType,
	@Schema(description = "작업자") Actor actor,
	@Schema(description = "대상 계정") Target target,
	@Schema(description = "사유. 사유 없는 작업이거나 계정 파기로 지웠으면 null") @Nullable String reason,
	@Schema(description = "세부. 작업 종류마다 쓰는 칸이 다르다") Details details) {

	public static AdminActionHistoryListResponse from(AdminActionHistoryDto dto) {
		AdminActionDetails details = dto.details();
		return new AdminActionHistoryListResponse(dto.id(), ApiTimes.of(dto.createdAt()), dto.actionType(),
			new Actor(dto.actorUserId(), dto.actorLoginId()),
			new Target(dto.targetUserId(), dto.targetLoginId(), dto.targetNickname(), dto.targetNicknameTag()),
			dto.reason(),
			new Details(details.suspensionType(), details.suspensionPeriod(),
				ApiTimes.of(details.suspensionEndsAt()), details.previousSuspensionType(),
				details.previousSuspensionPeriod(), details.restoreLock()));
	}

	@Override
	public String toString() {
		return "AdminActionHistoryListResponse[id=" + id + ", actionType=" + actionType + "]";
	}

	@Schema(description = "작업자")
	public record Actor(
		@Schema(description = "작업자 계정 ID") Long userId,
		@Schema(description = "작업 때 아이디. 계정 파기로 지웠으면 null") @Nullable String loginId) {

		@Override
		public String toString() {
			return "Actor[userId=" + userId + "]";
		}
	}

	@Schema(description = "대상 계정")
	public record Target(
		@Schema(description = "대상 계정 ID") Long userId,
		@Schema(description = "작업 때 아이디. 계정 파기로 지웠으면 null") @Nullable String loginId,
		@Schema(description = "작업 때 닉네임. 프로필이 없거나 계정 파기로 지웠으면 null") @Nullable String nickname,
		@Schema(description = "작업 때 닉네임 태그. 프로필이 없거나 계정 파기로 지웠으면 null") @Nullable String nicknameTag) {

		@Override
		public String toString() {
			return "Target[userId=" + userId + "]";
		}
	}

	@Schema(description = "세부")
	public record Details(
		@Schema(description = "정지 종류 (정지, 정지 변경, 정지 해제)") @Nullable SuspensionType suspensionType,
		@Schema(description = "정지 기간 (정지, 정지 변경, 정지 해제)") @Nullable SuspensionPeriod suspensionPeriod,
		@Schema(description = "정지 끝 시각 (정지, 정지 변경. 영구면 null)") @Nullable OffsetDateTime suspensionEndsAt,
		@Schema(description = "바뀌기 전 정지 종류 (정지 변경)") @Nullable SuspensionType previousSuspensionType,
		@Schema(description = "바뀌기 전 정지 기간 (정지 변경)") @Nullable SuspensionPeriod previousSuspensionPeriod,
		@Schema(description = "복구 때 잠금 처리 (복구)") @Nullable RestoreLock restoreLock) {
	}
}
