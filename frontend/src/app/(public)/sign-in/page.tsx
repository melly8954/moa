import { redirect } from "next/navigation"

// 로그인 화면은 랜딩(/)으로 합쳤다 (moa: specs/020-ui-foundation FR-025, 2026-12-06)
//   예전 주소로 오는 길(?next=, ?oauthError=, ?withdrawnUntil=, ?reset=done)이 끊기지 않게 같은 쿼리로 보낸다
//   찾기·연동·복구(/sign-in/find, /link, /recover)는 그대로 이 아래에 있다
export default async function SignInPage(props: PageProps<"/sign-in">) {
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(await props.searchParams)) {
    for (const item of Array.isArray(value) ? value : value === undefined ? [] : [value]) params.append(key, item)
  }
  const query = params.toString()
  redirect(query ? `/?${query}` : "/")
}
