import type { PageRequest, PageResponse } from "@/types/api"
import type {
  AdminSuspendRequest,
  AdminSuspendResponse,
  AdminSuspension,
  AdminSuspensionHistory,
} from "@/types/suspension"
import { http } from "./client"

// moa 021: 회원 정지 (사용자 관리, 권한 USER_MANAGE, specs/021-member-suspension contracts "관리자"). api.v1.adminSuspension으로 부른다
//   suspend: 이미 정지 중이면 바꾼다. V001(칸 type·period·reason), R001 없는 회원, B001 회원이 아니거나 탈퇴·삭제·시스템 계정
//   release: 정지 중이 아니면 B001
const base = (id: number) => `/api/v1/admin/users/${id}`

export const adminSuspensionApi = {
  current: (id: number) =>
    http
      .get<AdminSuspension | "">(`${base(id)}/suspension`)
      .then((res) => (res.status === 204 ? null : res.data || null)),
  suspend: (id: number, body: AdminSuspendRequest) =>
    http.post<AdminSuspendResponse>(`${base(id)}/suspension`, body).then((res) => res.data),
  release: (id: number) => http.delete<void>(`${base(id)}/suspension`).then(() => undefined),
  history: (id: number, params?: PageRequest) =>
    http.get<PageResponse<AdminSuspensionHistory>>(`${base(id)}/suspensions`, { params }).then((res) => res.data),
}
