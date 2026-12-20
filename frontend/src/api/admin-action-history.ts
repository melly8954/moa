import type { AdminActionHistory, AdminActionHistoryQuery } from "@/types/admin-action-history"
import type { PageRequest, PageResponse } from "@/types/api"
import { http } from "./client"

// 관리자 작업 이력 (moa, specs/023-admin-action-history, 권한 ADMIN_ACTION_HISTORY_READ). api.v1.adminActionHistory로 부른다
// 늘 최신순이다 (정렬을 받지 않는다). 보기만 한다
export const adminActionHistoryApi = {
  getPage: (params?: AdminActionHistoryQuery & PageRequest) =>
    http.get<PageResponse<AdminActionHistory>>("/api/v1/admin/action-histories", { params }).then((res) => res.data),
}
