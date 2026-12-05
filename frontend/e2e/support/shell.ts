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
  await expect(band(page).getByRole("link", { name: "고객센터", exact: true })).toBeVisible()
}

// 사용자 셸에서 로그아웃: 프로필 줄(넓은 폭은 메뉴 띠 바닥, 좁은 폭은 머리 줄 아바타)의 메뉴 → 로그아웃 (020 FR-023)
export async function signOutFromShell(page: Page) {
  await page
    .getByRole("button", { name: /계정 메뉴$/ })
    .filter({ visible: true })
    .first()
    .click()
  await page.getByRole("menuitem", { name: "로그아웃" }).click()
}
