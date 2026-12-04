"use client"

import Link from "next/link"
import { usePathname } from "next/navigation"
import { useTranslations } from "next-intl"
import { cn } from "@/lib/utils"
import { isActive, type MenuItem } from "../menu"

// 본문 머리 줄의 탭 (moa: specs/020-ui-foundation contracts/user-shell.md "본문 머리 줄")
//   지금 1단계 메뉴에 하위 메뉴가 있으면 같은 폭으로 나뉜 탭. 고른 탭은 시그널 밑줄 3px(모서리 없음)과 aria-current
//   하위 메뉴가 없으면 아무것도 그리지 않는다. 화면 제목(h1)은 각 화면의 PageHeader가 둔다(화면마다 h1 하나, FR-014)
export function BodyHeader({ menu }: { menu: MenuItem[] }) {
  const t = useTranslations("shell")
  const pathname = usePathname()
  const parent = menu.find((item) => isActive(item, pathname))
  const tabs = parent?.children?.filter((child) => child.href && !child.locked)
  if (!parent || !tabs?.length) return null
  return (
    <nav
      aria-label={t("tabs", { name: parent.label })}
      className="sticky top-(--header-height) z-10 flex border-b bg-background md:top-0"
    >
      {tabs.map((tab) => {
        const current = isActive(tab, pathname)
        return (
          <Link
            key={tab.key}
            href={tab.href!}
            aria-current={current ? "page" : undefined}
            className={cn(
              "relative flex h-12 flex-1 items-center justify-center px-3 text-sm break-keep text-muted-foreground hover:bg-accent hover:text-accent-foreground",
              current && "font-bold text-foreground",
            )}
          >
            {tab.label}
            {current && <i aria-hidden className="absolute inset-x-3 bottom-0 h-[3px] bg-signal-strong" />}
          </Link>
        )
      })}
    </nav>
  )
}
