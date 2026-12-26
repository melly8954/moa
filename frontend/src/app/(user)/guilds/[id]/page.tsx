"use client"

import { notFound, useParams } from "next/navigation"
import { useTranslations } from "next-intl"
import { useCallback, useState } from "react"
import { toApiError } from "@/api/error"
import { CodeName } from "@/components/code/code-select"
import { GuildAvatar, GuildPolicyBadge, GuildRoleMark } from "@/components/guild/guild-display"
import { QueryState } from "@/components/kit/query-state"
import type { GuildDetail, GuildMessage } from "@/types/guild"
import { ChannelList } from "./channel-list"
import { GuildChat } from "./guild-chat"
import { GuildMembers } from "./guild-members"
import { JoinActions, MemberActions } from "./guild-actions"
import { GuildJoinRequests } from "./join-requests"
import { isGuildManager, isGuildMember, useGuild } from "./use-guild"
import { useGuildLive } from "./use-guild-live"

// 길드 화면 (specs/024-guild 화면 "길드 화면"). 로그인 없이도 공개·승인 길드를 본다
//   없는 길드·해산·비길드원의 초대 전용(R001)은 not-found로 보낸다
//   길드원: 왼쪽 채널 목록, 가운데 채팅, 오른쪽 길드원 목록(좁은 화면은 위아래로 쌓는다)
//   길드장·운영진: 회원 초대, 신청 목록(승인 길드), 채널 관리, 길드원 관리. 길드장: 정보 고치기, 해산
export default function GuildPage() {
  const id = Number(useParams<{ id: string }>().id)
  const guild = useGuild(id)
  const [channelId, setChannelId] = useState<number>()
  const [unread, setUnread] = useState<ReadonlySet<number>>(new Set())

  const firstChannel = guild.data?.channels[0]?.id
  const selected = guild.data?.channels.some((c) => c.id === channelId) ? channelId : firstChannel

  const onMessage = useCallback(
    (message: GuildMessage) => {
      if (message.channelId === selected) return
      setUnread((old) => (old.has(message.channelId) ? old : new Set(old).add(message.channelId)))
    },
    [selected],
  )
  useGuildLive(id, guild.data, onMessage)

  if (!Number.isInteger(id) || (guild.isError && toApiError(guild.error).code === "R001")) notFound()

  const select = (next: number) => {
    setChannelId(next)
    setUnread((old) => {
      if (!old.has(next)) return old
      const copy = new Set(old)
      copy.delete(next)
      return copy
    })
  }

  return (
    <article className="flex min-w-0 flex-col gap-6">
      <QueryState query={guild}>
        {(data) => <GuildView guild={data} selected={selected} unread={unread} onSelect={select} />}
      </QueryState>
    </article>
  )
}

function GuildView({
  guild,
  selected,
  unread,
  onSelect,
}: {
  guild: GuildDetail
  selected: number | undefined
  unread: ReadonlySet<number>
  onSelect: (channelId: number) => void
}) {
  const t = useTranslations("guild.detail")
  const member = isGuildMember(guild)
  const manager = isGuildManager(guild)
  const channel = guild.channels.find((c) => c.id === selected)

  return (
    <>
      <header className="flex flex-col gap-3 border-b pb-4">
        <div className="flex flex-wrap items-start gap-3">
          <GuildAvatar name={guild.name} className="size-12 text-xl" />
          <div className="flex min-w-0 flex-1 flex-col gap-1">
            <div className="flex flex-wrap items-center gap-2">
              <h1 className="text-xl font-semibold tracking-tight break-keep">{guild.name}</h1>
              <GuildPolicyBadge policy={guild.joinPolicy} />
              {member && <GuildRoleMark role={guild.me.relation as "OWNER" | "MANAGER" | "MEMBER"} withText />}
            </div>
            <p className="text-meta text-muted-foreground tabular-nums">
              {guild.gameCode ? <CodeName groupCode="GAME" code={guild.gameCode} /> : t("noGame")}
              {" / "}
              {t("memberCount", { count: guild.memberCount, capacity: guild.capacity })}
              {" / "}
              {t("owner", { name: guild.owner.displayName })}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {member ? <MemberActions guild={guild} /> : <JoinActions guild={guild} />}
          </div>
        </div>
        {guild.description && (
          <p className="text-sm wrap-anywhere whitespace-pre-wrap text-muted-foreground">{guild.description}</p>
        )}
      </header>

      {member && channel ? (
        <div className="grid min-w-0 gap-4 lg:grid-cols-[12rem_minmax(0,1fr)_16rem]">
          <ChannelList guild={guild} selectedId={channel.id} unread={unread} manager={manager} onSelect={onSelect} />
          <GuildChat guildId={guild.id} channel={channel} />
          <div className="flex min-w-0 flex-col gap-4">
            {manager && guild.joinPolicy === "APPROVAL" && <GuildJoinRequests guild={guild} />}
            <GuildMembers guild={guild} />
          </div>
        </div>
      ) : (
        <div className="flex flex-col gap-4">
          <p className="text-sm text-muted-foreground">{t("membersOnlyChat")}</p>
          <GuildMembers guild={guild} />
        </div>
      )}
    </>
  )
}
