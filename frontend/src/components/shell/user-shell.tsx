"use client"

import { SuspensionBanner } from "@/components/suspension/suspension-banner"
import { MoaShell } from "./moa/moa-shell"
import { useUserMenu } from "./use-menu"

// 사용자 셸: 020 메뉴 띠 셸, 관리 셸은 SidebarShell 그대로 (moa: specs/020-ui-foundation FR-005, FR-022)
//   메뉴는 서버 사용자 메뉴(/menus/user, specs/001-admin-menus FR-007). 푸터 줄은 두지 않는다(랜딩과 설정 화면에만, 020 FR-024, 2026-12-06)
//   곁줄 묶음은 각 기능 스펙이 정하면 그 기능 PR이 꽂는다. 지금은 없다 (020 research R8)
//   본문 폭은 모든 화면이 같다. 주소를 보고 폭을 고르지 않으므로 새 화면도 따로 정할 것이 없다 (020 Session 2026-12-27)
export function UserShell({ children }: { children: React.ReactNode }) {
  return (
    <MoaShell menu={useUserMenu()} aside={[]}>
      {/* moa 021: 읽기 전용 정지 띠. 본문 맨 위, 문서 흐름 안 (specs/021-member-suspension P9) */}
      <SuspensionBanner />
      {children}
    </MoaShell>
  )
}
