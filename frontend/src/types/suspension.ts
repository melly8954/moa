import type { Schema } from "./openapi"
import type { WithNull } from "./with-null"

// moa 021: 회원 정지 API의 응답·요청 (specs/021-member-suspension contracts/suspension-api.md). npm run gen:api의 생성 타입을 쓴다

export type SuspensionType = Schema<"UserSuspendRequest">["type"]
export type SuspensionPeriod = Schema<"UserSuspendRequest">["period"]
// RELEASED 관리자 해제, REPLACED 새 정지로 바뀜, EXPIRED 기간 끝남(서버가 읽을 때 정한다)
export type SuspensionEndType = Schema<"End">["type"]

// 정지 창의 고르는 차례
export const SUSPENSION_TYPES = ["READ_ONLY", "ACCESS_BLOCKED"] as const satisfies readonly SuspensionType[]
export const SUSPENSION_PERIODS = [
  "DAYS_1",
  "DAYS_3",
  "DAYS_7",
  "DAYS_30",
  "PERMANENT",
] as const satisfies readonly SuspensionPeriod[]

// GET /api/v1/users/me/suspension (정지 중이 아니면 204 → null). endsAt이 null이면 영구
export type MySuspension = WithNull<Schema<"MySuspensionResponse">>

// 사용자 관리 목록·하나 조회 행의 지금 정지 (AdminUser.suspension)
export type SuspensionRef = WithNull<Schema<"SuspensionRef">>

// GET /api/v1/admin/users/{id}/suspension
export type AdminSuspension = WithNull<Schema<"UserSuspensionResponse">>

export type AdminSuspendRequest = Schema<"UserSuspendRequest">

// POST /api/v1/admin/users/{id}/suspension
export type AdminSuspendResponse = WithNull<Schema<"UserSuspendResponse">>

// GET /api/v1/admin/users/{id}/suspensions. end가 null이면 지금 걸린 정지
export type AdminSuspensionHistory = WithNull<Schema<"UserSuspensionHistoryResponse">>
