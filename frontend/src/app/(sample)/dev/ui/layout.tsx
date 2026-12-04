import type { Metadata } from "next"
import { ThemeArea } from "@/providers/theme-area"
import { SampleShell } from "./sample-shell"

// 사용자 셸 견본 (/dev/ui). 사용자 영역이라 (dev) 묶음(관리 영역)과 따로 둔다 (moa: specs/020-ui-foundation research R16)
//   화면 모드 공급자는 한 화면에 하나만 둘 수 있어 (dev) 레이아웃 아래에 둘 수 없다
//   검색 엔진에 올리지 않는다. 운영 빌드에서는 page가 막는다
export const metadata: Metadata = { robots: { index: false, follow: false } }

export default function SampleLayout({ children }: { children: React.ReactNode }) {
  return (
    <ThemeArea area="moa">
      <SampleShell>{children}</SampleShell>
    </ThemeArea>
  )
}
