"use client"

import { useTranslations } from "next-intl"
import type { MenuItem } from "../menu"
import { Aside, type AsideModule } from "./aside"
import { BodyHeader } from "./body-header"
import { MobileHeader, MobileTabBar } from "./mobile-nav"
import { NavBand } from "./nav-band"

export type { AsideModule } from "./aside"

// 사용자 셸 틀: 메뉴 띠 + 남은 공간 가운데의 본문 열(+ 곁줄) (moa: specs/020-ui-foundation FR-005·FR-007, contracts/user-shell.md "틀"·"폭별 배치")
//   1280px 이상: 메뉴 띠(아이콘과 이름) + 본문 열 + 곁줄(묶음이 있을 때)
//   1024~1279px: 곁줄 없음. 768~1023px: 메뉴 띠가 아이콘만. 767px 이하: 머리 줄 + 아래 탭 줄 + 서랍
//   본문 열은 넓어져도 폭이 그대로이고 양쪽 여백만 는다
//   폭은 모든 화면이 같은 --content-max-width 하나다. 화면마다 폭을 고르지 않는다 (2026-12-27, contracts/user-shell.md "폭별 배치")
//   곁줄이 있으면 본문 열과 곁줄이 이 폭을 나눠 쓴다(바깥 폭은 그대로)
//   보이고 숨기는 것은 CSS 폭 클래스로만 정한다. 서버 그림과 첫 클라이언트 그림이 같다 (research R6)
//   footer: 본문 열 맨 아래. 본문이 짧으면 화면 맨 아래에 붙는다
export function MoaShell({
  menu,
  aside = [],
  footer,
  children,
}: {
  menu: MenuItem[]
  aside?: AsideModule[]
  footer?: React.ReactNode
  children: React.ReactNode
}) {
  const t = useTranslations("shell")
  const showAside = aside.length > 0
  return (
    <div className="flex min-h-svh bg-background">
      {/* 주소 조각 이동만으로는 브라우저·빌드에 따라 포커스가 본문으로 가지 않아 직접 옮긴다(href는 스크립트 없이도 쓰게 둔다) */}
      <a
        href="#main"
        onClick={() => document.getElementById("main")?.focus()}
        className="sr-only z-50 rounded-lg bg-popover px-3 py-2 text-sm focus:not-sr-only focus:fixed focus:top-2 focus:left-2"
      >
        {t("skipToMain")}
      </a>
      <NavBand menu={menu} />
      <div className="flex min-w-0 flex-1 justify-center">
        <div className="flex w-full max-w-(--content-max-width) min-w-0 gap-(--content-gap)">
          <div className="flex min-h-svh w-full min-w-0 flex-1 flex-col pb-[calc(var(--tabbar-height)+env(safe-area-inset-bottom))] md:pb-0 lg:border-x">
            <MobileHeader menu={menu} />
            <BodyHeader menu={menu} />
            {/* min-w-0: 넓은 표가 본문을 늘리지 않고 표 안에서 가로로 넘기게 한다 */}
            <main id="main" tabIndex={-1} className="flex min-w-0 flex-1 flex-col gap-(--page-gap) p-(--page-padding)">
              {children}
            </main>
            {footer && <div className="mt-auto">{footer}</div>}
          </div>
          {showAside && <Aside modules={aside} />}
        </div>
      </div>
      <MobileTabBar menu={menu} />
    </div>
  )
}
