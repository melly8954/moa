import { cookies } from "next/headers"
import { AccountShell } from "@/components/shell/app-shell"
import { readSessionHint } from "@/lib/session-hint"
import { AuthGate } from "@/providers/auth-gate"
import { ThemeArea } from "@/providers/theme-area"

// 계정 화면 (알림, 설정, 비밀번호 변경). 로그인을 확인하고 사용자에 맞는 셸로 감싼다 (specs/001-admin-menus FR-005)
// moa 020: 관리자 계정이면 관리 영역, 회원이면 사용자 영역. 첫 그림부터 맞게 서버에서 세션 표시 쿠키로 고른다
//   셸은 지금처럼 AccountShell이 내 정보의 계정 종류로 고른다 (specs/020-ui-foundation contracts/areas-and-routes.md)
export default async function AccountLayout({ children }: { children: React.ReactNode }) {
  const area = readSessionHint(await cookies()) === "admin" ? "admin" : "moa"
  return (
    <ThemeArea area={area}>
      <AuthGate>
        <AccountShell>{children}</AccountShell>
      </AuthGate>
    </ThemeArea>
  )
}
