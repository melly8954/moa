import { describe, expect, it } from "vitest"
import {
  type MenuEntry,
  type MenuItem,
  screenTitle,
  splitMenu,
  toMenuItems,
  visibleMenu,
} from "@/components/shell/menu"

// 메뉴 label은 messages/ko.json의 menu 키다. 테스트는 아무 키나 써도 되게 형을 느슨히 둔다
const entry = (label: string, rest: Partial<MenuEntry> = {}) => ({ label, ...rest }) as MenuEntry

const menu = [
  entry("home", { href: "/" }),
  entry("admin", {
    children: [
      entry("codes", { href: "/admin/codes", permission: "CODE_MANAGE" }),
      entry("roles", { href: "/admin/roles", permission: "ROLE_MANAGE" }),
    ],
  }),
  entry("report", { href: "/report", permission: "REPORT_VIEW" }),
]

describe("권한으로 메뉴 거르기", () => {
  it("권한이 있는 메뉴만 남긴다", () => {
    const visible = visibleMenu(menu, (key) => key === "CODE_MANAGE")
    expect(visible.map((m) => m.label)).toEqual(["home", "admin"])
    expect(visible[1].children?.map((m) => m.label)).toEqual(["codes"])
  })

  it("하위 메뉴가 모두 빠진 묶음은 뺀다", () => {
    expect(visibleMenu(menu, () => false).map((m) => m.label)).toEqual(["home"])
  })
})

describe("셸 메뉴로 바꾸기", () => {
  const items = toMenuItems(menu, (label) => `[${label}]`)

  it("key는 정의의 label, label은 번역한 글자", () => {
    expect(items[1]).toMatchObject({ key: "admin", label: "[admin]" })
    expect(items[1].children?.[0]).toMatchObject({ key: "codes", label: "[codes]", href: "/admin/codes" })
  })

  it("헤더 위치는 가장 깊이 맞는 메뉴", () => {
    expect(screenTitle(items, "/admin/codes/1")?.label).toBe("[codes]")
    expect(screenTitle(items, "/nowhere")).toBeUndefined()
  })
})

// moa 020: 메뉴 띠의 내 파티·내 길드 칸 (2026-12-27)
describe("splitMenu", () => {
  const item = (key: string, href?: string): MenuItem => ({ key, label: key, href })

  it("주소가 /my-party·/my-guilds인 메뉴는 칸 제목으로 빼고, 나머지 차례는 그대로 둔다", () => {
    const menu = [item("홈", "/"), item("내 파티", "/my-party"), item("길드", "/guilds"), item("내 길드", "/my-guilds")]
    const { fixed, spaces } = splitMenu(menu)
    expect(fixed.map((m) => m.key)).toEqual(["홈", "길드"])
    expect(spaces.map((m) => m.key)).toEqual(["내 파티", "내 길드"])
  })

  it("메뉴 관리에서 두 메뉴를 끄면 칸이 없다", () => {
    expect(splitMenu([item("홈", "/"), item("묶음")]).spaces).toEqual([])
  })
})
