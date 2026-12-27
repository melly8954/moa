import { expect, type Page, test } from "@playwright/test"
import { signedIn } from "./support/api"
import { expectNoHorizontalOverflow, setWidth } from "./support/layout"
import { band, memberShell, menuLoaded } from "./support/shell"

// 사용자 셸 폭별 배치 (moa: specs/020-ui-foundation US2, contracts/user-shell.md "폭별 배치")
//   폭을 테스트 안에서 정하므로 1280 프로젝트에서만 돈다(@wide). /dev/ui는 시험 곁줄 묶음이 있는 견본 화면이다
const column = (page: Page) => page.locator("#main").locator("..")
// 본문 열과 곁줄을 함께 담는 틀. 모든 화면이 같은 최대 폭(--content-max-width, 1152px)이다 (2026-12-27)
const frame = (page: Page) => column(page).locator("..")
const aside = (page: Page) => page.getByRole("complementary", { name: "추천" })

async function box(page: Page, locator: ReturnType<Page["locator"]>) {
  const b = await locator.boundingBox()
  if (!b) throw new Error("요소가 보이지 않는다")
  return b
}

test("US2-AC1 1280px 이상에서 메뉴 띠(아이콘과 이름) 옆 남은 공간 가운데에 본문 열과 곁줄이 하나뿐인 폭 안에 함께 놓인다 @wide", async ({
  page,
}) => {
  await memberShell(page)
  await setWidth(page, 1440)
  await page.goto("/dev/ui")
  await expect(band(page).getByRole("link", { name: "공지" })).toContainText("공지")
  const nav = await box(page, band(page))
  const outer = await box(page, frame(page))
  const main = await box(page, column(page))
  const side = await box(page, aside(page))
  expect(outer.width).toBeLessThanOrEqual(1152)
  // 곁줄은 같은 폭 안에서 본문 열 오른쪽에 있다
  expect(main.x).toBeCloseTo(outer.x, 0)
  expect(side.x + side.width).toBeCloseTo(outer.x + outer.width, 0)
  // 왼쪽 여백(메뉴 띠 끝 ~ 본문 열)과 오른쪽 여백(곁줄 끝 ~ 화면 끝)이 같다
  const left = main.x - (nav.x + nav.width)
  const right = 1440 - (side.x + side.width)
  expect(Math.abs(left - right)).toBeLessThanOrEqual(1)
})

test("본문 폭은 화면마다 고르지 않고 모두 같다 (020 Session 2026-12-27) @wide", async ({ page }) => {
  await memberShell(page)
  await setWidth(page, 1920)
  const widths: number[] = []
  for (const path of ["/notices", "/settings", "/my-party"]) {
    await page.goto(path)
    await expect(page.locator("#main")).toBeVisible()
    widths.push((await box(page, column(page))).width)
  }
  expect(widths[0]).toBeGreaterThan(1000)
  expect(new Set(widths.map((w) => Math.round(w))).size).toBe(1)
})

test("US2-AC2 1440px에서 1920px로 넓어지면 본문 열과 곁줄 폭은 그대로이고 양쪽 여백만 같은 만큼 는다 @wide", async ({
  page,
}) => {
  await memberShell(page)
  await setWidth(page, 1440)
  await page.goto("/dev/ui")
  const before = { main: await box(page, column(page)), side: await box(page, aside(page)) }
  await setWidth(page, 1920)
  const after = { main: await box(page, column(page)), side: await box(page, aside(page)) }
  expect(after.main.width).toBeCloseTo(before.main.width, 0)
  expect(after.side.width).toBeCloseTo(before.side.width, 0)
  // 늘어난 480px이 양쪽에 반씩
  expect(after.main.x - before.main.x).toBeCloseTo(240, 0)
})

test("US2-AC3 1단계 메뉴를 고르면 굵게 aria-current가 붙고, 2단계 메뉴는 본문 머리 줄 탭으로 보인다 @wide", async ({
  page,
}) => {
  await memberShell(page, { withTabs: true })
  await setWidth(page, 1440)
  await page.goto("/")
  await band(page).getByRole("link", { name: "공지", exact: true }).click()
  await expect(page).toHaveURL(/\/notices$/)
  const item = band(page).getByRole("link", { name: "공지", exact: true })
  await expect(item).toHaveAttribute("aria-current", "page")
  await expect(item).toHaveCSS("font-weight", "600")
  const tabs = page.getByRole("navigation", { name: "공지 하위 메뉴" })
  await expect(tabs.getByRole("link")).toHaveText(["공지 목록", "고객 문의"])
  await expect(tabs.getByRole("link", { name: "공지 목록" })).toHaveAttribute("aria-current", "page")
  // 탭은 같은 폭으로 나뉜다
  const [a, b] = await Promise.all([box(page, tabs.getByRole("link").nth(0)), box(page, tabs.getByRole("link").nth(1))])
  expect(Math.abs(a.width - b.width)).toBeLessThanOrEqual(1)
})

