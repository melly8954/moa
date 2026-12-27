import type { Page } from "@playwright/test"

// 로그인 표시 쿠키 (moa 020 FR-025, src/lib/session-hint.ts). 서버가 `/`에서 랜딩과 홈을 고를 때 본다
async function sessionHint(page: Page, value: "member" | "admin" | null) {
  // 쿠키는 포트를 가리지 않는다. 검사 서버 주소의 호스트만 쓴다
  const url = new URL(process.env.E2E_BASE_URL ?? "http://localhost")
  if (value === null) await page.context().clearCookies({ name: "moa_session" })
  else await page.context().addCookies([{ name: "moa_session", value, domain: url.hostname, path: "/" }])
}

export const E2E_ME = {
  id: 2,
  loginId: "e2e",
  name: "e2e",
  role: "USER",
  passwordChangeRequired: false,
  hasPassword: true,
  avatar: "default",
  mypageAllowed: true,
}

// 사용자 셸 메뉴 (/menus/user, 메뉴 관리의 사용자 메뉴 처음 구성. moa: specs/001-admin-menus FR-007)
//   회원에게 보이는 차례: 홈, 공지, 모집, 알림(020), 내 파티. 고객센터는 설정 화면으로 옮겼다(020 V19, 2026-12-06)
export const USER_MENUS = [
  { id: 101, name: "홈", path: "/", icon: "home", children: [] },
  { id: 102, name: "공지", path: "/notices", icon: "megaphone", children: [] },
  { id: 103, name: "모집", path: "/parties", icon: "gamepad", children: [] },
  { id: 106, name: "알림", path: "/notifications", icon: "bell", children: [] },
  { id: 104, name: "내 파티", path: "/my-party", icon: "users", children: [] },
]
export const USER_MENU_NAMES = USER_MENUS.map((m) => m.name)

// 백엔드 없이 로그인한 상태로 화면을 연다: 재발급 요청에 토큰을, 내 정보·내 권한에 정해 둔 값을 돌려준다
// 화면이 부르는 다른 API도 page.route로 가로채 첫 화면 상태를 정한다
// menus: 내 관리 메뉴(/menus/me). me.role을 주지 않으면 메뉴가 있을 때 관리자 계정(ADMIN), 없을 때 회원(USER)이다
//   moa (specs/001-admin-menus FR-005, research R28): 셸은 메뉴가 아니라 계정 종류(me.role)로 고른다.
//   역할 없는 관리자 계정은 me: { role: "ADMIN" }과 빈 menus로 연다
//   나중에 page.route로 다시 가로채면 그것이 먼저다
//   unread: 알림 안 읽은 수(사용자 셸 "알림" 메뉴 배지, moa 020 FR-006). 주지 않으면 가로채지 않는다
export async function signedIn(
  page: Page,
  {
    me = {},
    permissions = [],
    menus = [],
    unread,
  }: { me?: Partial<typeof E2E_ME>; permissions?: string[]; menus?: unknown[]; unread?: number } = {},
) {
  if (unread !== undefined)
    await page.route("**/api/v1/notifications/unread-count", (route) => route.fulfill({ json: { count: unread } }))
  await page.route("**/api/v1/menus/me", (route) => route.fulfill({ json: menus }))
  await page.route("**/api/v1/menus/user", (route) => route.fulfill({ json: USER_MENUS }))
  await page.route("**/api/v1/auth/token/refresh", (route) =>
    route.fulfill({ json: { accessToken: "e2e-token", tokenType: "Bearer", expiresIn: 900 } }),
  )
  const role = me.role ?? (menus.length > 0 ? "ADMIN" : "USER")
  await page.route("**/api/v1/users/me", (route) =>
    route.fulfill({ json: { ...E2E_ME, role, mypageAllowed: role !== "ADMIN", ...me } }),
  )
  await page.route("**/api/v1/users/me/permissions", (route) => route.fulfill({ json: { permissions } }))
  // moa 015: 회원의 홈은 숏폼 세로 피드라 목록을 부른다. 처음엔 빈 목록이다 (숏폼 화면 검사는 shortform.spec.ts가 다시 가로챈다)
  await page.route("**/api/v1/shortforms?*", (route) => route.fulfill({ json: { items: [], nextCursor: null } }))
  // moa 020: 메뉴 띠의 내 파티·내 길드 칸 (2026-12-27). 화면 테스트가 따로 주면 그것이 먼저다
  await page.route("**/api/v1/parties/me", (route) =>
    route.fulfill({ json: { party: null, joinRequests: [], invitations: [] } }),
  )
  await page.route("**/api/v1/guilds/me", (route) =>
    route.fulfill({ json: { guilds: [], joinRequests: [], invitations: [] } }),
  )
  await sessionHint(page, role === "ADMIN" ? "admin" : "member")
}

// 랜딩에서 로그인하는 흐름: API는 로그인한 상태로 두되, 아직 로그인 전이라 세션 표시가 없어 `/`가 랜딩을 그린다
export async function beforeSignIn(page: Page) {
  await sessionHint(page, null)
}

// 로그인하지 않은 상태: 재발급이 A003으로 실패한다. 로그인 전에는 랜딩(/)만 보인다(020 FR-025)
export async function signedOut(page: Page) {
  await sessionHint(page, null)
  await page.route("**/api/v1/menus/user", (route) => route.fulfill({ json: USER_MENUS }))
  await page.route("**/api/v1/auth/token/refresh", (route) =>
    route.fulfill({ status: 401, json: { code: "A003", message: "", timestamp: "", path: "" } }),
  )
}
