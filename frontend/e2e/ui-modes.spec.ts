import { expect, type Page, test } from "@playwright/test"
import { expectNoSeriousA11yViolations, setWidth } from "./support/layout"
import { memberShell } from "./support/shell"

// 밝게·어둡게 (moa: specs/020-ui-foundation US3). 사용자 화면의 화면 모드 저장 이름은 moa-theme, 기본은 어둡게 (FR-026)
async function useMode(page: Page, mode: "light" | "dark") {
  await page.addInitScript((value) => localStorage.setItem("moa-theme", value), mode)
}

for (const mode of ["light", "dark"] as const) {
  for (const route of ["/notices", "/dev/ui"]) {
    test(`US3-AC1 ${mode} ${route}: 색 대비 위반이 없다 @wide`, async ({ page }) => {
      await useMode(page, mode)
      await memberShell(page, { unread: 3 })
      await setWidth(page, 1440)
      await page.goto(route)
      await expect(page.getByRole("heading", { level: 1 })).toBeVisible()
      if (mode === "dark") await expect(page.locator("html")).toHaveClass(/\bdark\b/)
      else await expect(page.locator("html")).not.toHaveClass(/\bdark\b/)
      await expectNoSeriousA11yViolations(page)
    })
  }
}

for (const mode of ["light", "dark"] as const) {
  test(`US3-AC2 ${mode}: 키보드로 옮긴 포커스에 2px 외곽선이 보인다 @wide`, async ({ page }) => {
    await useMode(page, mode)
    await memberShell(page)
    await setWidth(page, 1440)
    await page.goto("/dev/ui")
    await expect(page.getByRole("heading", { level: 1 })).toBeVisible()
    // 단추는 transition-all이라 외곽선 굵기가 기본값(3px)에서 2px로 바뀌는 중일 수 있다. 다 바뀐 값을 본다
    for (let i = 0; i < 4; i++) {
      await page.keyboard.press("Tab")
      const focused = page.locator(":focus")
      await expect(focused).toHaveCSS("outline-width", "2px")
      await expect(focused).toHaveCSS("outline-style", "solid")
    }
  })
}

test("US3-AC3 상태 표시는 색과 함께 글자로도 뜻을 알린다 @wide", async ({ page }) => {
  await memberShell(page)
  await setWidth(page, 1440)
  await page.goto("/dev/ui")
  const status = page.locator("section").filter({ has: page.getByRole("heading", { name: "상태", exact: true }) })
  for (const text of ["완료", "실패", "대기"]) await expect(status.getByText(text, { exact: true })).toBeVisible()
})

// moa 020(FR-026, 2026-12-06): 사용자 화면의 화면 모드는 설정 화면의 "화면 모드" 줄에서 한 번 눌러 고른다
test("FR-026 설정에서 밝게를 고르면 바로 밝아지고, 다시 열어도 유지된다 @wide", async ({ page }) => {
  await memberShell(page)
  await page.route("**/api/v1/auth/oauth/providers", (route) => route.fulfill({ json: { providers: [] } }))
  await page.route("**/api/v1/users/me/social-accounts", (route) =>
    route.fulfill({ json: { hasPassword: true, accounts: [] } }),
  )
  await page.goto("/settings")
  const mode = page.getByRole("group", { name: "화면 모드" })
  await expect(mode.getByRole("button", { name: "어둡게" })).toHaveAttribute("aria-pressed", "true")
  await mode.getByRole("button", { name: "밝게" }).click()
  await expect(page.locator("html")).not.toHaveClass(/\bdark\b/)
  await page.reload()
  await expect(page.getByRole("group", { name: "화면 모드" }).getByRole("button", { name: "밝게" })).toHaveAttribute(
    "aria-pressed",
    "true",
  )
  await expect(page.locator("html")).not.toHaveClass(/\bdark\b/)
})
