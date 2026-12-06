import { expect, test } from "@playwright/test"
import { beforeSignIn, E2E_ME, signedIn, signedOut, USER_MENUS } from "./support/api"
import { expectNoHorizontalOverflow, expectNoSeriousA11yViolations } from "./support/layout"
import { mockLegal } from "./support/legal"

// moa: 소셜 로그인 핵심 흐름 (specs/010-social-login US1, tasks T062. 원칙 II "e2e는 핵심 흐름만")
// 백엔드 없이 돈다: 인가 시작(authorize)은 제공자·콜백을 거쳐 닉네임 화면으로 오는 302로 흉내 내고,
// 약관·가입 API는 정해 둔 값을 돌려준다. 이용약관 전문은 공개 문서 API에서 받는다 (specs/012-terms-privacy FR-010)

test("US1-AC1 Google로 계속하기 → 닉네임·약관 → 첫 화면", async ({ page }) => {
  await signedIn(page)
  // 아직 가입 전이라 세션 표시가 없어 `/`가 랜딩을 그린다 (020 FR-025)
  await beforeSignIn(page)
  await page.route("**/api/v1/auth/oauth/providers", (route) => route.fulfill({ json: { providers: ["google"] } }))
  await page.route("**/api/v1/auth/oauth/google/authorize**", (route) =>
    route.fulfill({ status: 302, headers: { location: "/sign-up/nickname" } }),
  )
  await page.route("**/api/v1/terms", (route) =>
    route.fulfill({
      json: {
        terms: [
          { type: "SERVICE", version: "draft", required: true },
          { type: "PRIVACY", version: "draft", required: true },
        ],
      },
    }),
  )
  await mockLegal(page)
  let signUpBody: unknown
  await page.route("**/api/v1/auth/oauth/sign-up", (route) => {
    signUpBody = route.request().postDataJSON()
    return route.fulfill({ json: { accessToken: "e2e-token", tokenType: "Bearer", expiresIn: 900 } })
  })

  // moa 020(FR-025): 로그인 화면을 랜딩(/)으로 합쳤다
  await page.goto("/")
  await page.getByRole("button", { name: "Google로 계속하기" }).click()
  await expect(page).toHaveURL(/\/sign-up\/nickname$/)

  const submit = page.getByRole("button", { name: "가입하기" })
  // 약관을 받아 체크박스가 켜질 때까지 기다린다 (화면이 하이드레이션되기 전에 입력하면 값이 지워진다)
  await expect(page.getByRole("checkbox", { name: "(필수) 이용약관 동의" })).toBeEnabled()
  await page.getByLabel("닉네임").fill("모아킴")
  await page.getByRole("checkbox", { name: "(필수) 이용약관 동의" }).click()
  await expect(submit).toBeDisabled()
  await page.getByRole("checkbox", { name: "(필수) 개인정보 수집·이용 동의" }).click()
  await submit.click()

  await expect(page).toHaveURL(/\/$/)
  expect(signUpBody).toEqual({
    nickname: "모아킴",
    agreements: [
      { type: "SERVICE", version: "draft" },
      { type: "PRIVACY", version: "draft" },
    ],
  })
})

test("US1-AC7 약관 칸에 전문이 바로 보이고, 더보기·처리방침 보기는 새 탭에서 연다 (012 US2-AC4)", async ({ page }) => {
  await signedOut(page)
  await page.route("**/api/v1/terms", (route) =>
    route.fulfill({
      json: {
        terms: [
          { type: "SERVICE", version: "draft", required: true },
          { type: "PRIVACY", version: "draft", required: true },
        ],
      },
    }),
  )
  await mockLegal(page)
  await page.goto("/sign-up/nickname")

  const service = page.getByRole("region", { name: "(필수) 이용약관 동의" })
  await expect(service).toContainText("terms draft 본문입니다.")
  await expect(page.getByRole("region", { name: "(필수) 개인정보 수집·이용 동의" })).toContainText("수집 항목")
  await expect(page.getByRole("button", { name: "전문 보기" })).toHaveCount(0)

  for (const name of ["더보기", "개인정보처리방침 보기"]) {
    await expect(page.getByRole("link", { name })).toHaveAttribute("target", "_blank")
  }
  // moa 020(FR-024, 2026-12-06): 푸터 줄은 랜딩과 설정에만 있어 가입 화면에는 없다
  await expect(page.getByRole("navigation", { name: "약관과 방침" })).toHaveCount(0)
  const opened = page.waitForEvent("popup")
  await page.getByRole("link", { name: "더보기" }).click()
  await expect(await opened).toHaveURL(/\/terms$/)
})

// moa 2026-12-04: 로그인 연동 화면 (specs/010-social-login US6, tasks T075). 연결 규칙은 SocialLinkAcceptanceTest가 본다
test("US6-AC1 연동 화면에 아이디·비밀번호 칸이 보이고 가로로 넘치지 않으며 접근성 위반이 없다", async ({ page }) => {
  await signedOut(page)
  await page.route("**/api/v1/auth/oauth/link", (route) =>
    route.fulfill({ json: { provider: "GOOGLE", loginId: "kim_user_long_name20" } }),
  )

  await page.goto("/sign-in/link")

  await expect(page.getByRole("heading", { name: "이 이메일로 가입된 계정이 있어요" })).toBeVisible()
  await expect(page.getByLabel("아이디")).toHaveValue("kim_user_long_name20")
  await expect(page.getByLabel("비밀번호")).toBeVisible()
  await expectNoHorizontalOverflow(page)
  await expectNoSeriousA11yViolations(page)
})

test("US6-AC2 연동 화면에서 비밀번호를 맞히면 첫 화면에서 연동 토스트가 보인다", async ({ page }) => {
  await signedOut(page)
  await page.route("**/api/v1/auth/oauth/link", (route) =>
    route.request().method() === "POST"
      ? route.fulfill({ json: { accessToken: "e2e-token", tokenType: "Bearer", expiresIn: 900 } })
      : route.fulfill({ json: { provider: "GOOGLE", loginId: "kim_user" } }),
  )
  await page.route("**/api/v1/menus/me", (route) => route.fulfill({ json: [] }))
  await page.route("**/api/v1/menus/user", (route) => route.fulfill({ json: USER_MENUS }))
  await page.route("**/api/v1/users/me", (route) => route.fulfill({ json: E2E_ME }))
  await page.route("**/api/v1/users/me/permissions", (route) => route.fulfill({ json: { permissions: [] } }))

  await page.goto("/sign-in/link")
  await expect(page.getByText(/이 이메일로 가입한 moa 계정\(kim_user\)이 있어요/)).toBeVisible()
  await page.getByLabel("비밀번호").fill("moa12345")
  await page.getByRole("button", { name: "연동하고 로그인" }).click()

  await expect(page).toHaveURL(/\/$/)
  await expect(page.getByText("구글 계정과 연동됐어요. 이제 두 방법으로 로그인할 수 있어요")).toBeVisible()
})
