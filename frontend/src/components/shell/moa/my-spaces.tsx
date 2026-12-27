"use client"

import { useQuery, useQueryClient } from "@tanstack/react-query"
import { Compass, Crown, Gamepad2 } from "lucide-react"
import Link from "next/link"
import { usePathname } from "next/navigation"
import { useTranslations } from "next-intl"
import { api } from "@/api"
import { GuildAvatar } from "@/components/guild/guild-display"
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip"
import { cn } from "@/lib/utils"
import { useRealtimeSubscription } from "@/providers/realtime-provider"
import { useAuthStore } from "@/stores/auth"
import { MY_PARTY_PATH, type MenuItem } from "../menu"
import { CountBadge } from "./nav-band"

// 메뉴 띠의 크루 목록 자리: 내 파티·내 길드 칸 (moa: specs/020-ui-foundation FR-006, contracts/user-shell.md "메뉴 띠" 3, 2026-12-27)
//   디스코드의 서버 목록처럼 "찾는 곳"(고정 메뉴)과 "내 모임"을 나눈다
//   주소가 /my-party·/my-guilds인 사용자 메뉴를 고정 메뉴에서 빼고 칸 제목으로 쓴다. 메뉴 관리의 이름·켜기·순서를 그대로 따른다
//   데이터는 내 파티·내 길드 화면과 같은 쿼리 키라 함께 바뀐다. 개인 알림(초대·강퇴·해산 등)이 오면 다시 읽는다
//   compact: 768~1023px 메뉴 띠에서 이름을 숨기고 아바타만 보인다(이름은 aria-label과 툴팁)

// 지금 화면이 칸 안의 한 줄(내 파티 화면, 내 길드 화면)인지. 그때는 "모집"·"길드" 고정 메뉴를 고른 것으로 보이지 않는다
export function useActiveSpaceRow(): boolean {
  const pathname = usePathname()
  const { party, guilds } = useSpaceData()
  return (party != null && pathname === `/parties/${party.id}`) || guilds.some((g) => pathname === `/guilds/${g.id}`)
}

function useSpaceData() {
  const signedIn = useAuthStore((s) => s.status === "signedIn")
  const party = useQuery({ queryKey: ["parties", "me"], queryFn: api.v1.party.me, enabled: signedIn })
  const guilds = useQuery({ queryKey: ["guilds", "me"], queryFn: api.v1.guild.me, enabled: signedIn })
  return {
    party: party.data?.party ?? null,
    partyInvitations: party.data?.invitations?.length ?? 0,
    guilds: guilds.data?.guilds ?? [],
    guildInvitations: guilds.data?.invitations?.length ?? 0,
  }
}

export function MySpaces({
  spaces,
  compact = false,
  onNavigate,
}: {
  spaces: MenuItem[]
  compact?: boolean
  onNavigate?: () => void
}) {
  const t = useTranslations("shell.spaces")
  const queryClient = useQueryClient()
  const signedIn = useAuthStore((s) => s.status === "signedIn")
  const data = useSpaceData()
  useRealtimeSubscription<unknown>(signedIn && spaces.length > 0 ? "/user/queue/notifications" : null, () => {
    void queryClient.invalidateQueries({ queryKey: ["parties", "me"] })
    void queryClient.invalidateQueries({ queryKey: ["guilds", "me"] })
  })
  if (!signedIn || spaces.length === 0) return null

  return (
    <div className="-mx-3 mt-3 flex min-h-0 flex-1 flex-col gap-3 overflow-y-auto px-3 pb-2">
      {spaces.map((space) =>
        space.href === MY_PARTY_PATH ? (
          <Section key={space.key} item={space} count={data.partyInvitations} compact={compact} onNavigate={onNavigate}>
            {data.party ? (
              <Row
                href={`/parties/${data.party.id}`}
                label={data.party.title}
                meta={t("members", { count: data.party.memberCount, capacity: data.party.capacity })}
                avatar={<PartyAvatar title={data.party.title} />}
                compact={compact}
                onNavigate={onNavigate}
              />
            ) : (
              <Row
                href="/recruit"
                label={t("findParty")}
                avatar={<GhostAvatar icon={<Gamepad2 aria-hidden className="size-4" />} />}
                muted
                compact={compact}
                onNavigate={onNavigate}
              />
            )}
          </Section>
        ) : (
          <Section key={space.key} item={space} count={data.guildInvitations} compact={compact} onNavigate={onNavigate}>
            {data.guilds.map((guild) => (
              <Row
                key={guild.id}
                href={`/guilds/${guild.id}`}
                label={guild.name}
                avatar={<GuildAvatar name={guild.name} className="size-8 text-sm" />}
                mark={guild.myRole === "OWNER" ? <Crown aria-label={t("owner")} className="size-3.5" /> : undefined}
                compact={compact}
                onNavigate={onNavigate}
              />
            ))}
            <Row
              href="/guilds"
              label={t("findGuild")}
              avatar={<GhostAvatar icon={<Compass aria-hidden className="size-4" />} />}
              muted
              compact={compact}
              onNavigate={onNavigate}
            />
          </Section>
        ),
      )}
    </div>
  )
}

