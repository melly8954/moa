"use client"

import { ThemeProvider } from "next-themes"
import { Toaster } from "@/components/ui/sonner"

// 셸 영역마다 화면 모드를 따로 둔다 (moa: specs/020-ui-foundation FR-026, FR-022, research R2. 키트로 옮길 것)
//   moa: 사용자 화면. 저장 이름 moa-theme, 기본 밝게(2026-12-10). data-ui="moa" 표시 요소를 그려 theme.css의 사용자 화면 값을 켠다 (research R1)
//   admin: 관리 셸. 저장 이름 theme(예전 이름 그대로라 관리자가 고른 값이 남는다), 기본 기기 설정. 표시 요소가 없다
// next-themes는 겹친 공급자를 무시한다(안쪽은 자식만 그린다). 그래서 한 화면에 ThemeArea는 하나다. 라우트 묶음 레이아웃이 감싼다
// Toaster는 화면 모드를 읽으므로 공급자 안에 둔다
export type UiArea = "moa" | "admin"

const AREA = {
  moa: { storageKey: "moa-theme", defaultTheme: "light" },
  admin: { storageKey: "theme", defaultTheme: "system" },
} as const

// 영역 레이아웃은 영역을 오갈 때 클라이언트에서 다시 그려진다. 그때 공급자가 그리는 <script>를 React 19가 오류로 알린다
//   서버가 그린 스크립트만 실행되면 된다(첫 화면 깜빡임 막기). 클라이언트에서는 실행되지 않으니 데이터 종류로 둔다
//   next-themes가 이 스크립트에 suppressHydrationWarning을 달아 두어 서버·클라이언트 값이 달라도 된다
const SCRIPT_PROPS = typeof window === "undefined" ? undefined : ({ type: "application/json" } as const)

export function ThemeArea({ area, children }: { area: UiArea; children: React.ReactNode }) {
  const { storageKey, defaultTheme } = AREA[area]
  return (
    <ThemeProvider
      attribute="class"
      storageKey={storageKey}
      defaultTheme={defaultTheme}
      enableSystem
      disableTransitionOnChange
      scriptProps={SCRIPT_PROPS}
    >
      {area === "moa" ? (
        <div data-ui="moa" className="contents">
          {children}
        </div>
      ) : (
        children
      )}
      <Toaster richColors position="bottom-right" />
    </ThemeProvider>
  )
}
