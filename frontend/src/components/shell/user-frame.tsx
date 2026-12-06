"use client"

import { AuthGate } from "@/providers/auth-gate"
import { MemberOnly } from "./member-only"
import { UserShell } from "./user-shell"

// 사용자 셸 화면의 틀: 로그인 확인 + 관리자 계정 막기 + 사용자 셸 (moa: specs/020-ui-foundation research R3)
//   moa 020 (2026-12-06): 로그인하지 않으면 랜딩만 본다(FR-025). 셸 화면은 모두 로그인이 필요하고, 안 되면 AuthGate가 랜딩으로 보낸다
//   (user) 레이아웃과, 로그인한 회원에게 `/`가 그리는 홈(PR 2)이 함께 쓴다
//   화면 모드 영역(ThemeArea)은 부르는 쪽이 감싼다. 공급자는 한 화면에 하나만 둘 수 있다
export function UserFrame({ children }: { children: React.ReactNode }) {
  return (
    <AuthGate>
      <MemberOnly>
        <UserShell>{children}</UserShell>
      </MemberOnly>
    </AuthGate>
  )
}