test("US2-AC4 1024~1279px에서는 곁줄 없이 메뉴 띠(아이콘과 이름)와 본문 열이 보인다 @wide", async ({ page }) => {
  await memberShell(page)
  await setWidth(page, 1100)
  await page.goto("/dev/ui")
  await expect(band(page)).toBeVisible()
  await expect(band(page).getByText("내 파티", { exact: true })).toBeVisible()
  await expect(aside(page)).toBeHidden()
  await expectNoHorizontalOverflow(page)
})

test("US2-AC5 768~1023px에서는 메뉴 띠가 아이콘만, 프로필 줄은 아바타만 보이고 이름은 툴팁으로 준다 @wide", async ({
  page,
}) => {
  await memberShell(page)
  await setWidth(page, 900)
  await page.goto("/notices")
  const item = band(page).getByRole("link", { name: "공지", exact: true })
  await expect(item).toBeVisible()
  // 이름은 화면 읽기 도구에만 남고(sr-only) 메뉴 띠는 아이콘 폭(72px)이다
  expect((await box(page, band(page))).width).toBeLessThanOrEqual(73)
  expect((await box(page, band(page).getByText("공지", { exact: true }))).width).toBeLessThanOrEqual(1)
  await item.hover()
  await expect(page.locator('[data-slot="tooltip-content"]')).toHaveText("공지")
  await expect(aside(page)).toBeHidden()
})

for (const width of [375, 320]) {
  test(`US2-AC6 ${width}px에서는 머리 줄과 아래 탭 줄이 보이고, 더보기로 메뉴 띠 전체가 든 서랍이 열린다 @wide`, async ({
    page,
  }) => {
    await memberShell(page)
    await setWidth(page, width, 800)
    await page.goto("/notices")
    await expect(page.getByRole("navigation", { name: "메뉴", exact: true })).toBeHidden()
    const tabbar = page.getByRole("navigation", { name: "빠른 메뉴" })
    await expect(tabbar.getByRole("link")).toHaveCount(4)
    await expect(page.locator("header").filter({ visible: true }).getByText("공지")).toBeVisible()
    await expectNoHorizontalOverflow(page)

    await tabbar.getByRole("button", { name: "더보기" }).click()
    const drawer = page.getByRole("dialog")
    await expect(drawer.getByRole("link", { name: "내 파티" })).toBeVisible()
    await expect(drawer.getByRole("button", { name: "e2e 프로필 카드 열기" })).toBeVisible()
    await expect(drawer.getByRole("link", { name: "설정 열기" })).toBeVisible()
    // 메뉴를 고르면 서랍이 닫힌다
    await drawer.getByRole("link", { name: "내 파티" }).click()
    await expect(page.getByRole("dialog")).toBeHidden()
  })
}

// 크루 목록은 크루 스펙이 생길 때 그린다. 그 전에는 높이가 모자란 화면에서 메뉴 띠 전체가 한 덩어리로 스크롤되는지로 본다
//   크루 스펙이 생기면 "크루 목록만 움직이고 표지·고정 메뉴·프로필 줄은 제자리"로 고친다 (design-system.md 6.2절)
test("US2-AC7 메뉴 띠가 화면 높이에 다 들어가지 않으면 메뉴 띠를 스크롤해 맨 아래 프로필 줄에 닿는다 @wide", async ({
  page,
}) => {
  await memberShell(page)
  await setWidth(page, 1440, 300)
  await page.goto("/notices")
  await menuLoaded(page)
  const nav = band(page)
  expect(await nav.evaluate((el) => el.scrollHeight > el.clientHeight)).toBe(true)
  const profile = nav.getByRole("button", { name: "e2e 프로필 카드 열기" })
  await profile.scrollIntoViewIfNeeded()
  await expect(profile).toBeInViewport()
})

