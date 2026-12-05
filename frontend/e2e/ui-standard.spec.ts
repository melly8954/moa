import { readFileSync } from "node:fs"
import { expect, test } from "@playwright/test"
import { setWidth } from "./support/layout"
import { band, memberShell } from "./support/shell"

// 사용자 화면 디자인 기준 (moa: specs/020-ui-foundation US1)
//   US1-AC2(금지 모양이 검사에 걸린다)는 단위 테스트 tests/unit/check-style.test.ts가 본다
//   US1-AC4(관리 셸은 그대로)는 admin-unchanged.spec.ts가 본다
// 테스트는 frontend/에서 돈다
const THEME = readFileSync("src/app/theme.css", "utf8")
// 사용자 화면 범위의 어둡게 값 (기본 화면 모드)
const scopeValue = (name: string) => {
  const start = THEME.indexOf(':root.dark:has([data-ui="moa"]) {')
  const block = THEME.slice(start, THEME.indexOf("}", start))
  const line = block.split("\n").find((l) => l.trim().startsWith(`--${name}:`))
  return line?.split(":")[1].replace(";", "").trim()
}

test("US1-AC1 사용자 화면은 테마 변수의 색과 IBM Plex 글꼴로 그려진다 @wide", async ({ page }) => {
  await memberShell(page)
  await setWidth(page, 1440)
  await page.goto("/notices")
  const h1 = page.getByRole("heading", { level: 1, name: "공지" })
  await expect(h1).toBeVisible()
  await expect(h1).toHaveCSS("font-family", /IBM Plex Sans KR/)
  // 기본은 어둡게. 본문 바탕은 테마 파일의 background 값이다 (#1A1A1E = rgb(26, 26, 30))
  await expect(page.locator("html")).toHaveClass(/\bdark\b/)
  expect(scopeValue("background")).toBe("#1A1A1E")
  // 셸 틀(bg-background)이 그 색이다
  await expect(page.locator("#main").locator("xpath=ancestor::div[contains(@class,'bg-background')][1]")).toHaveCSS(
    "background-color",
    "rgb(26, 26, 30)",
  )
  // 수·태그는 고정폭 글꼴
  await expect(band(page).getByText("#0421")).toHaveCSS("font-family", /IBM Plex Mono/)
})

test("US1-AC3 범위 표시가 있는 화면의 토큰 값은 테마 파일 값이라, 테마 파일만 바꾸면 화면이 함께 바뀐다 @wide", async ({
  page,
}) => {
  await memberShell(page, { unread: 3 })
  await setWidth(page, 1440)
  await page.goto("/notices")
  const signal = await page.evaluate(() =>
    getComputedStyle(document.documentElement).getPropertyValue("--signal").trim(),
  )
  // 운영 빌드는 색 값을 소문자로 줄여 쓴다
  expect(signal.toLowerCase()).toBe(scopeValue("signal")?.toLowerCase())
  // 시그널을 쓰는 화면 요소(알림 수 배지)는 그 토큰 값을 그대로 쓴다 (#C6F135 = rgb(198, 241, 53))
  const badge = page.getByRole("navigation", { name: "메뉴" }).getByText("3", { exact: true })
  await expect(badge).toHaveCSS("background-color", "rgb(198, 241, 53)")
})
