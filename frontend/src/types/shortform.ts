// 숏폼 (specs/015-game-shortform contracts/shortform-api.md)

// 처리 중·실패는 올린 사람에게만 보인다
export type ShortformStatus = "PROCESSING" | "READY" | "FAILED"
// 탐색 탭. 최신은 홈 세로 피드와 같은 순서다
export type ShortformTab = "LATEST" | "POPULAR"
export type ShortformQuality = "sd" | "hd"

export type ShortformUploader = {
  userId: number
  // 탈퇴했으면 "탈퇴한 회원"
  displayName: string
  avatarKey: string
}

export type Shortform = {
  id: number
  uploader: ShortformUploader
  gameCode: string
  positionCode: string | null
  description: string
  status: ShortformStatus
  // 원본 크기 (회전 반영). 9:16이 아니면 뷰어가 흐린 배경을 깐다
  width: number
  height: number
  durationMs: number
  hasAudio: boolean
  hasHd: boolean
  likeCount: number
  viewCount: number
  liked: boolean
  mine: boolean
  createdAt: string
}

export type ShortformSlice = {
  items: Shortform[]
  // 더 없으면 null
  nextCursor: string | null
}

export type ShortformQuery = {
  tab?: ShortformTab
  gameCode?: string
  positionCode?: string
  cursor?: string
  size?: number
}

export type ShortformSaveRequest = {
  gameCode: string
  positionCode?: string | null
  description: string
}

export type ShortformUploadRequest = ShortformSaveRequest & { file: File }

export type ShortformLikeResult = { liked: boolean; likeCount: number }