// moa 020(FR-023, 2026-12-06): 프로필 줄을 누르면 작은 프로필 카드("프로필 편집" 하나)가 열리고, 오른쪽 톱니는 설정으로 간다
test("US2-AC8 프로필 줄은 위 메뉴와 선·바탕 차이 없이 이어지고, 누르면 프로필 편집·내 숏폼·고객센터가 있는 작은 프로필 카드가 열린다 @wide", async ({
  page,
}) => {
  await memberShell(page)
  await setWidth(page, 1440)
  await page.goto("/notices")
  const profile = band(page).getByRole("button", { name: "e2e 프로필 카드 열기" })
  await expect(profile).toContainText("#0421")
  await expect(profile).toHaveCSS("border-top-width", "0px")
  const bandColor = await band(page).evaluate((el) => getComputedStyle(el).backgroundColor)
  // 프로필 줄은 바탕을 따로 칠하지 않거나(투명) 메뉴 띠와 같은 색이다
  expect(["rgba(0, 0, 0, 0)", bandColor]).toContain(
    await profile.evaluate((el) => getComputedStyle(el).backgroundColor),
  )
  await expect(band(page).getByRole("link", { name: "설정 열기" })).toHaveAttribute("href", "/settings")
  await profile.click()
  const card = page.getByRole("dialog", { name: "e2e 프로필" })
  await expect(card.getByText("#0421")).toBeVisible()
  await expect(card.getByRole("link")).toHaveCount(3)
  await expect(card.getByRole("link", { name: "프로필 편집" })).toHaveAttribute("href", "/account/profile")
  await expect(card.getByRole("link", { name: "내 숏폼" })).toHaveAttribute("href", "/my-shorts")
  await expect(card.getByRole("link", { name: "고객센터" })).toHaveAttribute("href", "/support")
  await expect(card.getByRole("button")).toHaveCount(0)
})

test("US2-AC9 안 읽은 알림이 있으면 알림 항목에 수 배지가 있고, 좁은 폭에서는 아래 탭 줄 알림 칸에 있다 @wide", async ({
  page,
}) => {
  await memberShell(page, { unread: 3 })
  await setWidth(page, 1440)
  await page.goto("/notices")
  await expect(band(page).getByRole("link", { name: "알림, 안 읽은 알림 3개" })).toContainText("3")
  await setWidth(page, 375, 800)
  const tabbar = page.getByRole("navigation", { name: "빠른 메뉴" })
  await expect(tabbar.getByRole("link", { name: "알림, 안 읽은 알림 3개" })).toContainText("3")
})

// moa 020(FR-024, 2026-12-06): 푸터 줄은 랜딩과 설정 화면에만 있다
test("US2-AC10 사용자 셸에서는 설정 화면 맨 아래에만 푸터 줄이 있다 @wide", async ({ page }) => {
  await memberShell(page)
  await page.route("**/api/v1/auth/oauth/providers", (route) => route.fulfill({ json: { providers: [] } }))
  await page.route("**/api/v1/users/me/social-accounts", (route) =>
    route.fulfill({ json: { hasPassword: true, accounts: [] } }),
  )
  await setWidth(page, 1440, 900)
  await page.goto("/notices")
  await menuLoaded(page)
  await expect(page.getByRole("navigation", { name: "약관과 방침" })).toHaveCount(0)

  await page.goto("/settings")
  const footer = page.getByRole("navigation", { name: "약관과 방침" })
  await expect(footer).toBeVisible()
  const withdraw = await box(page, page.getByRole("region", { name: "탈퇴" }))
  expect((await box(page, footer)).y).toBeGreaterThan(withdraw.y + withdraw.height)
})

// moa 020(FR-025, 2026-12-06): 로그인 전에는 랜딩만 보인다. 로그인이 이어지지 않으면 돌아갈 주소를 붙여 랜딩으로 간다
test("로그인이 이어지지 않으면 사용자 화면에서 랜딩으로 간다 (FR-025) @wide", async ({ page }) => {
  await signedIn(page)
  await page.route("**/api/v1/auth/token/refresh", (route) =>
    route.fulfill({ status: 401, json: { code: "A003", message: "", timestamp: "", path: "" } }),
  )
  await page.route("**/api/v1/notices?*", (route) =>
    route.fulfill({ json: { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 } }),
  )
  await setWidth(page, 1440)
  await page.goto("/notices")
  await expect(page).toHaveURL(/\/\?next=%2Fnotices$/)
  await expect(page.getByRole("link", { name: "계정 만들기" })).toBeVisible()
})
