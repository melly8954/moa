// moa: 소셜 로그인·약관 API의 응답 (specs/010-social-login contracts/auth-oauth.md). npm run gen:api의 생성 타입을 쓴다
import type { Schema } from "@/types/openapi"
import type { WithNull } from "@/types/with-null"

// GET /api/v1/auth/oauth/providers. 설정된 제공자의 경로 값 (예: "google")
export type OAuthProviders = Schema<"OAuthProvidersResponse">

// 화면이 아는 약관 종류. 생성 타입(Item·Agreement)은 type이 문자열이라 화면에서 좁힌다
export type TermsType = "SERVICE" | "PRIVACY"

// GET /api/v1/terms. 가입 때 동의받을 현재 약관
export type CurrentTerms = {
  terms: (Omit<Schema<"Item">, "type"> & { type: TermsType })[]
}

// POST /api/v1/auth/oauth/sign-up. 응답은 로그인과 같다 (TokenResponse)
export type OAuthSignUpRequest = Schema<"OAuthSignUpRequest">

// moa: 로그인 연동 (specs/010-social-login FR-016, contracts "GET/POST /api/v1/auth/oauth/link"). 이메일은 싣지 않는다
// moa 022: 본인 확인 방법(method)과 코드 연동 대상의 닉네임·태그 (specs/022-naver-login contracts "GET /link")
//   loginId는 비밀번호 연동만, nickname·tag는 코드 연동만. 쓰지 않는 칸은 null
export type SocialLinkPending = WithNull<Schema<"SocialLinkPendingResponse">>
export type SocialLinkMethod = SocialLinkPending["method"]
export type SocialLinkRequest = Schema<"SocialLinkRequest">

// moa 022: 네이버 처음 로그인의 이메일 확인 (specs/022-naver-login contracts "email-code")
//   next: 같은 네이버 계정으로 코드를 이미 맞혔으면 SIGN_UP(닉네임 화면으로)
export type SocialEmailVerified = Schema<"SocialEmailVerifiedResponse">
export type SocialEmailNext = SocialEmailVerified["next"]
export type SocialEmailPending = WithNull<Schema<"SocialEmailPendingResponse">>
