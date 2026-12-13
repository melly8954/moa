// moa: 가입 1단계에서 인증한 이메일을 2단계 화면에 넘긴다 (specs/019-basic-signup contracts/screens.md)
// 주소에 이메일을 넣지 않으려고(주소 기록에 남지 않게) 이 탭의 sessionStorage에 둔다. 가입을 마치면 지운다
// 가입 권한은 서버의 email_signup 쿠키가 정한다. 여기 값은 화면에 보이기만 한다
const KEY = "moa.signUp.email"
// moa 2026-12-04: 소셜 계정에 아이디·비밀번호를 더할 때 보일 그 계정의 닉네임·태그·제공자 (FR-025)
const TARGET_KEY = "moa.signUp.credentialTarget"

export type CredentialTarget = {
  nickname: string
  nicknameTag?: string | null
  providers: ("GOOGLE" | "NAVER" | "DISCORD")[]
  // moa 2026-12-12: 다음에 닉네임을 바꿀 수 있는 시각(009 변경 간격). 있으면 "새로 정하기"를 끈다 (US5-AC12)
  nicknameChangeableAt?: string | null
}

export const signUpEmail = {
  save(email: string) {
    sessionStorage.setItem(KEY, email)
  },
  read(): string | undefined {
    if (typeof window === "undefined") return undefined
    return sessionStorage.getItem(KEY) ?? undefined
  },
  saveTarget(target: CredentialTarget) {
    sessionStorage.setItem(TARGET_KEY, JSON.stringify(target))
  },
  // 읽을 수 없거나 모양이 다르면 없음으로 본다 (그러면 1단계부터)
  readTarget(): CredentialTarget | undefined {
    if (typeof window === "undefined") return undefined
    const raw = sessionStorage.getItem(TARGET_KEY)
    if (!raw) return undefined
    try {
      const parsed = JSON.parse(raw) as CredentialTarget
      return typeof parsed.nickname === "string" && Array.isArray(parsed.providers) ? parsed : undefined
    } catch {
      return undefined
    }
  },
  clear() {
    sessionStorage.removeItem(KEY)
    sessionStorage.removeItem(TARGET_KEY)
  },
}
