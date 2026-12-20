// 관리자 작업 이력 API의 응답·조건 (moa, specs/023-admin-action-history contracts. 백엔드 AdminActionHistoryListResponse)

export type AdminActionType =
  "SUSPEND" | "SUSPENSION_CHANGE" | "SUSPENSION_RELEASE" | "ADMIN_DELETE" | "RESTORE" | "LOCK" | "UNLOCK"

export type ActionSuspensionType = "READ_ONLY" | "ACCESS_BLOCKED"
export type ActionSuspensionPeriod = "DAYS_1" | "DAYS_3" | "DAYS_7" | "DAYS_30" | "PERMANENT"
// NONE(잠금 없음), UNLOCKED(잠금도 함께 풂), KEPT(잠금은 그대로 둠)
export type RestoreLock = "NONE" | "UNLOCKED" | "KEPT"

// 계정 파기로 지운 값은 null이다
export type AdminActionHistory = {
  id: number
  createdAt: string
  actionType: AdminActionType
  actor: { userId: number; loginId: string | null }
  target: { userId: number; loginId: string | null; nickname: string | null; nicknameTag: string | null }
  reason: string | null
  // 작업 종류마다 쓰는 칸이 다르다. 쓰지 않는 칸은 null
  details: {
    suspensionType: ActionSuspensionType | null
    suspensionPeriod: ActionSuspensionPeriod | null
    suspensionEndsAt: string | null
    previousSuspensionType: ActionSuspensionType | null
    previousSuspensionPeriod: ActionSuspensionPeriod | null
    restoreLock: RestoreLock | null
  }
}

// 모두 선택. from·to는 YYYY-MM-DD (양 끝 포함). 아이디는 작업 때 값과 정확히 같은 것을 찾는다
export type AdminActionHistoryQuery = {
  from?: string
  to?: string
  actionType?: string
  actorLoginId?: string
  targetLoginId?: string
  targetUserId?: string
}
