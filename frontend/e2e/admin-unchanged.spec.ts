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

// 운영 빌드는 색·길이 값을 다른 표기로 바꿔 쓴다(oklch → lab, 0.625rem → .625rem). 글자로 견주지 않고
//   같은 값을 시험 요소에 칠해 브라우저가 계산한 결과끼리 견준다
//   색: 브라우저는 색 공간을 그대로 두므로(lab, oklch) color-mix로 sRGB에 옮긴 뒤 숫자를 견준다(반올림 차이 0.002까지)
//   길이: width로 계산한 px
async function sameAsBaseline(page: Page, expected: Record<string, string>) {
  return page.evaluate((pairs) => {
    const probe = document.createElement("div")
    document.body.append(probe)
    const resolve = (prop: "color" | "width", value: string) => {
      probe.style.setProperty(prop, prop === "color" ? `color-mix(in srgb, ${value} 100%, transparent)` : value)
      return getComputedStyle(probe).getPropertyValue(prop)
    }
    // "color(srgb 1 0.98 0.97)"에서 숫자만 (숫자·점·지수·부호가 아닌 글자를 빈칸으로)
    const numbers = (text: string) =>
      text
        .replace(/[^\d.e-]+/g, " ")
        .trim()
        .split(" ")
        .filter(Boolean)
        .map(Number)
    const result = Object.fromEntries(
      Object.entries(pairs).map(([name, value]) => {
        const prop = value.endsWith("rem") || value.endsWith("px") ? "width" : "color"
        const actual = numbers(resolve(prop, `var(${name})`))
        const base = numbers(resolve(prop, value))
        const same =
          actual.length > 0 && actual.length === base.length && actual.every((n, i) => Math.abs(n - base[i]) <= 0.002)
        return [name, same]
      }),
    )
    probe.remove()
    return result
  }, expected)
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
      const allSame = Object.fromEntries(Object.keys(expected).map((name) => [name, true]))
      expect(await sameAsBaseline(page, expected)).toEqual(allSame)
      expect(await page.locator("body").evaluate((el) => getComputedStyle(el).fontFamily)).toMatch(/Geist/)
    })
  }
}
