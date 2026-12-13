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
// moa 022: 본인 확인 방법(method)과 코드 연동 대상의 닉네임·태그가 더해졌다 (specs/022-naver-login contracts "GET /link")
//   npm run gen:api를 다시 돌리면 생성 타입(Schema<"SocialLinkPendingResponse">)으로 되돌린다
export type SocialLinkMethod = "PASSWORD" | "CODE"
export type SocialLinkPending = {
  provider: Schema<"SocialLinkPendingResponse">["provider"] | "NAVER"
  method: SocialLinkMethod
  // 비밀번호 연동만. 코드 연동은 null
  loginId?: string | null
  // 코드 연동만
  nickname?: string | null
  tag?: string | null
}
export type SocialLinkRequest = Schema<"SocialLinkRequest">

// moa 022: 네이버 처음 로그인의 이메일 확인 (specs/022-naver-login contracts "email-code"). 손으로 쓴 타입
//   next: 같은 네이버 계정으로 코드를 이미 맞혔으면 SIGN_UP(닉네임 화면으로)
export type SocialEmailNext = "SIGN_UP" | "LINK"
export type SocialEmailPending = {
  email: string
  provider: string
  next: SocialEmailNext | null
}
export type SocialEmailVerified = { next: SocialEmailNext }
