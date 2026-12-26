import type { GrantBlock } from "./role"
import type { SuspensionRef } from "./suspension"
import type { Role } from "./user"

// 사용자 관리 API의 응답·요청·조건 (백엔드 user-admin 헬퍼: UserAdminResponse, UserCreateResponse 등)

// moa: 소셜 로그인 제공자 (백엔드 SocialProvider, specs/010-social-login). 디스코드는 백엔드에 더할 때 함께 더한다
export type SocialProvider = "GOOGLE" | "NAVER"

export type AdminUser = {
  id: number
  loginId: string
  name: string
  role: Role
  locked: boolean
  lockedAt?: string | null
  // 임시 비밀번호를 받아 아직 바꾸지 않았다
  passwordChangeRequired: boolean
  // false면 비밀번호로 로그인하지 않는 계정(소셜). 비밀번호 초기화를 할 수 없다
  hasPassword: boolean
  createdAt: string
  // moa: 받은 역할 (specs/002-admin-users FR-006). 목록·하나 조회에서만 온다. 회원은 비어 있다
  accessRoles: { id: number; name: string }[]
  // moa: 최고 관리자 역할을 가졌나 (2026-11-21)
  superAdmin: boolean
  // moa: 내가 이 계정을 다룰 수 없는 이유. 다룰 수 있으면 null (research R10)
  protection?: GrantBlock | null
  // moa: 연결된 소셜 제공자 (specs/002-admin-users FR-004, research R17). 목록·하나 조회에서만 온다. 없으면 빈 목록
  socialProviders: SocialProvider[]
  // moa 018: 관리자가 지운 계정 (specs/018-member-withdrawal FR-023·FR-026). 지우지 않았으면 없다
  deletedAt?: string | null
  deletedReason?: string | null
  // 완전 삭제 예정 시각 (지운 때 + 30일)
  purgeAt?: string | null
  // 관리자가 복구할 수 있는지 (회원, 지운 지 30일 안)
  restorable: boolean
  // 알림 메일을 보낼 곳. 하나 조회에서만 온다 (주소 원문은 없다, FR-024)
  noticeChannel?: NoticeChannel | null
  // moa 021: 지금 걸린 정지(종류·끝 시각, 영구면 endsAt null). 정지 중이 아니면 null. 목록·하나 조회에서만 온다
  suspension?: SuspensionRef | null
  // moa 018 US6: 파기 예정 계정의 상태·요청 시각(탈퇴한 때, 없으면 지운 때)·탈퇴한 때. 탈퇴도 삭제도 아니면 null
  pendingStatus?: PurgePendingStatus | null
  requestedAt?: string | null
  withdrawnAt?: string | null
}

// moa 018 US6: 탈퇴 예정, 삭제 예정, 삭제됨 · 파기 안 함(지운 관리자 계정)
export type PurgePendingStatus = "WITHDRAWAL" | "DELETION" | "DELETED_NOT_PURGED"

// moa 018: 관리자 삭제·복구 알림 메일을 보낼 곳
export type NoticeChannel = "MEMBER_EMAIL" | "SOCIAL_EMAIL" | "NONE"

// 모두 선택. locked는 "true"·"false". moa 018: deleted가 "true"면 관리자가 지운 계정(파기 전)만
// moa 021: suspended가 "true"면 지금 정지 중인 계정만
// moa 018 US6: deleted가 "true"면 파기 예정 계정(탈퇴 예정·관리자가 지움). pending은 "WITHDRAWAL"·"DELETION"
export type AdminUserQuery = {
  keyword?: string
  role?: string
  locked?: string
  deleted?: string
  suspended?: string
  pending?: string
}

export type AdminUserCreateRequest = { loginId: string; name: string; role: Role }
// 임시 비밀번호는 이 응답에서만 보인다
export type AdminUserCreateResponse = { user: AdminUser; temporaryPassword: string }
export type TemporaryPassword = { temporaryPassword: string }
