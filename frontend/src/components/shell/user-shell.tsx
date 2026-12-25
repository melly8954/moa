"use client"

import { usePathname } from "next/navigation"
import { SuspensionBanner } from "@/components/suspension/suspension-banner"
import { MoaShell } from "./moa/moa-shell"
import { useUserMenu } from "./use-menu"

// 사용자 셸: 020 메뉴 띠 셸, 관리 셸은 SidebarShell 그대로 (moa: specs/020-ui-foundation FR-005, FR-022)
//   메뉴는 서버 사용자 메뉴(/menus/user, specs/001-admin-menus FR-007). 푸터 줄은 두지 않는다(랜딩과 설정 화면에만, 020 FR-024, 2026-12-06)
//   곁줄 묶음은 각 기능 스펙이 정하면 그 기능 PR이 꽂는다. 지금은 없다 (020 research R8)
//   목록·표 화면과 홈·알림·내 파티·설정은 본문 열 대신 넓은 폭을 쓴다 (contracts/user-shell.md "넓은 화면", 2026-12-06 홈·알림·내 파티·설정·프로필 편집 더함)
//   프로필·탐색은 그 기능 PR이 더한다. 주소가 똑같을 때만 넓다. 글 읽는 화면(공지 본문, 문의 상세)은 읽기 좋은 본문 열 폭을 둔다
const WIDE_PATHS = [
  "/",
  "/recruit",
  "/notices",
  "/notifications",
  "/my-party",
  "/settings",
  "/account/profile",
  "/support",
  "/support/inquiries",
  // moa 024: 길드 찾기·내 길드
  "/guilds",
  "/my-guilds",
  // moa 015: 탐색 격자·내 숏폼
  "/explore",
  "/my-shorts",
]
// moa 024: 길드 화면은 채널 목록·채팅·길드원 목록을 나란히 두어 넓은 폭을 쓴다 (specs/024-guild 화면 "길드 화면")
const WIDE_PATTERNS = [/^\/guilds\/\d+$/]

export function UserShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname()
  const wide = WIDE_PATHS.includes(pathname) || WIDE_PATTERNS.some((pattern) => pattern.test(pathname))
  return (
    <MoaShell menu={useUserMenu()} aside={[]} wide={wide}>
      {/* moa 021: 읽기 전용 정지 띠. 본문 맨 위, 문서 흐름 안 (specs/021-member-suspension P9) */}
      <SuspensionBanner />
      {children}
    </MoaShell>
  )
}
