"use client"

import { useQuery, useQueryClient } from "@tanstack/react-query"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { toast } from "sonner"
import { api } from "@/api"
import { QueryState } from "@/components/kit/query-state"
import { Button } from "@/components/ui/button"
import { useErrorMessages } from "@/lib/error-messages"
import { formatDateTime } from "@/lib/format"
import type { GuildDetail, GuildJoinRequestItem } from "@/types/guild"
import { guildDetailKey, guildJoinRequestsKey } from "./use-guild"

// 신청 목록 (specs/024-guild US5-AC1·AC2). 길드장·운영진에게만, 승인 길드에서만 보인다
//   신청순으로 회원, 한마디, 신청 시각과 받기·거절. 새 신청은 개인 큐(JOIN_REQUESTS_CHANGED)로 다시 읽는다
export function GuildJoinRequests({ guild }: { guild: GuildDetail }) {
  const t = useTranslations("guild.requests")
  const requests = useQuery({
    queryKey: guildJoinRequestsKey(guild.id),
    queryFn: () => api.v1.guild.joinRequests(guild.id),
  })

  return (
    <section aria-labelledby="guild-requests" className="flex min-w-0 flex-col gap-2">
      <h2 id="guild-requests" className="text-meta font-medium text-muted-foreground">
        {t("title", { count: guild.pendingRequestCount ?? 0 })}
      </h2>
      <QueryState query={requests}>
        {(items) =>
          items.length === 0 ? (
            <p className="text-sm text-muted-foreground">{t("empty")}</p>
          ) : (
            <ul className="flex flex-col divide-y overflow-hidden rounded-xl border bg-card">
              {items.map((item) => (
                <RequestRow key={item.joinRequestId} guildId={guild.id} item={item} />
              ))}
            </ul>
          )
        }
      </QueryState>
    </section>
  )
}

function RequestRow({ guildId, item }: { guildId: number; item: GuildJoinRequestItem }) {
  const t = useTranslations("guild.requests")
  const queryClient = useQueryClient()
  const { describeError } = useErrorMessages()
  const [busy, setBusy] = useState(false)

  const decide = async (approve: boolean) => {
    setBusy(true)
    try {
      if (approve) {
        queryClient.setQueryData(guildDetailKey(guildId), await api.v1.guild.approve(guildId, item.joinRequestId))
        toast.success(t("approved", { name: item.user.displayName }))
      } else {
        await api.v1.guild.reject(guildId, item.joinRequestId)
        toast.success(t("rejected", { name: item.user.displayName }))
      }
    } catch (error) {
      toast.error(describeError(error).message)
    } finally {
      await queryClient.invalidateQueries({ queryKey: guildJoinRequestsKey(guildId) })
      setBusy(false)
    }
  }

  return (
    <li className="flex flex-col gap-2 px-3 py-2 text-sm">
      <div className="flex flex-wrap items-center gap-x-2">
        <span className="font-medium wrap-anywhere">{item.user.displayName}</span>
        <time className="text-meta text-muted-foreground tabular-nums" dateTime={item.appliedAt}>
          {formatDateTime(item.appliedAt)}
        </time>
      </div>
      {item.message && <p className="wrap-anywhere text-muted-foreground">{item.message}</p>}
      <div className="flex gap-2">
        <Button size="sm" variant="soft" disabled={busy} onClick={() => void decide(true)}>
          {t("approve")}
        </Button>
        <Button size="sm" variant="outline" disabled={busy} onClick={() => void decide(false)}>
          {t("reject")}
        </Button>
      </div>
    </li>
  )
}
