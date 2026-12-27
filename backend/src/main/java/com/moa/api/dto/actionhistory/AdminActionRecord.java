package com.moa.api.dto.actionhistory;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordBulkResult;
import com.moa.api.dto.forbiddenword.ForbiddenWordDto;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;
import com.moa.api.dto.forbiddenword.ForbiddenWordUpdate;
import com.moa.api.dto.user.AccountSnapshot;
import com.moa.api.dto.user.SuspensionDto;

/**
 * 작업 이력 한 건의 입력 (specs/023-admin-action-history FR-005). 작업 종류별 생성 메서드로만 만들어 칸 규칙을 지킨다.
 * 사유·아이디는 개인정보라 toString에 넣지 않는다.
 */
public record AdminActionRecord(AdminActionType type, AccountSnapshot actor, @Nullable AccountSnapshot target,
	@Nullable String reason, AdminActionDetails details, ForbiddenWordDetails forbiddenWord,
	HistoryExportDetails historyExport) {

	/** 이력 내려받기가 아닌 작업 (moa 026 칸은 비운다) */
	public AdminActionRecord(AdminActionType type, AccountSnapshot actor, @Nullable AccountSnapshot target,
		@Nullable String reason, AdminActionDetails details, ForbiddenWordDetails forbiddenWord) {
		this(type, actor, target, reason, details, forbiddenWord, HistoryExportDetails.NONE);
	}

	public static AdminActionRecord suspend(AccountSnapshot actor, AccountSnapshot target, SuspensionDto suspension) {
		return new AdminActionRecord(AdminActionType.SUSPEND, actor, target, suspension.reason(),
			AdminActionDetails.suspended(suspension), ForbiddenWordDetails.NONE);
	}

	public static AdminActionRecord changeSuspension(AccountSnapshot actor, AccountSnapshot target,
		SuspensionDto suspension, SuspensionDto previous) {
		return new AdminActionRecord(AdminActionType.SUSPENSION_CHANGE, actor, target, suspension.reason(),
			AdminActionDetails.changed(suspension, previous), ForbiddenWordDetails.NONE);
	}

	public static AdminActionRecord releaseSuspension(AccountSnapshot actor, AccountSnapshot target,
		SuspensionDto released) {
		return new AdminActionRecord(AdminActionType.SUSPENSION_RELEASE, actor, target, null,
			AdminActionDetails.released(released), ForbiddenWordDetails.NONE);
	}

	public static AdminActionRecord adminDelete(AccountSnapshot actor, AccountSnapshot target, String reason) {
		return new AdminActionRecord(AdminActionType.ADMIN_DELETE, actor, target, reason, AdminActionDetails.NONE,
			ForbiddenWordDetails.NONE);
	}

	public static AdminActionRecord restore(AccountSnapshot actor, AccountSnapshot target, RestoreLock restoreLock) {
		return new AdminActionRecord(AdminActionType.RESTORE, actor, target, null,
			AdminActionDetails.restored(restoreLock), ForbiddenWordDetails.NONE);
	}

	public static AdminActionRecord lock(AccountSnapshot actor, AccountSnapshot target) {
		return new AdminActionRecord(AdminActionType.LOCK, actor, target, null, AdminActionDetails.NONE,
			ForbiddenWordDetails.NONE);
	}

	public static AdminActionRecord unlock(AccountSnapshot actor, AccountSnapshot target) {
		return new AdminActionRecord(AdminActionType.UNLOCK, actor, target, null, AdminActionDetails.NONE,
			ForbiddenWordDetails.NONE);
	}

	/** 로그인 실패 잠금 풀기 (specs/019-basic-signup FR-026). 사유·세부 없음 */
	public static AdminActionRecord loginFailureUnlock(AccountSnapshot actor, AccountSnapshot target) {
		return new AdminActionRecord(AdminActionType.LOGIN_FAILURE_UNLOCK, actor, target, null,
			AdminActionDetails.NONE, ForbiddenWordDetails.NONE);
	}

	/** 회원이 스스로 탈퇴 신청 (specs/018-member-withdrawal FR-033). 작업자·대상 모두 회원 본인, 사유·세부 없음 */
	public static AdminActionRecord withdrawalRequest(AccountSnapshot self) {
		return new AdminActionRecord(AdminActionType.WITHDRAWAL_REQUEST, self, self, null, AdminActionDetails.NONE,
			ForbiddenWordDetails.NONE);
	}

	/** 회원이 다시 로그인해 탈퇴를 취소 (018 FR-033). 작업자·대상 모두 회원 본인, 잠금 처리 없음 */
	public static AdminActionRecord selfWithdrawalCancel(AccountSnapshot self) {
		return new AdminActionRecord(AdminActionType.WITHDRAWAL_CANCEL, self, self, null, AdminActionDetails.NONE,
			ForbiddenWordDetails.NONE);
	}

	/** 관리자가 탈퇴 예정 회원을 복구 (018 FR-032). 잠금 처리는 복구와 같다 */
	public static AdminActionRecord adminWithdrawalCancel(AccountSnapshot actor, AccountSnapshot target,
		RestoreLock restoreLock) {
		return new AdminActionRecord(AdminActionType.WITHDRAWAL_CANCEL, actor, target, null,
			AdminActionDetails.restored(restoreLock), ForbiddenWordDetails.NONE);
	}

	/** 금칙어 추가 (specs/025-forbidden-words FR-014). 대상 계정·사유 없음 */
	public static AdminActionRecord forbiddenWordCreate(AccountSnapshot actor, ForbiddenWordDto word) {
		return new AdminActionRecord(AdminActionType.FORBIDDEN_WORD_CREATE, actor, null, null, AdminActionDetails.NONE,
			ForbiddenWordDetails.of(word));
	}

	/** 금칙어 수정 (025 FR-014). 바뀐 것이 있을 때만 부른다 */
	public static AdminActionRecord forbiddenWordUpdate(AccountSnapshot actor, ForbiddenWordUpdate update) {
		return new AdminActionRecord(AdminActionType.FORBIDDEN_WORD_UPDATE, actor, null, null, AdminActionDetails.NONE,
			ForbiddenWordDetails.changed(update.after(), update.before()));
	}

	/** 금칙어 삭제 (025 FR-014) */
	public static AdminActionRecord forbiddenWordDelete(AccountSnapshot actor, ForbiddenWordDto word) {
		return new AdminActionRecord(AdminActionType.FORBIDDEN_WORD_DELETE, actor, null, null, AdminActionDetails.NONE,
			ForbiddenWordDetails.of(word));
	}

	/** 금칙어 일괄 등록 (025 FR-014, US7-AC2). 하나도 등록하지 않았어도 남긴다 */
	public static AdminActionRecord forbiddenWordBulkCreate(AccountSnapshot actor, ForbiddenWordType type,
		@Nullable ForbiddenWordAction action, ForbiddenWordBulkResult result) {
		return new AdminActionRecord(AdminActionType.FORBIDDEN_WORD_BULK_CREATE, actor, null, null,
			AdminActionDetails.NONE,
			ForbiddenWordDetails.bulk(type, action, result.createdCount(), result.skippedCount()));
	}

	/** 이력 내려받기 (specs/026-history-export FR-009). 대상 계정·사유 없음. 0줄이어도 남긴다 */
	public static AdminActionRecord historyExport(AccountSnapshot actor, HistoryExportDetails historyExport) {
		return new AdminActionRecord(AdminActionType.HISTORY_EXPORT, actor, null, null, AdminActionDetails.NONE,
			ForbiddenWordDetails.NONE, historyExport);
	}

	@Override
	public String toString() {
		return "AdminActionRecord[type=" + type + ", actorId=" + actor.userId() + ", targetId="
			+ (target == null ? null : target.userId())
			+ "]";
	}
}
