import type { LucideIcon } from "lucide-react"
import type ko from "../../../messages/ko.json"
// 헬퍼가 더하는 메뉴 아이콘 (apply가 아래 표시 위에 줄을 끼운다. 표시 줄은 지우지 않는다)
// @helpers:imports

// 셸 메뉴 정의. 화면을 만들면 여기에 더한다. 하위 메뉴는 children (사이드바형은 펼쳐 보이고, 상단 메뉴형은 서랍에서 보인다)
// label은 messages/ko.json의 menu 키다. useMenu가 번역해 셸에 넘긴다
// permission: 그 권한이 있는 사용자에게만 보인다 (없으면 모두). 숨길 뿐이고 화면·API는 따로 막는다
export type MenuLabel = keyof (typeof ko)["menu"]
export type MenuEntry = {
  label: MenuLabel
  href?: string
  icon?: LucideIcon
  permission?: string
  children?: MenuEntry[]
}

// moa: 셸 메뉴는 모두 서버 메뉴다. 관리 셸은 /menus/me, 사용자 셸은 /menus/user (specs/001-admin-menus FR-007, use-menu.ts)
//   홈·공지는 메뉴 관리의 사용자 메뉴로 옮겼다. 코드 메뉴는 두지 않는다
export const MENU: MenuEntry[] = [
  // @helpers:menu
]

// 셸이 그리는 메뉴: key는 고유값, label은 보일 글자 (번역했거나 서버가 준 이름)
export type MenuItem = {
  key: string
  label: string
  href?: string
  icon?: LucideIcon
  // 새 소식 점. 값은 화면 낭독기가 읽을 글자 (moa 006: "공지" 옆 새 공지 점, 키트로 옮길 것)
  badge?: string
  // moa 020: 수 배지 (알림 안 읽은 수). 0이면 넣지 않는다. 점(badge)과 따로다 (specs/020-ui-foundation research R7)
  count?: number
  // moa: 권한이 없어 들어갈 수 없다. 흐리게 자물쇠와 함께 보이고, 누르면 토스트만 띄운다 (001 FR-002, 2026-11-22)
  locked?: boolean
  children?: MenuItem[]
}

type Tree<T> = { href?: string; permission?: string; children?: T[] }

// 내 권한으로 볼 수 있는 메뉴만 남긴다. 하위 메뉴가 모두 빠지고 주소도 없는 묶음은 뺀다
export function visibleMenu<T extends Tree<T>>(menu: T[], has: (permission: string) => boolean): T[] {
  return menu.flatMap((item) => {
    if (item.permission && !has(item.permission)) return []
    if (!item.children) return [item]
    const children = visibleMenu(item.children, has)
    if (children.length === 0 && !item.href) return []
    return [{ ...item, children }]
  })
}

// menu.ts 정의 → 셸 메뉴. translate는 menu 키를 글자로 바꾼다
export function toMenuItems(entries: MenuEntry[], translate: (label: MenuLabel) => string): MenuItem[] {
  return entries.map((entry) => ({
    key: entry.label,
    label: translate(entry.label),
    href: entry.href,
    icon: entry.icon,
    children: entry.children && toMenuItems(entry.children, translate),
  }))
}

// 지금 화면이 이 메뉴(또는 하위 메뉴)인가. "/"는 정확히 같을 때만, 나머지는 하위 경로까지 포함한다
export function isActive(item: MenuItem, pathname: string): boolean {
  if (
    item.href &&
    (item.href === "/" ? pathname === "/" : pathname === item.href || pathname.startsWith(`${item.href}/`))
  )
    return true
  return item.children?.some((child) => isActive(child, pathname)) ?? false
}

// 메뉴가 가리키는 주소. 주소 없는 묶음은 첫 하위 메뉴 주소 (moa 020: 사용자 셸 메뉴 띠는 묶음도 링크 한 줄이다)
export function menuHref(item: MenuItem): string | undefined {
  return item.href ?? item.children?.map(menuHref).find(Boolean)
}

// 헤더에 보일 위치. 가장 깊이 맞는 메뉴 (맞는 메뉴가 없으면 undefined)
export function screenTitle(menu: MenuItem[], pathname: string): MenuItem | undefined {
  for (const item of menu) {
    if (!isActive(item, pathname)) continue
    return (item.children && screenTitle(item.children, pathname)) || item
  }
  return undefined
}

// moa 020: 메뉴 띠의 크루 목록 자리(내 파티·내 길드 칸)가 제목으로 쓰는 사용자 메뉴 주소 (2026-12-27, contracts/user-shell.md "메뉴 띠" 3)
export const MY_PARTY_PATH = "/my-party"
export const MY_GUILDS_PATH = "/my-guilds"
const SPACE_PATHS: readonly string[] = [MY_PARTY_PATH, MY_GUILDS_PATH]

// 고정 메뉴와 칸 제목 메뉴로 나눈다. 차례는 그대로다. 메뉴 띠·서랍·아래 탭 줄이 함께 쓴다
export function splitMenu(menu: MenuItem[]): { fixed: MenuItem[]; spaces: MenuItem[] } {
  const isSpace = (item: MenuItem) => !!item.href && SPACE_PATHS.includes(item.href)
  return { fixed: menu.filter((item) => !isSpace(item)), spaces: menu.filter(isSpace) }
}
