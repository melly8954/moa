import { expect, test } from "@playwright/test"
import { setWidth } from "./support/layout"
import { memberShell } from "./support/shell"

// 기다림·빈 결과·실패 (moa: specs/020-ui-foundation US7, design-system.md 8장). 대상은 공지 목록 (tasks T039)
//   US7-AC4(저장 중 단추)는 프로필 폼이라 mypage.spec.ts가 본다
const NOTICE = { id: 1, number: 1, title: "서버 점검 안내", pinned: false, publishedAt: "2026-11-15T09:00:00+09:00" }
const page1 = (content: unknown[]) => ({ content, page: 0, size: 20, totalElements: content.length, totalPages: 1 })

test("US7-AC1 처음 불러오는 동안 목록 줄과 같은 모양의 자리 표시가 보이고 회전 표시만 있지 않다 @wide", async ({
  page,
}) => {
  await memberShell(page)
  let release: () => void = () => undefined
  const held = new Promise<void>((resolve) => (release = resolve))
  await page.route("**/api/v1/notices?*", async (route) => {
    await held
    await route.fulfill({ json: page1([NOTICE]) })
  })
  await setWidth(page, 1440)
  await page.goto("/notices")
  const loading = page.locator("#main [aria-busy=true]")
  await expect(loading).toBeVisible()
  await expect(loading.locator('[data-slot="skeleton"]')).toHaveCount(15)
  await expect(page.locator("#main [role=status] svg.animate-spin")).toHaveCount(0)
  release()
  await expect(page.getByRole("link", { name: "서버 점검 안내" })).toBeVisible()
})

test("US7-AC2 결과가 없으면 그림·이모지 없이 한 줄 설명이 보인다 @wide", async ({ page }) => {
  await memberShell(page)
  await setWidth(page, 1440)
  await page.goto("/notices")
  await expect(page.getByText("게시한 공지가 없어요.")).toBeVisible()
  await expect(page.locator("#main img, #main svg[data-slot=empty-icon]")).toHaveCount(0)
})

test("US7-AC3 불러오기가 실패하면 문구·다시 시도·문의 번호가 보이고, 다시 시도하면 그 자리만 다시 불러온다 @wide", async ({
  page,
}) => {
  await memberShell(page)
  let fail = true
  await page.route("**/api/v1/notices?*", (route) =>
    fail
      ? route.fulfill({
          status: 500,
          json: { code: "S001", message: "", timestamp: "", path: "", traceId: "3f2a9c1e" },
        })
      : route.fulfill({ json: page1([NOTICE]) }),
  )
  await setWidth(page, 1440)
  await page.goto("/notices")
  const alert = page.locator("#main").getByRole("alert")
  await expect(alert).toBeVisible()
  await expect(alert).toContainText("3f2a9c1e")
  let loads = 0
  page.on("load", () => loads++)
  fail = false
  await alert.getByRole("button", { name: "다시 시도" }).click()
  await expect(page.getByRole("link", { name: "서버 점검 안내" })).toBeVisible()
  expect(loads).toBe(0)
})
