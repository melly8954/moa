import type { SocialAccounts, SocialConnectStart } from "@/types/social-accounts"
import { http } from "./client"

// moa 010 US5: 마이페이지 계정 관리 탭의 소셜 연결·해제 (specs/010-social-login FR-006, 결정 D9). api.v1.socialAccounts로 부른다
//   start: 로그인한 POST로 시작해 이동할 주소를 받는다 (GET으로 시작하지 않는다)
//   complete: 제공자에서 돌아온 뒤 로그인한 POST로 마친다. 시작한 회원과 같아야 연결된다
const base = "/api/v1/users/me/social-accounts"

export const socialAccountsApi = {
  list: () => http.get<SocialAccounts>(base).then((res) => res.data),
  start: (provider: string) => http.post<SocialConnectStart>(`${base}/${provider}/link`).then((res) => res.data),
  complete: (provider: string) => http.post<SocialAccounts>(`${base}/${provider}/complete`).then((res) => res.data),
  disconnect: (provider: string) => http.delete<void>(`${base}/${provider}`).then(() => undefined),
}
