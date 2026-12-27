import type { PageResponse } from "@/types/api"
import type { MemberSearchItem } from "@/types/member"
import { http } from "./client"

// 회원 찾기 (specs/008-party FR-033). 파티·길드 초대 창이 쓴다. 고르기 목록이라 검색과 서버 페이징
export const memberApi = {
  search: (params: { nickname: string; page?: number; size?: number }) =>
    http.get<PageResponse<MemberSearchItem>>("/api/v1/members/search", { params }).then((res) => res.data),
}
