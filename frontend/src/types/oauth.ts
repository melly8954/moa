// moa: 소셜 로그인·약관 API의 응답 (specs/010-social-login contracts/auth-oauth.md)
// 타입은 npm run gen:api 뒤 생성 타입으로 바꾼다 (tasks T052)
import type { Schema } from "@/types/openapi"

// GET /api/v1/auth/oauth/providers. 설정된 제공자의 경로 값 (예: "google")
export type OAuthProviders = {
  providers: string[]
}

export type TermsType = "SERVICE" | "PRIVACY"

// GET /api/v1/terms. 가입 때 동의받을 현재 약관
export type CurrentTerms = {
  terms: { type: TermsType; version: string; required: boolean }[]
}

// POST /api/v1/auth/oauth/sign-up. 응답은 로그인과 같다 (TokenResponse)
export type OAuthSignUpRequest = {
  nickname: string
  agreements: { type: TermsType; version: string }[]
}

// moa: 로그인 연동 (specs/010-social-login FR-016, contracts "GET/POST /api/v1/auth/oauth/link"). 이메일은 싣지 않는다
// 생성 타입(npm run gen:api)을 쓴다 (019 tasks T056)
export type SocialLinkPending = Schema<"SocialLinkPendingResponse">
export type SocialLinkRequest = Schema<"SocialLinkRequest">
