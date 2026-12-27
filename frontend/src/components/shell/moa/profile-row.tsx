"use client"

import { Film, LifeBuoy, Settings } from "lucide-react"
import Link from "next/link"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { LinkButton } from "@/components/kit/link-button"
import { AvatarImage } from "@/components/profile/avatar-image"
import { useMyProfile } from "@/components/profile/profile-query"
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover"
import { useMe } from "@/lib/me"
import { PROFILE_PATH, SETTINGS_PATH } from "@/lib/next-path"
import { cn } from "@/lib/utils"
import { useAuthStore } from "@/stores/auth"

// 프로필 줄 (moa: specs/020-ui-foundation FR-023, US2-AC8, design-system.md 6.2절)
//   아바타, 닉네임, 태그 부분을 누르면 작은 프로필 카드가 위로 열린다. 카드에는 아바타·닉네임·태그, "프로필 편집" 단추,
//   내 숏폼·고객센터 줄이 있다 (2026-12-27: 홈 머리 줄·설정 화면에 흩어져 있던 내 것을 모은다. 인스타그램의 내 게시물 자리)
//   오른쪽 끝 톱니는 설정 화면으로 간다. 비밀번호 변경·로그아웃은 설정 화면에 있다 (2026-12-06 사용자 결정)
//   셸은 로그인한 회원만 본다(FR-025). 로그인을 확인하는 동안은 자리만 둔다
//   위 메뉴와 선·바탕 차이를 두지 않는다(MUST NOT). 알림은 고정 메뉴의 "알림"이다
//   compact: 768~1023px 메뉴 띠(아바타 아래에 톱니). avatarOnly: 767px 이하 머리 줄(아바타만, 설정은 서랍의 프로필 줄 톱니)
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
  const status = useAuthStore((s) => s.status)
  const me = useMe().data
  const profile = useMyProfile(me?.mypageAllowed === true).data
  const [open, setOpen] = useState(false)

  if (status !== "signedIn") return <div aria-hidden className={avatarOnly ? "size-10" : "h-16"} />

  const name = me?.name ?? t("account")
  const tag = profile?.nicknameTag ? `#${profile.nicknameTag}` : undefined
  const label = cn(compact && "sr-only lg:not-sr-only", avatarOnly && "sr-only")

  const card = (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger
        className={cn(
          "flex w-full items-center gap-3 rounded-xl px-3 text-left hover:bg-sidebar-accent hover:text-sidebar-accent-foreground",
          !avatarOnly && "h-16",
          compact && "justify-center px-0 lg:justify-start lg:px-3",
          avatarOnly && "size-10 justify-center px-0",
        )}
        aria-label={t("profileCard.open", { name })}
      >
        <AvatarImage avatar={me?.avatar} className={avatarOnly ? "size-8" : "size-10"} />
        <span className={cn("flex min-w-0 flex-1 flex-col", label)}>
          <span className="truncate text-sm font-bold">{name}</span>
          {tag && <span className="truncate text-meta text-muted-foreground">{tag}</span>}
        </span>
      </PopoverTrigger>
      <PopoverContent
        side={avatarOnly ? "bottom" : "top"}
        align={avatarOnly ? "end" : "start"}
        className="w-64 gap-4 p-4"
        aria-label={t("profileCard.title", { name })}
      >
        <div className="flex items-center gap-3">
          <AvatarImage avatar={me?.avatar} className="size-14" />
          <div className="flex min-w-0 flex-col">
            <span className="truncate text-base font-bold">{name}</span>
            {tag && <span className="truncate text-meta text-muted-foreground">{tag}</span>}
          </div>
        </div>
        {me?.mypageAllowed && (
          <LinkButton
            href={PROFILE_PATH}
            variant="outline"
            className="w-full"
            onClick={() => {
              setOpen(false)
              onNavigate?.()
            }}
          >
            {t("profileCard.edit")}
          </LinkButton>
        )}
        <ul className="-mx-2 flex flex-col">
          {[
            { href: "/my-shorts", label: t("profileCard.myShorts"), Icon: Film },
            { href: "/support", label: t("profileCard.support"), Icon: LifeBuoy },
          ].map(({ href, label, Icon }) => (
            <li key={href}>
              <Link
                href={href}
                onClick={() => {
                  setOpen(false)
                  onNavigate?.()
                }}
                className="flex h-10 items-center gap-3 rounded-lg px-2 text-sm hover:bg-accent hover:text-accent-foreground"
              >
                <Icon aria-hidden className="size-4 text-muted-foreground" />
                {label}
              </Link>
            </li>
          ))}
        </ul>
      </PopoverContent>
    </Popover>
  )
  if (avatarOnly) return card
  return (
    <div className={cn("flex items-center gap-1", compact && "flex-col lg:flex-row")}>
      <div className="w-full min-w-0 flex-1">{card}</div>
      <Link
        href={SETTINGS_PATH}
        onClick={onNavigate}
        aria-label={t("openSettings")}
        className="flex size-10 shrink-0 items-center justify-center rounded-lg text-muted-foreground hover:bg-sidebar-accent hover:text-sidebar-accent-foreground"
      >
        <Settings aria-hidden className="size-5" />
      </Link>
    </div>
  )
}
