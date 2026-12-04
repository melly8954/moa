// moa: 가입 1단계에서 인증한 이메일을 2단계 화면에 넘긴다 (specs/019-basic-signup contracts/screens.md)
// 주소에 이메일을 넣지 않으려고(주소 기록에 남지 않게) 이 탭의 sessionStorage에 둔다. 가입을 마치면 지운다
// 가입 권한은 서버의 email_signup 쿠키가 정한다. 여기 값은 화면에 보이기만 한다
const KEY = "moa.signUp.email"

export const signUpEmail = {
  save(email: string) {
    sessionStorage.setItem(KEY, email)
  },
  read(): string | undefined {
    if (typeof window === "undefined") return undefined
    return sessionStorage.getItem(KEY) ?? undefined
  },
  clear() {
    sessionStorage.removeItem(KEY)
  },
}
