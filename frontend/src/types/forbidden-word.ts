import type { Schema } from "./openapi"
import type { WithNull } from "./with-null"

// 금칙어 관리 API의 응답·요청 (moa, specs/025-forbidden-words contracts/forbidden-words-api.md). npm run gen:api의 생성 타입을 쓴다

// 예외 단어는 action이 null이다
export type ForbiddenWord = WithNull<Schema<"ForbiddenWordResponse">>
export type ForbiddenWordType = ForbiddenWord["type"]
export type ForbiddenWordAction = NonNullable<ForbiddenWord["action"]>

export type ForbiddenWordSaveRequest = WithNull<Schema<"ForbiddenWordSaveRequest">>
export type ForbiddenWordBulkRequest = WithNull<Schema<"ForbiddenWordBulkRequest">>
export type ForbiddenWordBulkResult = Schema<"ForbiddenWordBulkResponse">

// 화면 검색 조건 (주소의 값을 그대로 보낸다). 모두 선택
export type ForbiddenWordQuery = {
  keyword?: string
  type?: string
  action?: string
}