// 칸: 제목(그 화면으로 가는 링크, 받은 초대 수)과 줄들
function Section({
  item,
  count,
  compact,
  onNavigate,
  children,
}: {
  item: MenuItem
  count: number
  compact: boolean
  onNavigate?: () => void
  children: React.ReactNode
}) {
  const t = useTranslations("shell.spaces")
  const pathname = usePathname()
  const current = pathname === item.href
  const name = count > 0 ? `${item.label}, ${t("invitations", { count })}` : item.label
  return (
    <section aria-label={item.label} className="flex flex-col gap-0.5">
      {compact && <hr aria-hidden className="mx-2 mb-1 border-sidebar-border lg:hidden" />}
      <Link
        href={item.href!}
        onClick={onNavigate}
        aria-label={name}
        aria-current={current ? "page" : undefined}
        className={cn(
          "flex h-7 items-center justify-between gap-2 rounded-md px-3 text-meta font-medium text-muted-foreground hover:text-foreground",
          current && "text-foreground",
          compact && "sr-only lg:not-sr-only lg:flex lg:px-3",
        )}
      >
        <span className="truncate">{item.label}</span>
        {count > 0 && <CountBadge count={count} />}
      </Link>
      <ul className="flex flex-col gap-0.5">{children}</ul>
    </section>
  )
}

// 한 줄: 아바타, 이름, (인원 같은 덧말), (역할 표시). 지금 화면이면 옅은 바탕과 굵은 글자
function Row({
  href,
  label,
  meta,
  avatar,
  mark,
  muted = false,
  compact,
  onNavigate,
}: {
  href: string
  label: string
  meta?: string
  avatar: React.ReactNode
  mark?: React.ReactNode
  muted?: boolean
  compact: boolean
  onNavigate?: () => void
}) {
  const pathname = usePathname()
  const current = pathname === href
  const name = meta ? `${label}, ${meta}` : label
  const link = (
    <Link
      href={href}
      onClick={onNavigate}
      aria-label={name}
      aria-current={current ? "page" : undefined}
      className={cn(
        "group relative flex h-10 items-center gap-3 rounded-lg px-3 text-sm hover:bg-sidebar-accent hover:text-sidebar-accent-foreground",
        current && "bg-sidebar-accent font-semibold",
        muted && "text-muted-foreground",
        compact && "justify-center px-0 lg:justify-start lg:px-3",
      )}
    >
      {current && <i aria-hidden className="absolute top-2 bottom-2 -left-3 w-1 rounded-full bg-primary" />}
      {avatar}
      {/* not-sr-only가 줄바꿈 막기를 풀어 말줄임은 안쪽 칸이 맡는다 */}
      <span className={cn("min-w-0 flex-1", compact && "sr-only lg:not-sr-only")}>
        <span className="block truncate">{label}</span>
      </span>
      {meta && (
        <span className={cn("shrink-0 text-meta text-muted-foreground tabular-nums", compact && "hidden lg:inline")}>
          {meta}
        </span>
      )}
      {mark && <span className={cn("shrink-0 text-primary", compact && "hidden lg:inline")}>{mark}</span>}
    </Link>
  )
  return (
    <li>
      {compact ? (
        <Tooltip>
          <TooltipTrigger render={link} />
          <TooltipContent side="right" className="lg:hidden">
            {name}
          </TooltipContent>
        </Tooltip>
      ) : (
        link
      )}
    </li>
  )
}

// 내 파티 아바타: 제목 첫 글자, 초록 옅은 바탕(길드의 우드 바탕과 나눈다)
function PartyAvatar({ title }: { title: string }) {
  return (
    <span
      aria-hidden
      className="flex size-8 shrink-0 items-center justify-center rounded-xl bg-primary-soft text-sm font-semibold text-primary-soft-foreground"
    >
      {Array.from(title.trim())[0] ?? ""}
    </span>
  )
}

// 찾기 줄의 빈 아바타: 점선 테두리
function GhostAvatar({ icon }: { icon: React.ReactNode }) {
  return (
    <span
      aria-hidden
      className="flex size-8 shrink-0 items-center justify-center rounded-xl border border-dashed border-sidebar-border text-muted-foreground group-hover:border-foreground/30"
    >
      {icon}
    </span>
  )
}
