import type { Schema } from "./openapi"
import type { WithNull } from "./with-null"

// moa 019 US7: 사용자 관리의 로그인 실패 잠금 상태 (specs/019-basic-signup FR-026, contracts/auth-api.md). npm run gen:api의 생성 타입
// lockedUntil: 잠겼으면 풀리는 시각(시간대 포함), 잠기지 않았으면(기록 없음·안 잠김·시각 지남) null
export type LoginFailureStatus = WithNull<Schema<"LoginFailureResponse">>
