package com.moa.api.dto.actionhistory;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.user.AccountSnapshot;
import com.moa.api.dto.user.SuspensionDto;

/**
 * 작업 이력 한 건의 입력 (specs/023-admin-action-history FR-005). 작업 종류별 생성 메서드로만 만들어 칸 규칙을 지킨다.
 * 사유·아이디는 개인정보라 toString에 넣지 않는다.
 */
public record AdminActionRecord(AdminActionType type, AccountSnapshot actor, AccountSnapshot target,
	@Nullable String reason, AdminActionDetails details) {

	public static AdminActionRecord suspend(AccountSnapshot actor, AccountSnapshot target, SuspensionDto suspension) {
		return new AdminActionRecord(AdminActionType.SUSPEND, actor, target, suspension.reason(),
			AdminActionDetails.suspended(suspension));
	}

	public static AdminActionRecord changeSuspension(AccountSnapshot actor, AccountSnapshot target,
		SuspensionDto suspension, SuspensionDto previous) {
		return new AdminActionRecord(AdminActionType.SUSPENSION_CHANGE, actor, target, suspension.reason(),
			AdminActionDetails.changed(suspension, previous));
	}

	public static AdminActionRecord releaseSuspension(AccountSnapshot actor, AccountSnapshot target,
		SuspensionDto released) {
		return new AdminActionRecord(AdminActionType.SUSPENSION_RELEASE, actor, target, null,
			AdminActionDetails.released(released));
	}

	public static AdminActionRecord adminDelete(AccountSnapshot actor, AccountSnapshot target, String reason) {
		return new AdminActionRecord(AdminActionType.ADMIN_DELETE, actor, target, reason, AdminActionDetails.NONE);
	}

	public static AdminActionRecord restore(AccountSnapshot actor, AccountSnapshot target, RestoreLock restoreLock) {
		return new AdminActionRecord(AdminActionType.RESTORE, actor, target, null,
			AdminActionDetails.restored(restoreLock));
	}

	public static AdminActionRecord lock(AccountSnapshot actor, AccountSnapshot target) {
		return new AdminActionRecord(AdminActionType.LOCK, actor, target, null, AdminActionDetails.NONE);
	}

	public static AdminActionRecord unlock(AccountSnapshot actor, AccountSnapshot target) {
		return new AdminActionRecord(AdminActionType.UNLOCK, actor, target, null, AdminActionDetails.NONE);
	}

	/** 로그인 실패 잠금 풀기 (specs/019-basic-signup FR-026). 사유·세부 없음 */
	public static AdminActionRecord loginFailureUnlock(AccountSnapshot actor, AccountSnapshot target) {
		return new AdminActionRecord(AdminActionType.LOGIN_FAILURE_UNLOCK, actor, target, null,
			AdminActionDetails.NONE);
	}

	/** 회원이 스스로 탈퇴 신청 (specs/018-member-withdrawal FR-033). 작업자·대상 모두 회원 본인, 사유·세부 없음 */
	public static AdminActionRecord withdrawalRequest(AccountSnapshot self) {
		return new AdminActionRecord(AdminActionType.WITHDRAWAL_REQUEST, self, self, null, AdminActionDetails.NONE);
	}

	/** 회원이 다시 로그인해 탈퇴를 취소 (018 FR-033). 작업자·대상 모두 회원 본인, 잠금 처리 없음 */
	public static AdminActionRecord selfWithdrawalCancel(AccountSnapshot self) {
		return new AdminActionRecord(AdminActionType.WITHDRAWAL_CANCEL, self, self, null, AdminActionDetails.NONE);
	}

	/** 관리자가 탈퇴 예정 회원을 복구 (018 FR-032). 잠금 처리는 복구와 같다 */
	public static AdminActionRecord adminWithdrawalCancel(AccountSnapshot actor, AccountSnapshot target,
		RestoreLock restoreLock) {
		return new AdminActionRecord(AdminActionType.WITHDRAWAL_CANCEL, actor, target, null,
			AdminActionDetails.restored(restoreLock));
	}

	@Override
	public String toString() {
		return "AdminActionRecord[type=" + type + ", actorId=" + actor.userId() + ", targetId=" + target.userId()
			+ "]";
	}
}
