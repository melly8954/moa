import type { TokenResponse } from "@/types/api"
import type {
  EmailCodeRequest,
  EmailCodeRequested,
  EmailCodeVerifyRequest,
  EmailCredentialsRequest,
  EmailSignUpRequest,
  EmailSignupAvailability,
  PasswordResetRequest,
  PasswordResetVerified,
  SignUpEmailVerified,
} from "@/types/email-auth"
import { http } from "./client"

// moa: 이메일 가입 (specs/019-basic-signup contracts/auth-api.md). api.v1.emailSignup으로 부른다. 모두 로그인 없이 부른다
//   availability: 이 환경에서 이메일 가입을 쓸 수 있는지
//   requestCode·verifyCode: 이메일 인증. 맞으면 email_signup 쿠키가 붙는다
//   signUp: 계정 만들기 (email_signup 쿠키 필요). 응답은 로그인과 같다
//   addCredentials: 소셜 계정에 아이디·비밀번호 더하기 (코드 확인의 next가 ADD_CREDENTIALS일 때)
//   discardTicket: 더하기를 그만둘 때 가입 인증 쿠키를 지운다
export const emailSignupApi = {
  availability: () =>
    http.get<EmailSignupAvailability>("/api/v1/auth/sign-up/availability", { skipAuth: true }).then((res) => res.data),
  requestCode: (data: EmailCodeRequest) =>
    http.post<EmailCodeRequested>("/api/v1/auth/sign-up/email-codes", data, { skipAuth: true }).then((res) => res.data),
  verifyCode: (data: EmailCodeVerifyRequest) =>
    http
      .post<SignUpEmailVerified>("/api/v1/auth/sign-up/email-codes/verify", data, { skipAuth: true })
      .then((res) => res.data),
  signUp: (data: EmailSignUpRequest) =>
    http.post<TokenResponse>("/api/v1/auth/sign-up", data, { skipAuth: true }).then((res) => res.data),
  // moa: 소셜 계정에 아이디·비밀번호 더하기 (email_signup 쿠키 필요, FR-025). 응답은 로그인과 같다
  addCredentials: (data: EmailCredentialsRequest) =>
    http.post<TokenResponse>("/api/v1/auth/sign-up/credentials", data, { skipAuth: true }).then((res) => res.data),
  // moa 2026-12-05: "내 계정이 아니에요" — email_signup 쿠키만 지운다. 계정은 바꾸지 않는다
  discardTicket: () => http.delete<void>("/api/v1/auth/sign-up/ticket", { skipAuth: true }).then(() => undefined),
}

// moa: 비밀번호 재설정 (specs/019-basic-signup). api.v1.passwordReset으로 부른다
//   requestCode: 계정이 있든 없든 같은 응답이다
//   verifyCode: 맞으면 아이디와 password_reset 쿠키를 받는다
//   reset: 새 비밀번호 (password_reset 쿠키 필요)
export const passwordResetApi = {
  requestCode: (data: EmailCodeRequest) =>
    http
      .post<EmailCodeRequested>("/api/v1/auth/password-reset/email-codes", data, { skipAuth: true })
      .then((res) => res.data),
  verifyCode: (data: EmailCodeVerifyRequest) =>
    http
      .post<PasswordResetVerified>("/api/v1/auth/password-reset/email-codes/verify", data, { skipAuth: true })
      .then((res) => res.data),
  reset: (data: PasswordResetRequest) =>
    http.post<void>("/api/v1/auth/password-reset", data, { skipAuth: true }).then(() => undefined),
}
