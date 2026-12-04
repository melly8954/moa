"use client"

import { Ellipsis, KeyRound, LogIn, LogOut, SlidersHorizontal, UserRound } from "lucide-react"
import Link from "next/link"
import { usePathname } from "next/navigation"
import { useTranslations } from "next-intl"
import { AvatarImage } from "@/components/profile/avatar-image"
import { useMyProfile } from "@/components/profile/profile-query"
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu"
import { useMe } from "@/lib/me"
import { PASSWORD_PATH, PROFILE_PATH, SETTINGS_PATH, signInPath } from "@/lib/next-path"
import { cn } from "@/lib/utils"
import { useAuthStore } from "@/stores/auth"
import { useSignOut } from "../use-sign-out"

// 프로필 줄 (moa: specs/020-ui-foundation FR-023, US2-AC8, design-system.md 6.2절)
//   로그인함: 아바타, 닉네임, 태그, 더보기 표시. 줄 전체가 메뉴 단추이고 메뉴는 위로 연다
//     메뉴: 내 프로필, 설정, (비밀번호가 있는 계정만) 비밀번호 변경, 로그아웃
//     비밀번호 변경은 예전 계정 줄에만 있던 길이라 함께 옮겼다 (010 US2-AC3: 소셜 계정은 숨김)
//   로그인 안 함: 로그인 단추 (돌아올 주소 = 지금 주소)
//   위 메뉴와 선·바탕 차이를 두지 않는다(MUST NOT). 계정 줄의 벨·톱니 단추는 두지 않는다 (알림은 메뉴의 "알림")
//   compact: 768~1023px 메뉴 띠에서는 아바타만. avatarOnly: 767px 이하 머리 줄(늘 아바타만)
export function ProfileRow({
  compact = false,
  avatarOnly = false,
  onNavigate,
}: {
  compact?: boolean
  avatarOnly?: boolean
  onNavigate?: () => void
}) {
  const t = useTranslations("shell")
  const pathname = usePathname()
  const status = useAuthStore((s) => s.status)
  const me = useMe().data
  const profile = useMyProfile(me?.mypageAllowed === true).data
  const signOut = useSignOut()
  const row = cn(
    "flex w-full items-center gap-3 rounded-lg px-3 text-left hover:bg-sidebar-accent hover:text-sidebar-accent-foreground",
    compact && "justify-center px-0 lg:justify-start lg:px-3",
    avatarOnly && "size-10 justify-center px-0",
  )
  const label = cn(compact && "sr-only lg:not-sr-only", avatarOnly && "sr-only")

  if (status !== "signedIn") {
    if (status === "unknown") return <div aria-hidden className={avatarOnly ? "size-10" : "h-16"} />
    return (
      <Link
        href={signInPath(pathname)}
        className={cn(row, !avatarOnly && "h-12")}
        aria-label={t("signIn")}
        onClick={onNavigate}
      >
        <LogIn aria-hidden className="size-6 shrink-0" />
        <span className={cn("text-base", label)}>{t("signIn")}</span>
      </Link>
    )
  }

  const name = me?.name ?? t("account")
  const tag = profile?.nicknameTag ? `#${profile.nicknameTag}` : undefined
  return (
    <DropdownMenu>
      <DropdownMenuTrigger className={cn(row, !avatarOnly && "h-16")} aria-label={t("profileMenu.open", { name })}>
        <AvatarImage avatar={me?.avatar} className={avatarOnly ? "size-8" : "size-10"} />
        <span className={cn("flex min-w-0 flex-1 flex-col", label)}>
          <span className="truncate text-sm font-bold">{name}</span>
          {tag && <span className="truncate font-mono text-meta text-muted-foreground">{tag}</span>}
        </span>
        <Ellipsis
          aria-hidden
          className={cn("size-4 shrink-0 text-muted-foreground", compact && "hidden lg:block", avatarOnly && "hidden")}
        />
      </DropdownMenuTrigger>
      <DropdownMenuContent
        side={avatarOnly ? "bottom" : "top"}
        align={avatarOnly ? "end" : "start"}
        className="min-w-52"
      >
        {me?.mypageAllowed && (
          <DropdownMenuItem render={<Link href={PROFILE_PATH} onClick={onNavigate} />}>
            <UserRound />
            {t("profileMenu.profile")}
          </DropdownMenuItem>
        )}
        <DropdownMenuItem render={<Link href={SETTINGS_PATH} onClick={onNavigate} />}>
          <SlidersHorizontal />
          {t("profileMenu.settings")}
        </DropdownMenuItem>
        {me?.hasPassword && (
          <DropdownMenuItem render={<Link href={PASSWORD_PATH} onClick={onNavigate} />}>
            <KeyRound />
            {t("changePassword")}
          </DropdownMenuItem>
        )}
        <DropdownMenuSeparator />
        <DropdownMenuItem onClick={() => void signOut()}>
          <LogOut />
          {t("profileMenu.signOut")}
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
