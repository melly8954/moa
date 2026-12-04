"use client"

import { ThemeProvider } from "next-themes"
import { Toaster } from "@/components/ui/sonner"

// 셸 영역마다 화면 모드를 따로 둔다 (moa: specs/020-ui-foundation FR-026, FR-022, research R2. 키트로 옮길 것)
//   moa: 사용자 화면. 저장 이름 moa-theme, 기본 어둡게. data-ui="moa" 표시 요소를 그려 theme.css의 사용자 화면 값을 켠다 (research R1)
//   admin: 관리 셸. 저장 이름 theme(예전 이름 그대로라 관리자가 고른 값이 남는다), 기본 기기 설정. 표시 요소가 없다
// next-themes는 겹친 공급자를 무시한다(안쪽은 자식만 그린다). 그래서 한 화면에 ThemeArea는 하나다. 라우트 묶음 레이아웃이 감싼다
// Toaster는 화면 모드를 읽으므로 공급자 안에 둔다
export type UiArea = "moa" | "admin"

const AREA = {
  moa: { storageKey: "moa-theme", defaultTheme: "dark" },
  admin: { storageKey: "theme", defaultTheme: "system" },
} as const

export function ThemeArea({ area, children }: { area: UiArea; children: React.ReactNode }) {
  const { storageKey, defaultTheme } = AREA[area]
  return (
    <ThemeProvider
      attribute="class"
      storageKey={storageKey}
      defaultTheme={defaultTheme}
      enableSystem
      disableTransitionOnChange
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
