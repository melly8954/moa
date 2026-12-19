import type { Schema } from "./openapi"
import type { WithNull } from "./with-null"

// moa 010 US5: 내 소셜 연결 (specs/010-social-login contracts "GET /api/v1/users/me/social-accounts"). npm run gen:api의 생성 타입을 쓴다

// 계정 칸에 늘 보이는 제공자. 디스코드는 백엔드에 아직 없어 화면에서 더한다
export type SocialAccountProvider = Schema<"Account">["provider"] | "DISCORD"

// hasPassword가 거짓이고 연결이 하나뿐이면 해제할 수 없다 (유일한 로그인 수단, US5-AC6)
export type SocialAccounts = WithNull<Schema<"SocialAccountsResponse">>

export type SocialConnectStart = Schema<"SocialConnectStartResponse">
