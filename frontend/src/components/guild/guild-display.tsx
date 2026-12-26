"use client"

import { Crown, Shield } from "lucide-react"
import Link from "next/link"
import { useTranslations } from "next-intl"
import { CodeName } from "@/components/code/code-select"
import { Badge } from "@/components/ui/badge"
import { cn } from "@/lib/utils"
import type { GuildJoinPolicy, GuildRole, GuildSummary } from "@/types/guild"

// 길드 표시 조각 (길드 찾기, 길드 화면, 내 길드가 함께 쓴다)

export function GuildPolicyBadge({ policy }: { policy: GuildJoinPolicy }) {
  const t = useTranslations("guild.policy")
  return (
    <Badge variant="secondary" className={cn(policy === "OPEN" && "bg-primary-soft text-primary-soft-foreground")}>
      {t(policy)}
    </Badge>
  )
}

// 모임 아바타: 이름 첫 글자 (specs/020-ui-foundation "모임 아바타"). 길드 그림은 두지 않는다 (spec.md Assumptions)
export function GuildAvatar({ name, className }: { name: string; className?: string }) {
  return (
    <span
      aria-hidden
      className={cn(
        "flex size-10 shrink-0 items-center justify-center rounded-xl bg-wood text-base font-medium text-wood-foreground",
        className,
      )}
    >
      {Array.from(name.trim())[0] ?? ""}
    </span>
  )
}

// 역할 표시: 길드장은 왕관, 운영진은 방패. 길드원은 표시하지 않는다
export function GuildRoleMark({ role, withText = false }: { role: GuildRole; withText?: boolean }) {
  const t = useTranslations("guild.role")
  if (role === "MEMBER") return withText ? <span className="text-muted-foreground">{t(role)}</span> : null
  const Icon = role === "OWNER" ? Crown : Shield
  return (
    <span className="flex items-center gap-1 text-primary">
      <Icon className="size-4" aria-hidden />
      <span className={withText ? "text-sm" : "sr-only"}>{t(role)}</span>
    </span>
  )
}

// 길드 찾기 카드: 이름, 주 게임, 소개 두 줄, 길드원 수/상한, 참가 방식. 누르면 길드 화면
export function GuildCard({ guild }: { guild: GuildSummary }) {
  const t = useTranslations("guild.card")
  return (
    <Link
      href={`/guilds/${guild.id}`}
      className="flex h-full flex-col gap-3 rounded-xl border bg-card p-4 outline-none hover:bg-muted/50 focus-visible:ring-3 focus-visible:ring-ring/50"
    >
      <div className="flex items-start gap-3">
        <GuildAvatar name={guild.name} />
        <div className="flex min-w-0 flex-1 flex-col">
          <span className="truncate font-medium break-keep">{guild.name}</span>
          <span className="text-meta text-muted-foreground">
            {guild.gameCode ? <CodeName groupCode="GAME" code={guild.gameCode} /> : t("noGame")}
          </span>
        </div>
        <GuildPolicyBadge policy={guild.joinPolicy} />
      </div>
      <p className="line-clamp-2 min-h-10 text-sm wrap-anywhere text-muted-foreground">
        {guild.description || t("noDescription")}
      </p>
      <p className="mt-auto text-meta text-muted-foreground tabular-nums">
        {t("members", { count: guild.memberCount, capacity: guild.capacity })}
      </p>
    </Link>
  )
}
