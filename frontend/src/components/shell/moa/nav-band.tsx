"use client"

import { Lock } from "lucide-react"
import Link from "next/link"
import { usePathname } from "next/navigation"
import { useTranslations } from "next-intl"
import { toast } from "sonner"
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip"
import { SITE } from "@/lib/site"
import { cn } from "@/lib/utils"
import { isActive, menuHref, splitMenu, type MenuItem } from "../menu"
import { MySpaces, useActiveSpaceRow } from "./my-spaces"
import { ProfileRow } from "./profile-row"

// 메뉴 띠 (moa: specs/020-ui-foundation FR-005·FR-006, contracts/user-shell.md "메뉴 띠", design-system.md 6.2절)
//   위에서부터 표지, 고정 메뉴, 크루 목록 자리(내 파티·내 길드 칸, 2026-12-27), 프로필 줄. 높이가 모자라면 칸이 먼저 스크롤되고 그래도 넘치면 띠 전체가 스크롤된다
//   1024px 이상은 아이콘과 이름, 768~1023px은 아이콘만(이름은 aria-label과 툴팁). 767px 이하는 그리지 않는다(MobileNav)
//   보이고 숨기는 것은 CSS 폭 클래스로만 한다 (research R6)
export function NavBand({ menu }: { menu: MenuItem[] }) {
  const t = useTranslations("shell")
  return (
    <nav
      aria-label={t("nav")}
      className="sticky top-0 hidden h-svh w-(--nav-width-compact) shrink-0 flex-col overflow-y-auto border-r border-sidebar-border bg-sidebar px-3 py-2 text-sidebar-foreground md:flex lg:w-(--nav-width)"
    >
      <NavContent menu={menu} compact />
    </nav>
  )
}

// 메뉴 띠 안쪽. 서랍(767px 이하)도 같은 내용을 이름과 함께 그린다
//   compact: 768~1023px에서 이름을 숨긴다 (메뉴 띠만)
export function NavContent({
  menu,
  compact = false,
  onNavigate,
}: {
  menu: MenuItem[]
  compact?: boolean
  onNavigate?: () => void
}) {
  const { fixed, spaces } = splitMenu(menu)
  // 내 파티·내 길드 줄을 보고 있으면 "모집"·"길드" 고정 메뉴는 고른 것으로 보이지 않는다(한 화면에 고른 줄 하나)
  const inSpace = useActiveSpaceRow()
  return (
    <>
      <NavBrand compact={compact} onNavigate={onNavigate} />
      <ul className="flex shrink-0 flex-col gap-0.5">
        {fixed.map((item) => (
          <li key={item.key}>
            <NavLink item={item} compact={compact} onNavigate={onNavigate} suppressActive={inSpace} />
          </li>
        ))}
      </ul>
      {/* 크루 목록 자리: 이 칸만 flex-1 min-h-0 overflow-y-auto (design-system.md 6.2절) */}
      <MySpaces spaces={spaces} compact={compact} onNavigate={onNavigate} />
      <div className="mt-auto shrink-0 pt-2">
        <ProfileRow compact={compact} onNavigate={onNavigate} />
      </div>
    </>
  )
}

// 표지 moa. 첫 화면으로 간다
export function NavBrand({ compact = false, onNavigate }: { compact?: boolean; onNavigate?: () => void }) {
  return (
    <Link
      href="/"
      onClick={onNavigate}
      className={cn(
        "flex h-12 shrink-0 items-center rounded-lg px-3 text-xl font-extrabold tracking-tight",
        compact && "justify-center px-0 lg:justify-start lg:px-3",
      )}
    >
      {SITE.name}
    </Link>
  )
}

// 메뉴 한 줄. 지금 화면이면 옅은 바탕·굵은 글자·초록 아이콘과 aria-current (design-system.md 4.3절)
//   잠긴 메뉴(권한 없음)는 흐리게 자물쇠와 함께, 누르면 토스트만 (001 FR-002, SidebarShell과 같다)
function NavLink({
  item,
  compact,
  onNavigate,
  suppressActive = false,
}: {
  item: MenuItem
  compact: boolean
  onNavigate?: () => void
  suppressActive?: boolean
}) {
  const t = useTranslations("shell")
  const pathname = usePathname()
  // 아래 칸의 줄과 주소가 겹치는 상위 메뉴(/guilds ⊃ /guilds/1)는 그 줄을 볼 때 고르지 않는다. 메뉴 주소와 꼭 같을 때만 고른다
  const current = !item.locked && (suppressActive ? pathname === item.href : isActive(item, pathname))
  const extra = [
    item.badge,
    item.count ? t("unreadCount", { count: item.count }) : undefined,
    item.locked && t("locked"),
  ]
    .filter(Boolean)
    .join(", ")
  const name = extra ? `${item.label}, ${extra}` : item.label
  const className = cn(
    "relative flex h-12 w-full items-center gap-4 rounded-lg px-3 text-base hover:bg-sidebar-accent hover:text-sidebar-accent-foreground",
    current && "bg-sidebar-accent font-semibold",
    item.locked && "text-muted-foreground",
    compact && "justify-center rounded-xl px-0 lg:justify-start lg:rounded-lg lg:px-3",
  )
  const body = (
    <>
      <span className={cn("relative shrink-0", current && "text-primary")}>
        {item.icon && <item.icon aria-hidden className="size-6" strokeWidth={current ? 2.5 : 2} />}
        {item.count ? (
          <CountBadge count={item.count} className="absolute -top-1.5 -right-2.5" />
        ) : (
          item.badge && <i aria-hidden className="absolute -top-0.5 -right-0.5 size-2 rounded-full bg-primary" />
        )}
      </span>
      <span className={cn("min-w-0 flex-1 truncate text-left", compact && "sr-only lg:not-sr-only")}>{item.label}</span>
      {item.locked && <Lock aria-hidden className={cn("size-3.5 shrink-0", compact && "hidden lg:block")} />}
    </>
  )
  const element = item.locked ? (
    <button type="button" aria-label={name} className={className} onClick={() => toast.error(t("noAccess"))}>
      {body}
    </button>
  ) : (
    <Link
      href={menuHref(item) ?? "/"}
      aria-label={name}
      aria-current={current ? "page" : undefined}
      className={className}
      onClick={onNavigate}
    >
      {body}
    </Link>
  )
  if (!compact) return element
  // 아이콘만 보이는 폭(768~1023px)에서만 이름을 툴팁으로 보인다
  return (
    <Tooltip>
      <TooltipTrigger render={element} />
      <TooltipContent side="right" className="lg:hidden">
        {name}
      </TooltipContent>
    </Tooltip>
  )
}

// 수 배지 (design-system.md 7장). 99를 넘으면 99+. 화면 읽기 도구에는 메뉴 이름이 수를 함께 읽는다
export function CountBadge({ count, className }: { count: number; className?: string }) {
  return (
    <span
      aria-hidden
      className={cn(
        "h-5 min-w-5 rounded-full bg-primary px-1.5 text-center text-xs leading-5 font-semibold text-primary-foreground tabular-nums",
        className,
      )}
    >
      {count > 99 ? "99+" : count}
    </span>
  )
}
