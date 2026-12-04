"use client"

import { usePathname } from "next/navigation"
import { LegalFooter } from "@/components/legal/legal-footer"
import { MoaShell } from "./moa/moa-shell"
import { useUserMenu } from "./use-menu"

// 사용자 셸: 020 메뉴 띠 셸, 관리 셸은 SidebarShell 그대로 (moa: specs/020-ui-foundation FR-005, FR-022)
//   메뉴는 서버 사용자 메뉴(/menus/user, specs/001-admin-menus FR-007). 본문 맨 아래에 푸터 줄 (012 FR-004, 020 FR-024)
//   곁줄 묶음은 각 기능 스펙이 정하면 그 기능 PR이 꽂는다. 지금은 없다 (020 research R8)
//   목록·표 화면은 본문 열 대신 넓은 폭을 쓴다 (contracts/user-shell.md "넓은 화면"). 프로필·탐색은 그 기능 PR이 더한다
//   주소가 똑같을 때만 넓다. 글 읽는 화면(공지 본문, 문의 상세)은 읽기 좋은 본문 열 폭을 둔다
const WIDE_PATHS = ["/recruit", "/notices", "/support", "/support/inquiries"]

export function UserShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname()
  const wide = WIDE_PATHS.includes(pathname)
  return (
    <MoaShell menu={useUserMenu()} aside={[]} footer={<LegalFooter />} wide={wide}>
      {children}
    </MoaShell>
  )
}
