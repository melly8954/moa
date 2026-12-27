package com.moa.api.controller.v1.admin.actionhistory.response;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.actionhistory.AdminActionDetails;
import com.moa.api.dto.actionhistory.AdminActionHistoryDto;
import com.moa.api.dto.actionhistory.AdminActionType;
import com.moa.api.dto.actionhistory.ForbiddenWordDetails;
import com.moa.api.dto.actionhistory.HistoryExportDetails;
import com.moa.api.dto.actionhistory.RestoreLock;
import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;
import com.moa.api.dto.historyexport.ExportConditions;
import com.moa.api.dto.historyexport.ExportFormat;
import com.moa.api.dto.historyexport.ExportHistory;
import com.moa.api.dto.user.SuspensionPeriod;
import com.moa.api.dto.user.SuspensionType;
import com.moa.common.purgelog.PurgeTarget;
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
		description = "금칙어 세부 (specs/025). 다른 작업이면 null") @Nullable ForbiddenWord forbiddenWord,
	@Schema(description = "이력 내려받기 세부 (specs/026). 다른 작업이면 null") @Nullable HistoryExport historyExport) {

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
			ForbiddenWord.from(dto.forbiddenWord()), HistoryExport.from(dto.historyExport()));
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

	@Schema(description = "이력 내려받기 세부")
	public record HistoryExport(
		@Schema(description = "내려받은 이력") ExportHistory history,
		@Schema(description = "형식") ExportFormat format,
		@Schema(description = "내려받을 때의 검색 조건. 쓰지 않은 조건은 null") Conditions conditions,
		@Schema(description = "파일에 쓴 줄 수 (0 포함)") int rowCount) {

		static @Nullable HistoryExport from(HistoryExportDetails details) {
			if (details.history() == null || details.format() == null) {
				return null;
			}
			ExportConditions saved = details.conditions() == null ? ExportConditions.purgeLog(null, null, null)
				: ExportConditions.fromJson(details.conditions());
			return new HistoryExport(details.history(), details.format(),
				new Conditions(saved.from(), saved.to(), saved.actionType(), saved.actorLoginId(),
					saved.targetLoginId(), saved.targetUserId(),
					saved.success(), saved.loginId(), saved.userId(), saved.target()),
				details.rowCount() == null ? 0 : details.rowCount());
		}
	}

	/** 키는 각 목록 API의 쿼리 이름과 같다. 계정 파기로 바꾼 아이디는 "(파기된 계정)"이다. 아이디는 개인정보라 toString에 넣지 않는다 */
	@Schema(description = "내려받을 때의 검색 조건")
	public record Conditions(
		@Schema(description = "시작일") @Nullable LocalDate from,
		@Schema(description = "종료일") @Nullable LocalDate to,
		@Schema(description = "작업 종류 (작업 이력)") @Nullable AdminActionType actionType,
		@Schema(description = "작업자 아이디 (작업 이력)") @Nullable String actorLoginId,
		@Schema(description = "대상 아이디 (작업 이력)") @Nullable String targetLoginId,
		@Schema(description = "대상 계정 ID (작업 이력)") @Nullable Long targetUserId,
		@Schema(description = "결과. true 성공, false 실패 (접속 이력)") @Nullable Boolean success,
		@Schema(description = "아이디 (접속 이력)") @Nullable String loginId,
		@Schema(description = "사용자 ID (접속 이력)") @Nullable Long userId,
		@Schema(description = "대상 종류 (파기 이력)") @Nullable PurgeTarget target) {

		@Override
		public String toString() {
			return "Conditions[from=" + from + ", to=" + to + ", actionType=" + actionType + ", targetUserId="
				+ targetUserId + ", success=" + success + ", userId=" + userId + ", target=" + target + "]";
		}
	}
}
