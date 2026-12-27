"use client"

import { Menu, X } from "lucide-react"
import Link from "next/link"
import { usePathname } from "next/navigation"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { Sheet, SheetClose, SheetContent, SheetTitle } from "@/components/ui/sheet"
import { SITE } from "@/lib/site"
import { cn } from "@/lib/utils"
import { isActive, menuHref, screenTitle, splitMenu, type MenuItem } from "../menu"
import { CountBadge, NavContent } from "./nav-band"
import { ProfileRow } from "./profile-row"

// 767px 이하의 머리 줄·아래 탭 줄·서랍 (moa: specs/020-ui-foundation FR-005, contracts/user-shell.md "767px 이하")
//   머리 줄: 표지, 지금 화면 이름, 내 아바타(프로필 줄과 같은 메뉴) 또는 로그인
//   아래 탭 줄: 고정 메뉴 앞 넷 + "더보기". 더보기는 서랍(메뉴 띠 전체)을 연다
//   서랍 열림만 클라이언트 상태다. 메뉴를 고르면 닫힌다. 보이고 숨기는 것은 CSS 폭 클래스로만 (research R6)
const TAB_COUNT = 4

export function MobileHeader({ menu }: { menu: MenuItem[] }) {
  const pathname = usePathname()
  const title = screenTitle(menu, pathname)?.label
  return (
    <header className="sticky top-0 z-20 flex h-(--header-height) shrink-0 items-center gap-3 border-b bg-background px-(--page-padding) md:hidden">
      <Link href="/" className="text-xl font-extrabold tracking-tight">
        {SITE.name}
      </Link>
      {title && <span className="min-w-0 flex-1 truncate text-sm font-medium text-muted-foreground">{title}</span>}
      <div className="ml-auto shrink-0">
        <ProfileRow avatarOnly />
      </div>
    </header>
  )
}

export function MobileTabBar({ menu }: { menu: MenuItem[] }) {
  const t = useTranslations("shell")
  const pathname = usePathname()
  const [open, setOpen] = useState(false)
  // 내 파티·내 길드는 칸 제목이라 탭에 두지 않는다. 서랍의 크루 목록 자리에 있다 (2026-12-27)
  const tabs = splitMenu(menu)
    .fixed.filter((item) => menuHref(item) && !item.locked)
    .slice(0, TAB_COUNT)
  const tab = "relative flex flex-1 flex-col items-center justify-center gap-0.5 text-xs"
  return (
    <>
      <nav
        aria-label={t("tabbar")}
        className="fixed inset-x-0 bottom-0 z-20 flex h-[calc(var(--tabbar-height)+env(safe-area-inset-bottom))] border-t bg-background pb-[env(safe-area-inset-bottom)] md:hidden"
      >
        {tabs.map((item) => {
          const current = isActive(item, pathname)
          const extra = [item.badge, item.count ? t("unreadCount", { count: item.count }) : undefined]
            .filter(Boolean)
            .join(", ")
          return (
            <Link
              key={item.key}
              href={menuHref(item)!}
              aria-current={current ? "page" : undefined}
              aria-label={extra ? `${item.label}, ${extra}` : item.label}
              className={cn(tab, current ? "font-semibold text-primary" : "text-muted-foreground")}
            >
              {current && <i aria-hidden className="absolute inset-x-3 top-0 h-0.5 bg-primary" />}
              <span className="relative">
                {item.icon && <item.icon aria-hidden className="size-6" strokeWidth={current ? 2.5 : 2} />}
                {item.count ? (
                  <CountBadge count={item.count} className="absolute -top-1.5 -right-2.5" />
                ) : (
                  item.badge && (
                    <i aria-hidden className="absolute -top-0.5 -right-0.5 size-2 rounded-full bg-primary" />
                  )
                )}
              </span>
              <span className="max-w-full truncate px-1">{item.label}</span>
            </Link>
          )
        })}
        <button type="button" className={cn(tab, "text-muted-foreground")} onClick={() => setOpen(true)}>
          <Menu aria-hidden className="size-6" />
          <span>{t("more")}</span>
        </button>
      </nav>
      <Sheet open={open} onOpenChange={setOpen}>
        <SheetContent
          side="left"
          showCloseButton={false}
          className="w-(--nav-width) max-w-[85vw] gap-0 bg-sidebar px-3 py-2 text-sidebar-foreground motion-reduce:transition-none"
        >
          <SheetTitle className="sr-only">{t("nav")}</SheetTitle>
          <nav aria-label={t("nav")} className="flex min-h-0 flex-1 flex-col overflow-y-auto">
            <NavContent menu={menu} onNavigate={() => setOpen(false)} />
          </nav>
          <SheetClose
            aria-label={t("closeDrawer")}
            className="absolute top-3 right-3 flex size-8 items-center justify-center rounded-lg hover:bg-sidebar-accent"
          >
            <X aria-hidden className="size-4" />
          </SheetClose>
        </SheetContent>
      </Sheet>
    </>
  )
}
