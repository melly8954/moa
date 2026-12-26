import type {
  Shortform,
  ShortformLikeResult,
  ShortformQuality,
  ShortformQuery,
  ShortformSaveRequest,
  ShortformSlice,
  ShortformUploadRequest,
} from "@/types/shortform"
import { http } from "./client"

// 숏폼 (specs/015-game-shortform contracts/shortform-api.md)
//   api.v1.shortform: 홈 세로 피드·탐색·뷰어·내 숏폼·올리기·좋아요·조회
const base = "/api/v1/shortforms"
// 큰 영상을 올리므로 기본 제한 시간(15초) 대신 10분 (research R5)
const UPLOAD_TIMEOUT = 10 * 60_000

export const shortformApi = {
  // 공개 숏폼 목록. 로그인 없이도 연다. 토큰이 있으면 실어 liked를 받는다
  list: (params?: ShortformQuery) => http.get<ShortformSlice>(base, { params }).then((res) => res.data),
  // 내 숏폼. 처리 중·실패도 나온다
  mine: (params?: { cursor?: string; size?: number }) =>
    http.get<ShortformSlice>(`${base}/me`, { params }).then((res) => res.data),
  get: (id: number) => http.get<Shortform>(`${base}/${id}`).then((res) => res.data),
  // onProgress: 보낸 비율(0~1)
  upload: (
    { file, gameCode, positionCode, description }: ShortformUploadRequest,
    onProgress?: (ratio: number) => void,
  ) => {
    const form = new FormData()
    form.append("file", file)
    form.append("gameCode", gameCode)
    if (positionCode) form.append("positionCode", positionCode)
    form.append("description", description)
    return http
      .post<Shortform>(base, form, {
        timeout: UPLOAD_TIMEOUT,
        onUploadProgress: (event) => {
          if (event.total) onProgress?.(event.loaded / event.total)
        },
      })
      .then((res) => res.data)
  },
  modify: (id: number, data: ShortformSaveRequest) =>
    http.put<Shortform>(`${base}/${id}`, data).then((res) => res.data),
  remove: (id: number) => http.delete<void>(`${base}/${id}`).then(() => undefined),
  like: (id: number) => http.put<ShortformLikeResult>(`${base}/${id}/like`).then((res) => res.data),
  unlike: (id: number) => http.delete<ShortformLikeResult>(`${base}/${id}/like`).then((res) => res.data),
  // 2초 넘게 재생한 뒤 한 번. 로그인하지 않았으면 브라우저 값을 싣는다 (FR-012)
  view: (id: number, viewerKey?: string) =>
    http
      .post<void>(`${base}/${id}/views`, undefined, {
        headers: viewerKey ? { "X-Viewer-Key": viewerKey } : undefined,
      })
      .then(() => undefined),
}

// 영상과 썸네일은 video·img 태그가 바로 부른다 (로그인 없이 열리는 주소)
export const shortformVideoUrl = (id: number, quality: ShortformQuality) => `${base}/${id}/video?quality=${quality}`
export const shortformThumbnailUrl = (id: number) => `${base}/${id}/thumbnail`
