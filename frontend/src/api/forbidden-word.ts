import type { PageRequest, PageResponse } from "@/types/api"
import type {
  ForbiddenWord,
  ForbiddenWordBulkRequest,
  ForbiddenWordBulkResult,
  ForbiddenWordQuery,
  ForbiddenWordSaveRequest,
} from "@/types/forbidden-word"
import { http } from "./client"

// 금칙어 관리 (moa, specs/025-forbidden-words, 권한 FORBIDDEN_WORD_MANAGE). api.v1.forbiddenWordAdmin으로 부른다
// 목록은 늘 바꾼 시각 최신순이다 (정렬을 받지 않는다)
const BASE = "/api/v1/admin/forbidden-words"

export const forbiddenWordAdminApi = {
  getPage: (params?: ForbiddenWordQuery & PageRequest) =>
    http.get<PageResponse<ForbiddenWord>>(BASE, { params }).then((res) => res.data),
  create: (data: ForbiddenWordSaveRequest) => http.post<ForbiddenWord>(BASE, data).then((res) => res.data),
  modify: (id: number, data: ForbiddenWordSaveRequest) =>
    http.put<ForbiddenWord>(`${BASE}/${id}`, data).then((res) => res.data),
  remove: (id: number) => http.delete<void>(`${BASE}/${id}`).then(() => undefined),
  bulkCreate: (data: ForbiddenWordBulkRequest) =>
    http.post<ForbiddenWordBulkResult>(`${BASE}/bulk`, data).then((res) => res.data),
  // 로그인한 관리자만 받을 수 있어 링크로 열지 않고 API로 받아 파일로 저장한다 (contracts/screens.md)
  download: (params?: ForbiddenWordQuery) =>
    http.get<Blob>(`${BASE}/download`, { params, responseType: "blob" }).then((res) => res.data),
}
