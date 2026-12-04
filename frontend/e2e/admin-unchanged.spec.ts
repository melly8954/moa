import { expect, type Page, test } from "@playwright/test"
import { ADMIN_BASELINE } from "./support/admin-baseline"
import { signedIn } from "./support/api"

// 관리 셸은 020 전과 같다 (moa: specs/020-ui-foundation US1-AC4, SC-008, FR-022, research R13)
//   관리 화면의 계산된 토큰 값이 020을 들이기 전 값(support/admin-baseline.ts)과 같고, 글꼴은 Geist, 사용자 화면 범위 표시가 없다
//   창·메뉴·토스트는 문서 뿌리의 같은 토큰을 쓰므로 뿌리 값으로 함께 본다
const MENUS = [{ id: 1, name: "사용자 관리", path: "/admin/users", icon: "users", children: [] }]

async function adminPage(page: Page, mode: "light" | "dark") {
  await page.addInitScript((value) => localStorage.setItem("theme", value), mode)
  await signedIn(page, { me: { role: "ADMIN" }, menus: MENUS })
  await page.route("**/api/v1/admin/users?*", (route) =>
    route.fulfill({ json: { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 } }),
  )
}

async function rootValues(page: Page, names: string[]) {
  return page.evaluate(
    (keys) =>
      Object.fromEntries(keys.map((k) => [k, getComputedStyle(document.documentElement).getPropertyValue(k).trim()])),
    names,
  )
}

for (const mode of ["light", "dark"] as const) {
  for (const route of ["/admin/users", "/settings"]) {
    test(`US1-AC4 SC-008 관리 화면 ${route} (${mode})은 020 전 색·글꼴·모서리·머리 줄 높이 그대로다 @wide`, async ({
      page,
      context,
    }) => {
      await adminPage(page, mode)
      // 관리자 계정 화면(/settings)은 세션 표시 쿠키로 관리 영역을 고른다 (research R3)
      await context.addCookies([{ name: "moa_session", value: "admin", url: "http://localhost" }])
      await page.goto(route)
      await expect(page.getByRole("main")).toBeVisible()
      await expect(page.locator('[data-ui="moa"]')).toHaveCount(0)
      if (mode === "dark") await expect(page.locator("html")).toHaveClass(/\bdark\b/)
      else await expect(page.locator("html")).not.toHaveClass(/\bdark\b/)

      const expected = { ...ADMIN_BASELINE[mode], ...ADMIN_BASELINE.common }
      expect(await rootValues(page, Object.keys(expected))).toEqual(expected)
      expect(await page.locator("body").evaluate((el) => getComputedStyle(el).fontFamily)).toMatch(/Geist/)
    })
  }
}
