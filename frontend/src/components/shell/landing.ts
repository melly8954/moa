import type { QueryClient } from "@tanstack/react-query"
import { fetchMe, ME_QUERY_KEY } from "@/lib/me"
import type { MyMenu } from "@/types/menu"
import type { Role } from "@/types/user"

// 관리 셸 첫 화면. 볼 수 있는 첫 관리 메뉴로 보낸다 (app/(admin)/admin/page.tsx)
export const ADMIN_HOME = "/admin"

// 로그인 뒤 첫 화면 (specs/001-admin-menus FR-006, research R6·R27)
// moa (2026-11-21): 계정 종류로 고른다. 관리자 계정(ADMIN)이면 관리 셸(/admin → 첫 관리 메뉴, 없으면 안내), 회원이면 사용자 셸 첫 화면
//   예전에는 관리 메뉴(/menus/me)가 하나라도 있는지로 골랐다. 역할을 다 뺀 운영자가 회원처럼 사용자 셸로 가지 않게 바꿨다
// 로그인 화면에서 로그인한 때와, 첫 화면(/)을 열어 리프레시 토큰으로 로그인이 이어진 때(AuthGate) 함께 쓴다

// 위에서부터 처음 만나는, 들어갈 수 있는 주소 있는 메뉴 (moa: 권한 없는 메뉴도 오므로 건너뛴다, 001 FR-006 2026-11-22)
export function firstMenuPath(menus: MyMenu[]): string | undefined {
  for (const menu of menus) {
    if (menu.path && menu.accessible !== false) return menu.path
    const child = firstMenuPath(menu.children)
    if (child) return child
  }
  return undefined
}

export function landingPath(role: Role | undefined): string {
  return role === "ADMIN" ? ADMIN_HOME : "/"
}

// 내 정보를 읽어 첫 화면을 정한다. 읽지 못하면 사용자 셸 첫 화면 (권한은 화면마다 API가 막는다)
export async function fetchLandingPath(queryClient: QueryClient): Promise<string> {
  const me = await queryClient.fetchQuery({ queryKey: ME_QUERY_KEY, queryFn: fetchMe }).catch(() => undefined)
  return landingPath(me?.role)
}

// 사용자 화면과 관리 셸은 화면 모드 공급자가 따로다 (moa 020 research R2). 둘을 건너는 이동은 문서 이동으로 한다
//   클라이언트 이동이면 새 공급자가 값을 붙이기 전 한 장면이 앞 영역의 화면 모드로 보일 수 있다
//   지금 화면이 사용자 영역인지는 범위 표시 요소(data-ui="moa")가 있는지로 안다
export function replaceAcrossArea(router: { replace: (href: string) => void }, path: string) {
  const fromUser = document.querySelector('[data-ui="moa"]') !== null
  const toAdmin = path === ADMIN_HOME || path.startsWith(`${ADMIN_HOME}/`)
  if (fromUser === toAdmin) window.location.assign(path)
  else router.replace(path)
}
