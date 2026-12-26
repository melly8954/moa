"use client"

import { useQueryClient } from "@tanstack/react-query"
import { useRouter } from "next/navigation"
import { useTranslations } from "next-intl"
import { toast } from "sonner"
import { type GuildEvent, useGuildChannel, useMyGuildQueue } from "@/lib/guild-realtime"
import { useMe } from "@/lib/me"
import { useRealtimeSubscription } from "@/providers/realtime-provider"
import type {
  GuildChannelsChanged,
  GuildDetail,
  GuildMembersChanged,
  GuildMessage,
  GuildRelation,
  GuildUpdated,
} from "@/types/guild"
import { appendGuildMessages, GUILDS_PATH, guildDetailKey, guildJoinRequestsKey, isGuildMember } from "./use-guild"

// 길드 화면의 실시간 반영 (contracts/guild-realtime.md "이벤트")
//   길드원일 때만 /topic/guilds/{id}를 구독한다. 아니면 null (막힌 구독이 알림과 함께 쓰는 연결을 끊을 수 있다)
//   MESSAGE: 그 채널 채팅 끝에 붙이고, 보지 않는 채널이면 onUnread로 새 메시지 표시를 붙인다 (FR-017)
//   MEMBERS_CHANGED·GUILD_UPDATED·CHANNELS_CHANGED: 길드 캐시를 고친다
//   GUILD_DISBANDED, 개인 KICKED: 알리고 길드 찾기로 보낸다. 해산은 길드장이 한 일이라 길드장 화면에는 알리지 않는다
//   개인 JOIN_REQUESTS_CHANGED: 신청 목록과 대기 신청 수를 다시 읽는다
//   신청 대기 중이면 개인 알림(승인·거절)이 올 때 길드 화면을 다시 읽는다
export function useGuildLive(id: number, guild: GuildDetail | undefined, onMessage: (message: GuildMessage) => void) {
  const t = useTranslations("guild.live")
  const router = useRouter()
  const queryClient = useQueryClient()
  const myId = useMe().data?.id
  const member = isGuildMember(guild)
  const relation = guild?.me.relation

  const leaveScreen = (message: string) => {
    toast.info(message)
    queryClient.removeQueries({ queryKey: guildDetailKey(id) })
    void queryClient.invalidateQueries({ queryKey: ["guilds"] })
    router.replace(GUILDS_PATH)
  }

  useGuildChannel(member ? id : null, (event: GuildEvent) => {
    if (event.guildId !== id) return
    switch (event.type) {
      case "MESSAGE": {
        const message = event.payload as GuildMessage
        appendGuildMessages(queryClient, id, message.channelId, [message])
        onMessage(message)
        return
      }
      case "MEMBERS_CHANGED": {
        const payload = event.payload as GuildMembersChanged
        const mine = payload.members.find((m) => m.userId === myId)
        if (myId != null && !mine) {
          void queryClient.invalidateQueries({ queryKey: guildDetailKey(id), exact: true })
          return
        }
        // 운영진이 되거나 내려가면 대기 신청 수·채널 관리 권한이 바뀌어 다시 읽는다
        const before = queryClient.getQueryData<GuildDetail>(guildDetailKey(id))?.me.relation
        if (mine && before && before !== mine.role) {
          void queryClient.invalidateQueries({ queryKey: guildDetailKey(id), exact: true })
        }
        queryClient.setQueryData<GuildDetail>(guildDetailKey(id), (old) =>
          old
            ? {
                ...old,
                members: payload.members,
                memberCount: payload.memberCount,
                owner: payload.members.find((m) => m.userId === payload.ownerUserId) ?? old.owner,
                me: { ...old.me, relation: (mine?.role ?? old.me.relation) as GuildRelation },
              }
            : old,
        )
        return
      }
      case "GUILD_UPDATED":
        queryClient.setQueryData<GuildDetail>(guildDetailKey(id), (old) =>
          old ? { ...old, ...(event.payload as GuildUpdated) } : old,
        )
        return
      case "CHANNELS_CHANGED":
        queryClient.setQueryData<GuildDetail>(guildDetailKey(id), (old) =>
          old ? { ...old, channels: (event.payload as GuildChannelsChanged).channels } : old,
        )
        return
      case "GUILD_DISBANDED":
        if (relation === "OWNER") return
        leaveScreen(t("disbanded"))
        return
      default:
        return
    }
  })

  useMyGuildQueue((event: GuildEvent) => {
    if (event.guildId !== id) return
    if (event.type === "KICKED") leaveScreen(t("kicked"))
    if (event.type === "JOIN_REQUESTS_CHANGED") {
      const pendingCount = (event.payload as { pendingCount: number }).pendingCount
      queryClient.setQueryData<GuildDetail>(guildDetailKey(id), (old) =>
        old ? { ...old, pendingRequestCount: pendingCount } : old,
      )
      void queryClient.invalidateQueries({ queryKey: guildJoinRequestsKey(id) })
    }
  })

  useRealtimeSubscription<unknown>(relation === "PENDING" ? "/user/queue/notifications" : null, () => {
    void queryClient.invalidateQueries({ queryKey: guildDetailKey(id), exact: true })
  })
}
