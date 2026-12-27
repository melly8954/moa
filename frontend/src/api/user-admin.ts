import type { PageRequest, PageResponse } from "@/types/api"
import type { LoginFailureStatus } from "@/types/login-failure"
import type { Role } from "@/types/user"
import type {
  AdminUser,
  AdminUserCreateRequest,
  AdminUserCreateResponse,
  AdminUserQuery,
  TemporaryPassword,
} from "@/types/user-admin"
import { http } from "./client"

// 사용자 관리 (user-admin 헬퍼, 권한 USER_MANAGE). api.v1.userAdmin으로 부른다
//   늘 최신순이다. 지운 사용자와 시스템 계정은 목록에 없다 (moa 018: deleted="true"면 파기 예정 계정만, 요청 시각 최신순. pending으로 상태를 거른다)
const base = "/api/v1/admin/users"

export const userAdminApi = {
  getPage: (params?: AdminUserQuery & PageRequest) =>
    http.get<PageResponse<AdminUser>>(base, { params }).then((res) => res.data),
  get: (id: number) => http.get<AdminUser>(`${base}/${id}`).then((res) => res.data),
  create: (data: AdminUserCreateRequest) => http.post<AdminUserCreateResponse>(base, data).then((res) => res.data),
  rename: (id: number, name: string) => http.put<AdminUser>(`${base}/${id}`, { name }).then((res) => res.data),
  changeRole: (id: number, role: Role) => http.put<AdminUser>(`${base}/${id}/role`, { role }).then((res) => res.data),
  lock: (id: number) => http.put<void>(`${base}/${id}/lock`).then(() => undefined),
  unlock: (id: number) => http.delete<void>(`${base}/${id}/lock`).then(() => undefined),
  resetPassword: (id: number) => http.post<TemporaryPassword>(`${base}/${id}/password-reset`).then((res) => res.data),
  // moa 018: 지우기 사유 필수 (2~200자, specs/018-member-withdrawal FR-023). 저장된 뒤 회원에게 알림 메일
  remove: (id: number, reason: string) =>
    http.delete<void>(`${base}/${id}`, { data: { reason } }).then(() => undefined),
  // moa: 한꺼번에 지우기 (specs/002-admin-users FR-006). 하나라도 지울 수 없으면 아무것도 지우지 않는다. moa 018: 모두 같은 사유
  bulkDelete: (ids: number[], reason: string) =>
    http.post<void>(`${base}/bulk-delete`, { ids, reason }).then(() => undefined),
  // moa 018: 관리자가 지운 지 30일 안의 회원 복구 (FR-026). B401 복구할 수 없음, B508 같은 아이디의 계정이 있음
  // moa 2026-12-13: unlock을 주면 관리자 잠금도 같이 푼다 (018 US5-AC15). 없으면 본문 없이 예전과 같다
  restore: (id: number, unlock?: boolean) =>
    http
      .post<AdminUser>(`${base}/${id}/restore`, unlock === undefined ? undefined : { unlock })
      .then((res) => res.data),
  // moa 019 US7: 로그인 실패 잠금 상태와 풀기 (specs/019-basic-signup FR-026). 풀기: 잠기지 않음 B509, 최고 관리자 계정 B001
  loginFailure: (id: number) => http.get<LoginFailureStatus>(`${base}/${id}/login-failure`).then((res) => res.data),
  releaseLoginFailure: (id: number) => http.delete<void>(`${base}/${id}/login-failure`).then(() => undefined),
}
