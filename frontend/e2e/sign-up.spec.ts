import { expect, type Page, test } from "@playwright/test"
import { E2E_ME, signedOut, USER_MENUS } from "./support/api"
import { expectNoHorizontalOverflow, expectNoSeriousA11yViolations } from "./support/layout"
import { mockLegal } from "./support/legal"
import { signOutFromShell } from "./support/shell"

// moa: 아이디·비밀번호 가입 핵심 흐름 (specs/019-basic-signup US1, tasks T058. 원칙 II "e2e는 핵심 흐름만")
// 백엔드 없이 돈다: 코드 메일은 보내지 않고 코드 확인 API가 정해 둔 값을 돌려준다(서버 규칙은 EmailSignupAcceptanceTest가 본다)

const TOKEN = { accessToken: "e2e-token", tokenType: "Bearer", expiresIn: 900 }
const EMAIL = "kim@example.com"

async function mockSignUpApis(page: Page) {
  await page.route("**/api/v1/auth/sign-up/availability", (route) =>
    route.fulfill({ json: { emailSignupEnabled: true } }),
  )
  await page.route("**/api/v1/auth/sign-up/email-codes", (route) =>
    route.fulfill({ status: 202, json: { expiresInSeconds: 600, resendAfterSeconds: 60 } }),
  )
  await page.route("**/api/v1/auth/sign-up/email-codes/verify", (route) =>
    route.fulfill({ json: { email: EMAIL, next: "ACCOUNT", nickname: null, nicknameTag: null, providers: [] } }),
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
}

// 가입·로그인 뒤 화면이 부르는 API. 재발급(refresh)은 건드리지 않는다: 가입 화면은 로그인하지 않은 상태여야 열린다
async function mockSignedInApis(page: Page) {
  await page.route("**/api/v1/menus/me", (route) => route.fulfill({ json: [] }))
  await page.route("**/api/v1/menus/user", (route) => route.fulfill({ json: USER_MENUS }))
  await page.route("**/api/v1/users/me", (route) =>
    route.fulfill({ json: { ...E2E_ME, loginId: "kim_user", name: "모아킴" } }),
  )
  await page.route("**/api/v1/users/me/permissions", (route) => route.fulfill({ json: { permissions: [] } }))
}

test("US1-AC1·AC4·AC5 랜딩 → 계정 만들기 → 이메일 코드 → 계정 정보 → 첫 화면 → 로그아웃 → 아이디·비밀번호 로그인 @wide", async ({
  page,
}) => {
  await signedOut(page)
  await mockSignUpApis(page)
  await mockSignedInApis(page)
  let signUpBody: unknown
  await page.route("**/api/v1/auth/sign-up", (route) => {
    signUpBody = route.request().postDataJSON()
    return route.fulfill({ status: 201, json: TOKEN })
  })
  await page.route("**/api/v1/auth/logout", (route) => route.fulfill({ status: 204 }))
  let loginBody: unknown
  await page.route("**/api/v1/auth/login", (route) => {
    loginBody = route.request().postDataJSON()
    return route.fulfill({ json: TOKEN })
  })

  // moa 020(FR-025): 로그인 화면을 랜딩(/)으로 합쳤다. 가입은 랜딩의 "계정 만들기"로 간다
  await page.goto("/")
  await page.getByRole("link", { name: "계정 만들기" }).click()
  await expect(page).toHaveURL(/\/sign-up$/)

  await page.getByLabel("이메일").fill(EMAIL)
  await page.getByRole("button", { name: "코드 받기" }).click()
  await page.getByLabel("인증 코드").pressSequentially("123456")
  await page.getByRole("button", { name: "확인" }).click()
  await expect(page).toHaveURL(/\/sign-up\/account$/)

  await expect(page.getByLabel("인증한 이메일")).toHaveValue(EMAIL)
  // 약관을 받아 체크박스가 켜질 때까지 기다린다 (하이드레이션 전에 입력하면 값이 지워진다)
  await expect(page.getByRole("checkbox", { name: "(필수) 이용약관 동의" })).toBeEnabled()
  await page.getByLabel("아이디").fill("kim_user")
  await page.getByLabel("비밀번호", { exact: true }).fill("moa12345")
  await page.getByLabel("비밀번호 확인").fill("moa12345")
  await page.getByLabel("닉네임").fill("모아킴")
  await page.getByRole("checkbox", { name: "(필수) 이용약관 동의" }).click()
  await page.getByRole("checkbox", { name: "(필수) 개인정보 수집·이용 동의" }).click()
  await page.getByRole("button", { name: "가입하기" }).click()

  await expect(page).toHaveURL(/\/$/)
  expect(signUpBody).toEqual({
    loginId: "kim_user",
    password: "moa12345",
    nickname: "모아킴",
    agreements: [
      { type: "SERVICE", version: "draft" },
      { type: "PRIVACY", version: "draft" },
    ],
  })

  // moa 020: 로그아웃은 설정 화면 계정 칸에 있다(2026-12-06). 로그아웃하면 랜딩으로 간다
  await signOutFromShell(page)
  await expect(page).toHaveURL(/\/$/)
  await expect(page.getByRole("link", { name: "계정 만들기" })).toBeVisible()

  await page.getByLabel("아이디").fill("kim_user")
  await page.getByLabel("비밀번호").fill("moa12345")
  await page.getByRole("button", { name: "로그인" }).click()
  // 로그아웃한 랜딩도 주소가 /라서 주소만으로는 로그인을 기다리지 못한다. 요청이 올 때까지 기다린다
  await expect.poll(() => loginBody).toEqual({ loginId: "kim_user", password: "moa12345" })
  await expect(page).toHaveURL(/\/$/)
})

test("US1-AC2 가입 화면과 계정 정보 화면이 가로로 넘치지 않고 접근성 위반이 없다", async ({ page }) => {
  await signedOut(page)
  await mockSignUpApis(page)

  await page.goto("/sign-up")
  await page.getByLabel("이메일").fill("a.very.long.email.address.for.layout@example-domain.com")
  await page.getByRole("button", { name: "코드 받기" }).click()
  await expect(page.getByLabel("인증 코드")).toBeVisible()
  await expectNoHorizontalOverflow(page)
  await expectNoSeriousA11yViolations(page)

  await page.getByLabel("인증 코드").pressSequentially("123456")
  await page.getByRole("button", { name: "확인" }).click()
  await expect(page).toHaveURL(/\/sign-up\/account$/)
  await expect(page.getByRole("checkbox", { name: "(필수) 이용약관 동의" })).toBeEnabled()
  await expectNoHorizontalOverflow(page)
  await expectNoSeriousA11yViolations(page)
})

// moa 2026-12-05: 소셜 회원 이메일로 가입하면 연동 안내가 보이고, 연동하면 첫 화면에 토스트가 보인다 (US5-AC7·AC8)
test("US5-AC7·AC8 소셜 회원 이메일이면 연동 안내 상자가 넘치지 않게 보이고, 연동하면 첫 화면에서 연동 토스트가 보인다", async ({
  page,
}) => {
  await signedOut(page)
  await mockSignUpApis(page)
  await mockSignedInApis(page)
  await page.route("**/api/v1/auth/sign-up/email-codes/verify", (route) =>
    route.fulfill({
      json: {
        email: EMAIL,
        next: "ADD_CREDENTIALS",
        nickname: "아주긴닉네임열두글자요",
        nicknameTag: "0421",
        providers: ["GOOGLE"],
      },
    }),
  )
  await page.route("**/api/v1/auth/sign-up/credentials", (route) => route.fulfill({ json: TOKEN }))

  await page.goto("/sign-up")
  await page.getByLabel("이메일").fill(EMAIL)
  await page.getByRole("button", { name: "코드 받기" }).click()
  await page.getByLabel("인증 코드").pressSequentially("123456")
  await page.getByRole("button", { name: "확인" }).click()
  await expect(page).toHaveURL(/\/sign-up\/add-credentials$/)
  await expect(page.getByText(/이 이메일로 구글로 가입한 계정이 이미 있어요/)).toBeVisible()
  await expectNoHorizontalOverflow(page)
  await expectNoSeriousA11yViolations(page)

  await page.getByLabel("아이디").fill("kim_user")
  await page.getByLabel("비밀번호", { exact: true }).fill("moa12345")
  await page.getByLabel("비밀번호 확인").fill("moa12345")
  await page.getByRole("button", { name: "이 계정에 연동하기" }).click()

  await expect(page).toHaveURL(/\/$/)
  await expect(page.getByText("구글 계정과 연동됐어요. 이제 두 방법으로 로그인할 수 있어요")).toBeVisible()
})
