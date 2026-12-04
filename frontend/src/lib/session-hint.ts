import type { Role } from "@/types/user"

// 세션 표시 쿠키 (moa: specs/020-ui-foundation research R3, data-model.md 2)
//   리프레시 토큰 쿠키는 경로가 /api/v1/auth라 화면 요청에 붙지 않는다. 그래서 `/`를 그리는 서버가 랜딩과 홈을 고를 수 있게
//   로그인했는지만 알리는 표시를 따로 둔다. 값은 member 또는 admin이다
//   화면 고르기 표시일 뿐 비밀값이 아니고, 권한 판단에 쓰지 않는다(권한은 액세스 토큰으로 API가 막는다, 원칙 VI)
//   쓰기: 내 정보를 읽을 때마다(로그인·재발급 뒤). 지우기: 로그아웃·재발급 실패
export const SESSION_HINT_COOKIE = "moa_session"
export type SessionHint = "member" | "admin"

// 리프레시 토큰 수명 기본값(jwt.refresh-token-ttl 14d)과 같다. 내 정보를 읽을 때마다 다시 늘린다
const MAX_AGE_SECONDS = 14 * 24 * 60 * 60

export function sessionHintOf(role: Role | undefined): SessionHint {
  return role === "ADMIN" ? "admin" : "member"
}

export function sessionHintCookie(hint: SessionHint, secure: boolean): string {
  return `${SESSION_HINT_COOKIE}=${hint}; Path=/; Max-Age=${MAX_AGE_SECONDS}; SameSite=Lax${secure ? "; Secure" : ""}`
}

export function writeSessionHint(role: Role | undefined) {
  if (typeof document === "undefined") return
  document.cookie = sessionHintCookie(sessionHintOf(role), window.location.protocol === "https:")
}

export function clearSessionHint() {
  if (typeof document === "undefined") return
  document.cookie = `${SESSION_HINT_COOKIE}=; Path=/; Max-Age=0; SameSite=Lax`
}

// 서버에서 읽는다 (next/headers의 cookies() 결과). 모르는 값은 없는 것으로 본다
export function readSessionHint(store: { get(name: string): { value: string } | undefined }): SessionHint | undefined {
  const value = store.get(SESSION_HINT_COOKIE)?.value
  return value === "member" || value === "admin" ? value : undefined
}
