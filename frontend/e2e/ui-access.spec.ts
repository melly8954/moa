import { expect, test } from "@playwright/test"
import { setWidth } from "./support/layout"
import { band, memberShell, menuLoaded } from "./support/shell"

// 키보드·화면 읽기 도구·움직임 줄이기 (moa: specs/020-ui-foundation US6, contracts/user-shell.md "영역 이름")

test("US6-AC1 처음 Tab을 누르면 본문으로 건너뛰기 링크가 보이고, 누르면 포커스가 본문으로 간다 @wide", async ({
  page,
}) => {
  await memberShell(page)
  await setWidth(page, 1440)
  await page.goto("/notices")
  await expect(page.getByRole("heading", { level: 1, name: "공지" })).toBeVisible()
  // 화면이 다 그려진 뒤(메뉴까지) 첫 Tab을 누른다. 그 전에 누르면 포커스가 문서 밖에 머물 수 있다
  await menuLoaded(page)
  await page.keyboard.press("Tab")
  const skip = page.getByRole("link", { name: "본문으로 건너뛰기" })
  await expect(skip).toBeFocused()
  // 포커스를 받으면 화면 읽기 전용(sr-only)에서 보이는 링크로 바뀐다. 바뀐 뒤의 크기를 본다
  await expect.poll(async () => (await skip.boundingBox())?.width ?? 0).toBeGreaterThan(1)
  await page.keyboard.press("Enter")
  await expect(page.locator("#main")).toBeFocused()
})

test("US6-AC2 메뉴 띠·본문·곁줄이 이름 붙은 영역이고, 화면마다 제목(h1)이 하나다 @wide", async ({ page }) => {
  await memberShell(page)
  await setWidth(page, 1440)
  await page.goto("/dev/ui")
  await expect(page.getByRole("navigation", { name: "메뉴" })).toBeVisible()
  await expect(page.getByRole("main")).toBeVisible()
  await expect(page.getByRole("complementary", { name: "추천" })).toBeVisible()
  await expect(page.getByRole("heading", { level: 1 })).toHaveCount(1)
  await page.goto("/notices")
  await expect(page.getByRole("heading", { level: 1 })).toHaveCount(1)
})

test("US6-AC3 아이콘만 보이는 메뉴 단추는 이름이 읽히고, 마우스를 올리면 같은 이름의 툴팁이 보인다 @wide", async ({
  page,
}) => {
  await memberShell(page, { unread: 2 })
  await setWidth(page, 900)
  await page.goto("/notices")
  const item = band(page).getByRole("link", { name: "알림, 안 읽은 알림 2개" })
  await expect(item).toBeVisible()
  await item.hover()
  await expect(page.locator('[data-slot="tooltip-content"]')).toHaveText("알림, 안 읽은 알림 2개")
  await expect(band(page).getByRole("button", { name: "e2e 프로필 카드 열기" })).toBeVisible()
})

test.describe("동작 줄이기", () => {
  test.use({ reducedMotion: "reduce" })

  test("US6-AC4 동작 줄이기가 켜져 있으면 서랍이 미끄러지지 않고 투명도 변화로만 나타난다 @wide", async ({ page }) => {
    await memberShell(page)
    await setWidth(page, 375, 800)
    await page.goto("/notices")
    await page.getByRole("navigation", { name: "빠른 메뉴" }).getByRole("button", { name: "더보기" }).click()
    const drawer = page.getByRole("dialog")
    await expect(drawer).toBeVisible()
    const motion = await drawer.evaluate((el) => {
      const style = getComputedStyle(el)
      return { property: style.transitionProperty, duration: parseFloat(style.transitionDuration) }
    })
    expect(motion.property).toBe("opacity")
    expect(motion.duration).toBeLessThanOrEqual(0.12)
  })
})

test("US6-AC5 서랍을 열면 Tab이 서랍 안에서만 돌고, 닫으면 연 단추로 포커스가 돌아온다 @wide", async ({ page }) => {
  await memberShell(page)
  await setWidth(page, 375, 800)
  await page.goto("/notices")
  const more = page.getByRole("navigation", { name: "빠른 메뉴" }).getByRole("button", { name: "더보기" })
  await more.click()
  const drawer = page.getByRole("dialog")
  await expect(drawer).toBeVisible()
  // 맨 끝에서 Tab을 누르면 Base UI가 경계 요소를 거쳐 한 프레임 뒤 처음으로 돌려보낸다. 그래서 기다려 본다
  for (let i = 0; i < 12; i++) {
    await page.keyboard.press("Tab")
    await expect.poll(() => drawer.evaluate((el) => el.contains(document.activeElement))).toBe(true)
  }
  await page.keyboard.press("Escape")
  await expect(drawer).toBeHidden()
  await expect(more).toBeFocused()
})
