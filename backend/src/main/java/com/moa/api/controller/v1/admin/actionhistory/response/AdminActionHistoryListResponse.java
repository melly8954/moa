package com.moa.api.controller.v1.admin.actionhistory.response;

import java.time.OffsetDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.actionhistory.AdminActionDetails;
import com.moa.api.dto.actionhistory.AdminActionHistoryDto;
import com.moa.api.dto.actionhistory.AdminActionType;
import com.moa.api.dto.actionhistory.ForbiddenWordDetails;
import com.moa.api.dto.actionhistory.RestoreLock;
import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;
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
	@Schema(description = "대상 계정. 대상 계정이 없는 작업(금칙어)은 null") @Nullable Target target,
	@Schema(description = "사유. 사유 없는 작업이거나 계정 파기로 지웠으면 null") @Nullable String reason,
	@Schema(description = "세부. 작업 종류마다 쓰는 칸이 다르다") Details details,
	@Schema(
		description = "금칙어 세부 (specs/025). 다른 작업이면 null") @Nullable ForbiddenWord forbiddenWord) {

	public static AdminActionHistoryListResponse from(AdminActionHistoryDto dto) {
		AdminActionDetails details = dto.details();
		return new AdminActionHistoryListResponse(dto.id(), ApiTimes.of(dto.createdAt()), dto.actionType(),
			new Actor(dto.actorUserId(), dto.actorLoginId()),
			dto.targetUserId() == null ? null
				: new Target(dto.targetUserId(), dto.targetLoginId(), dto.targetNickname(), dto.targetNicknameTag()),
			dto.reason(),
			new Details(details.suspensionType(), details.suspensionPeriod(),
				ApiTimes.of(details.suspensionEndsAt()), details.previousSuspensionType(),
				details.previousSuspensionPeriod(), details.restoreLock()),
			ForbiddenWord.from(dto.forbiddenWord()));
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

	@Schema(description = "금칙어 세부")
	public record ForbiddenWord(
		@Schema(description = "키워드 (추가·수정은 바뀐 뒤, 삭제는 지운 것. 일괄 등록은 null)") @Nullable String keyword,
		@Schema(description = "종류") ForbiddenWordType type,
		@Schema(description = "처리 방식 (예외 단어는 null)") @Nullable ForbiddenWordAction action,
		@Schema(description = "바뀌기 전 키워드 (수정)") @Nullable String previousKeyword,
		@Schema(description = "바뀌기 전 종류 (수정)") @Nullable ForbiddenWordType previousType,
		@Schema(description = "바뀌기 전 처리 방식 (수정)") @Nullable ForbiddenWordAction previousAction,
		@Schema(description = "등록한 수 (일괄 등록)") @Nullable Integer bulkCreatedCount,
		@Schema(description = "건너뛴 수 (일괄 등록)") @Nullable Integer bulkSkippedCount) {

		static @Nullable ForbiddenWord from(ForbiddenWordDetails details) {
			if (details.type() == null) {
				return null;
			}
			return new ForbiddenWord(details.keyword(), details.type(), details.action(), details.previousKeyword(),
				details.previousType(), details.previousAction(), details.bulkCreatedCount(),
				details.bulkSkippedCount());
		}
	}
}
