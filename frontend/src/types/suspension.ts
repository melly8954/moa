// moa 021: 회원 정지 API의 응답·요청 (specs/021-member-suspension contracts/suspension-api.md)
//   생성 타입(npm run gen:api)은 local 백엔드가 떠 있어야 만들어져, 계약대로 손으로 적는다

export type SuspensionType = "READ_ONLY" | "ACCESS_BLOCKED"
export type SuspensionPeriod = "DAYS_1" | "DAYS_3" | "DAYS_7" | "DAYS_30" | "PERMANENT"
// RELEASED 관리자 해제, REPLACED 새 정지로 바뀜, EXPIRED 기간 끝남(서버가 읽을 때 정한다)
export type SuspensionEndType = "RELEASED" | "REPLACED" | "EXPIRED"

export const SUSPENSION_TYPES = ["READ_ONLY", "ACCESS_BLOCKED"] as const satisfies readonly SuspensionType[]
export const SUSPENSION_PERIODS = [
  "DAYS_1",
  "DAYS_3",
  "DAYS_7",
  "DAYS_30",
  "PERMANENT",
] as const satisfies readonly SuspensionPeriod[]

// GET /api/v1/users/me/suspension (정지 중이 아니면 204 → null). endsAt이 null이면 영구
export type MySuspension = {
  type: SuspensionType
  endsAt: string | null
  reason: string
  supportEmail: string | null
}

// 사용자 관리 목록·하나 조회 행의 지금 정지 (AdminUser.suspension)
export type SuspensionRef = { type: SuspensionType; endsAt?: string | null }

// GET /api/v1/admin/users/{id}/suspension
export type AdminSuspension = {
  type: SuspensionType
  period: SuspensionPeriod
  startedAt: string
  endsAt?: string | null
  reason: string
}

export type AdminSuspendRequest = { type: SuspensionType; period: SuspensionPeriod; reason: string }

// POST /api/v1/admin/users/{id}/suspension
export type AdminSuspendResponse = {
  suspension: AdminSuspension
  noticeChannel: "MEMBER_EMAIL" | "SOCIAL_EMAIL" | "NONE"
}

type AdminRef = { id: number; name?: string | null }

// GET /api/v1/admin/users/{id}/suspensions. end가 null이면 지금 걸린 정지
export type AdminSuspensionHistory = {
  id: number
  type: SuspensionType
  period: SuspensionPeriod
  startedAt: string
  endsAt?: string | null
  reason: string
  suspendedBy: AdminRef
  end?: { type: SuspensionEndType; at?: string | null; by?: AdminRef | null } | null
}
