import { expect, type Page } from "@playwright/test"
import { signedIn, USER_MENUS } from "./api"

// moa 020: 사용자 셸 e2e 공통 (specs/020-ui-foundation)
//   memberShell: 로그인한 회원 + 프로필(닉네임 태그) + 알림 안 읽은 수 + 빈 공지 목록
//   withTabs: 1단계 "공지" 아래에 2단계 메뉴 둘(본문 머리 줄 탭, US2-AC3)
export async function memberShell(page: Page, { unread = 0, withTabs = false } = {}) {
  await signedIn(page, { unread })
  if (withTabs) {
    const menus = USER_MENUS.map((m) =>
      m.path === "/notices"
        ? {
            ...m,
            path: null,
            children: [
              { id: 201, name: "공지 목록", path: "/notices", icon: null, children: [] },
              { id: 202, name: "고객 문의", path: "/support", icon: null, children: [] },
            ],
          }
        : m,
    )
    await page.route("**/api/v1/menus/user", (route) => route.fulfill({ json: menus }))
  }
  await page.route("**/api/v1/users/me/profile", (route) =>
    route.fulfill({ json: { nickname: "e2e", nicknameTag: "0421", avatar: "default" } }),
  )
  await page.route("**/api/v1/notices/new", (route) => route.fulfill({ json: { hasNew: false } }))
  await page.route("**/api/v1/notices?*", (route) =>
    route.fulfill({ json: { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 } }),
  )
}

// 메뉴 띠 ("빠른 메뉴" 탭 줄과 겹치지 않게 이름을 정확히)
export const band = (page: Page) =>
  page.getByRole("navigation", { name: "메뉴", exact: true }).filter({ visible: true })

// 사용자 메뉴는 로그인 상태가 정해진 뒤 읽는다(use-menu.ts). 메뉴로 배치를 재기 전에 메뉴가 그려지기를 기다린다
export async function menuLoaded(page: Page) {
  await expect(band(page).getByRole("link", { name: "내 파티", exact: true })).toBeVisible()
}

// 사용자 셸에서 로그아웃: 프로필 줄 톱니로 설정 화면에 가서 계정 칸의 "로그아웃" 줄 (020 FR-026, 2026-12-06)
//   주소를 새로 열면 메모리의 로그인이 사라지므로 화면 안에서 옮긴다. 좁은 폭은 톱니가 "더보기" 서랍 안에 있다
export async function signOutFromShell(page: Page) {
  const gear = page.getByRole("link", { name: "설정 열기" }).filter({ visible: true })
  if ((await gear.count()) === 0) {
    await page.getByRole("navigation", { name: "빠른 메뉴" }).getByRole("button", { name: "더보기" }).click()
  }
  await gear.first().click()
  await expect(page).toHaveURL(/\/settings$/)
  await page.getByRole("button", { name: "로그아웃", exact: true }).click()
}
