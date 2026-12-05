import { expect, test, type Page } from "@playwright/test"
import { signedIn, signedOut } from "./support/api"

// moa: 마이페이지 핵심 흐름 (specs/009-mypage US1-AC2·US2-AC1, tasks T053. 원칙 II "e2e는 핵심 흐름만")
// 백엔드 없이 돈다: 프로필·닉네임·공통코드 API는 정해 둔 값을 돌려준다
const PROFILE = {
  nickname: "모아킴",
  nicknameTag: "0421",
  avatar: "default",
  bio: null,
  birthYear: null,
  age: null,
  gender: null,
  ageGenderPublic: false,
  discordTag: null,
  discordVisibility: "PRIVATE",
  playTimes: [],
  nicknameChangeableAt: null,
}

async function mypageApis(page: Page, nickname: () => string) {
  await page.route("**/api/v1/users/me/profile", (route) =>
    route.fulfill({ json: { ...PROFILE, nickname: nickname() } }),
  )
  await page.route("**/api/v1/codes/PLAY_TIME**", (route) =>
    route.fulfill({ json: [{ code: "DAWN", name: "새벽", sortOrder: 0 }] }),
  )
}

test("US1-AC2 로그인하지 않고 마이페이지 주소로 들어가면 로그인 화면으로 가고, 로그인하면 마이페이지로 돌아온다", async ({
  page,
}) => {
  await signedOut(page)
  await page.goto("/account/profile")
  await expect(page).toHaveURL(/\/sign-in\?next=%2Faccount%2Fprofile$/)

  await page.unrouteAll()
  await signedIn(page, { me: { name: "모아킴" } })
  await mypageApis(page, () => "모아킴")
  await page.route("**/api/v1/auth/login", (route) =>
    route.fulfill({ json: { accessToken: "e2e-token", tokenType: "Bearer", expiresIn: 900 } }),
  )
  await page.getByLabel("아이디").fill("e2e")
  await page.getByLabel("비밀번호").fill("e2e-pass")
  await page.getByRole("button", { name: "로그인" }).click()

  await expect(page).toHaveURL(/\/account\/profile$/)
  await expect(page.getByRole("heading", { name: "마이페이지" })).toBeVisible()
  await expect(page.getByRole("main").getByText("모아킴#0421")).toBeVisible()
})

test("US2-AC1 닉네임을 바꾸면 안내가 보이고 계정 바의 닉네임이 새로고침 없이 바뀐다 @wide", async ({ page }) => {
  let nickname = "모아킴"
  await signedIn(page)
  await page.route("**/api/v1/users/me", (route) =>
    route.fulfill({
      json: {
        id: 2,
        loginId: "e2e",
        name: nickname,
        role: "USER",
        passwordChangeRequired: false,
        hasPassword: true,
        avatar: "default",
        mypageAllowed: true,
      },
    }),
  )
  await mypageApis(page, () => nickname)
  await page.route("**/api/v1/users/me/nickname", (route) => {
    nickname = (route.request().postDataJSON() as { nickname: string }).nickname
    return route.fulfill({ json: { nickname, nicknameTag: "0421", nicknameChangeableAt: null } })
  })

  await page.goto("/account/profile")
  await expect(page.getByRole("main").getByText("모아킴#0421")).toBeVisible()
  let loads = 0
  page.on("load", () => loads++)
  await page.getByLabel(/^닉네임/).fill("새닉네임")
  await page.getByRole("button", { name: "닉네임 바꾸기" }).click()

  await expect(page.getByText("닉네임을 바꿨어요.")).toBeVisible()
  await expect(page.getByRole("main").getByText("새닉네임#0421")).toBeVisible()
  // 프로필 줄: 메뉴 띠 바닥의 이름 자리 (moa 020에서 계정 바를 대신한다)
  await expect(page.getByText("새닉네임", { exact: true }).first()).toBeVisible()
  await expect(page.getByText("모아킴", { exact: true })).toHaveCount(0)
  expect(loads).toBe(0)
})

// moa 020: 저장 중 단추 (specs/020-ui-foundation US7-AC4, FR-013)
test("US7-AC4 저장을 누르면 끝날 때까지 단추가 진행 중으로 바뀌어 다시 눌리지 않고, 입력한 값은 그대로다 @wide", async ({
  page,
}) => {
  await signedIn(page)
  await mypageApis(page, () => "모아킴")
  let release: () => void = () => undefined
  const held = new Promise<void>((resolve) => (release = resolve))
  let saves = 0
  await page.route("**/api/v1/users/me/profile", async (route) => {
    if (route.request().method() !== "PUT") return route.fallback()
    saves++
    await held
    await route.fulfill({ json: { ...PROFILE, bio: "안녕하세요" } })
  })
  await page.goto("/account/profile")
  await page.getByLabel(/^자기소개/).fill("안녕하세요")
  // 저장 중에는 단추 안에 진행 표시(이름 Loading)가 붙어 이름이 바뀐다
  const save = page.getByRole("button", { name: /저장$/ })
  await save.click()
  await expect(save).toBeDisabled()
  await expect(save).toHaveAttribute("aria-busy", "true")
  await expect(page.getByLabel(/^자기소개/)).toHaveValue("안녕하세요")
  await save.click({ force: true })
  expect(saves).toBe(1)
  release()
  await expect(save).toBeEnabled()
})
