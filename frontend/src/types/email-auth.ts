// moa: 이메일 가입·비밀번호 재설정 API의 요청·응답 (specs/019-basic-signup contracts/auth-api.md)
// 타입은 npm run gen:api 뒤 생성 타입으로 바꾼다 (tasks T056)
import type { TermsType } from "@/types/oauth"

// GET /api/v1/auth/sign-up/availability. 메일이 꺼진 환경이면 false
export type EmailSignupAvailability = {
  emailSignupEnabled: boolean
}

// POST .../email-codes. 이메일이 새 것이든 이미 쓰이든 같은 응답이다
export type EmailCodeRequest = {
  email: string
}

export type EmailCodeRequested = {
  expiresInSeconds: number
  resendAfterSeconds: number
}

// POST .../email-codes/verify
export type EmailCodeVerifyRequest = {
  email: string
  code: string
}

// POST /api/v1/auth/sign-up/email-codes/verify. email_signup 쿠키가 붙는다
// next: ACCOUNT면 새 가입, ADD_CREDENTIALS면 그 소셜 계정에 아이디·비밀번호 더하기 (FR-025, 2026-12-04)
export type SignUpEmailVerified = {
  email: string
  next: "ACCOUNT" | "ADD_CREDENTIALS"
  nickname?: string | null
  nicknameTag?: string | null
  providers: ("GOOGLE" | "DISCORD")[]
}

// POST /api/v1/auth/sign-up/credentials. 응답은 로그인과 같다 (TokenResponse)
export type EmailCredentialsRequest = {
  loginId: string
  password: string
}

// POST /api/v1/auth/sign-up. 응답은 로그인과 같다 (TokenResponse)
export type EmailSignUpRequest = {
  loginId: string
  password: string
  nickname: string
  agreements: { type: TermsType; version: string }[]
}

// POST /api/v1/auth/password-reset/email-codes/verify. password_reset 쿠키가 붙는다
export type PasswordResetVerified = {
  loginId: string
}

// POST /api/v1/auth/password-reset
export type PasswordResetRequest = {
  newPassword: string
}
