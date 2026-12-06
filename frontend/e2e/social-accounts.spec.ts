import { expect, test } from "@playwright/test"
import { signedIn } from "./support/api"
import { expectNoHorizontalOverflow, expectNoSeriousA11yViolations } from "./support/layout"

// moa 010 US5: 설정 화면 계정 칸의 소셜 연결·해제 (020 FR-026, 2026-12-06에 마이페이지 계정 관리 탭에서 옮겼다)
// (specs/010-social-login US5, 결정 D1·D9, tasks T079. 원칙 II "핵심 흐름만")
// 백엔드 없이 돈다: 연결 시작 POST가 준 주소(authorize?mode=link)는 제공자·콜백을 거쳐 ?socialLink=confirm으로 돌아오는 302로 흉내 낸다
const LINKED = {
  accounts: [
    {
      provider: "GOOGLE",
      email: "a.very.long.social.email.address@example-domain.com",
      linkedAt: "2026-12-05T10:00:00+09:00",
    },
  ],
  hasPassword: true,
}

test("US5-AC1·AC5 설정의 계정 칸에서 구글을 연결하고 해제한다 (가로 넘침·접근성)", async ({ page }) => {
  await signedIn(page, { me: { name: "모아킴" } })
  let linked = false
  const calls: string[] = []
  await page.route("**/api/v1/auth/oauth/providers", (route) => route.fulfill({ json: { providers: ["google"] } }))
  await page.route("**/api/v1/users/me/social-accounts", (route) =>
    route.fulfill({ json: linked ? LINKED : { accounts: [], hasPassword: true } }),
  )
  await page.route("**/api/v1/users/me/social-accounts/google/link", (route) => {
    calls.push(`start:${route.request().method()}`)
    return route.fulfill({ json: { authorizeUrl: "/api/v1/auth/oauth/google/authorize?mode=link" } })
  })
  await page.route("**/api/v1/auth/oauth/google/authorize?mode=link", (route) =>
    route.fulfill({ status: 302, headers: { location: "/settings?socialLink=confirm&provider=google" } }),
  )
  await page.route("**/api/v1/users/me/social-accounts/google/complete", (route) => {
    calls.push(`complete:${route.request().method()}`)
    linked = true
    return route.fulfill({ json: LINKED })
  })
  await page.route("**/api/v1/users/me/social-accounts/google", (route) => {
    calls.push(`disconnect:${route.request().method()}`)
    linked = false
    return route.fulfill({ status: 204 })
  })

  await page.goto("/settings")
  const section = page.getByRole("region", { name: "계정", exact: true })
  await expect(section.getByText("연결 안 됨")).toBeVisible()
  await section.getByRole("button", { name: "구글 계정 연결", exact: true }).click()

  await expect(page).toHaveURL(/\/settings$/)
  await expect(page.getByText("소셜 계정을 연결했어요.")).toBeVisible()
  await expect(section.getByText(/a\.very\.long\.social\.email\.address@example-domain\.com로 연결됨/)).toBeVisible()
  await expectNoHorizontalOverflow(page)
  await expectNoSeriousA11yViolations(page)

  await section.getByRole("button", { name: "구글 계정 연결 해제" }).click()
  await page.getByRole("alertdialog").getByRole("button", { name: "해제" }).click()
  await expect(page.getByText("연결을 해제했어요.")).toBeVisible()
  expect(calls).toEqual(["start:POST", "complete:POST", "disconnect:DELETE"])
})
