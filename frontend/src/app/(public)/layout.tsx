import { ThemeArea } from "@/providers/theme-area"

// 로그인하지 않아도 보는 화면 (로그인 등). 셸 없이 내용만 화면 가운데에 둔다
// moa 020: 사용자 영역 (specs/020-ui-foundation contracts/areas-and-routes.md)
export default function PublicLayout({ children }: { children: React.ReactNode }) {
  return (
    <ThemeArea area="moa">
      <main className="flex min-h-svh flex-col items-center justify-center p-4">{children}</main>
    </ThemeArea>
  )
}
