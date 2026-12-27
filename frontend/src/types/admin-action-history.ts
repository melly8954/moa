import type { Schema } from "./openapi"
import type { WithNull } from "./with-null"

// 관리자 작업 이력 API의 응답·조건 (moa, specs/023-admin-action-history contracts). npm run gen:api의 생성 타입을 쓴다

// 계정 파기로 지운 값은 null이다. 작업 종류마다 쓰는 details 칸이 다르고, 쓰지 않는 칸은 null
export type AdminActionHistory = WithNull<Schema<"AdminActionHistoryListResponse">>

export type AdminActionType = AdminActionHistory["actionType"]

type Details = AdminActionHistory["details"]
export type ActionSuspensionType = NonNullable<Details["suspensionType"]>
export type ActionSuspensionPeriod = NonNullable<Details["suspensionPeriod"]>
// NONE(잠금 없음), UNLOCKED(잠금도 함께 풂), KEPT(잠금은 그대로 둠)
export type RestoreLock = NonNullable<Details["restoreLock"]>

// moa 026: 이력 내려받기 세부 (내려받기가 아니면 null). conditions의 쓰지 않은 키는 null
export type HistoryExportDetail = NonNullable<AdminActionHistory["historyExport"]>

// 화면 검색 조건 (주소의 값을 그대로 보낸다. 생성 타입 AdminActionHistorySearchRequest는 targetUserId가 숫자)
// 모두 선택. from·to는 YYYY-MM-DD (양 끝 포함). 아이디는 작업 때 값과 정확히 같은 것을 찾는다
export type AdminActionHistoryQuery = {
  from?: string
  to?: string
  actionType?: string
  actorLoginId?: string
  targetLoginId?: string
  targetUserId?: string
}
