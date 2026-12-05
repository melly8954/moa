import type { TokenResponse } from "@/types/api"
import type {
  CurrentTerms,
  OAuthProviders,
  OAuthSignUpRequest,
  SocialLinkPending,
  SocialLinkRequest,
} from "@/types/oauth"
import { http } from "./client"

// moa: 소셜 로그인 (specs/010-social-login). api.v1.oauth로 부른다. 모두 로그인 없이 부른다
//   providers: 로그인 화면에 보일 제공자 단추
//   signUp: 닉네임·약관 동의로 가입 (가입 대기 쿠키 oauth_signup이 붙는다). 응답은 로그인과 같다
//   authorizePath: 인가 시작 주소. 브라우저 이동(window.location)으로 연다
//   linkPending·link·discardLink(취소: 연동 대기 쿠키만 지움): 로그인 연동 (연동 대기 쿠키 oauth_link가 붙는다, FR-016). link 응답은 로그인과 같다
export const oauthApi = {
  providers: () => http.get<OAuthProviders>("/api/v1/auth/oauth/providers", { skipAuth: true }).then((res) => res.data),
  signUp: (data: OAuthSignUpRequest) =>
    http.post<TokenResponse>("/api/v1/auth/oauth/sign-up", data, { skipAuth: true }).then((res) => res.data),
  linkPending: () => http.get<SocialLinkPending>("/api/v1/auth/oauth/link", { skipAuth: true }).then((res) => res.data),
  link: (data: SocialLinkRequest) =>
    http.post<TokenResponse>("/api/v1/auth/oauth/link", data, { skipAuth: true }).then((res) => res.data),
  discardLink: () => http.delete<void>("/api/v1/auth/oauth/link", { skipAuth: true }).then(() => undefined),
  authorizePath: (provider: string, next?: string) =>
    `/api/v1/auth/oauth/${encodeURIComponent(provider)}/authorize` + (next ? `?next=${encodeURIComponent(next)}` : ""),
}

// moa: 현재 약관 버전 (specs/010-social-login FR-013). api.v1.terms로 부른다
export const termsApi = {
  current: () => http.get<CurrentTerms>("/api/v1/terms", { skipAuth: true }).then((res) => res.data),
}
