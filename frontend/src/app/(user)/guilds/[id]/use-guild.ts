"use client"

import { type QueryClient, useQuery, useQueryClient } from "@tanstack/react-query"
import { api } from "@/api"
import { toApiError } from "@/api/error"
import { useAuthStore } from "@/stores/auth"
import type { GuildDetail, GuildMessage, GuildRelation } from "@/types/guild"

// 길드 화면의 쿼리 키. 모두 ["guilds"]로 시작해 다시 이어질 때 RealtimeProvider가 다시 읽는다 (US3-AC7)
export const guildDetailKey = (id: number) => ["guilds", "detail", id] as const
export const guildMessagesKey = (id: number, channelId: number) =>
  ["guilds", "detail", id, "messages", channelId] as const
export const guildJoinRequestsKey = (id: number) => ["guilds", "detail", id, "join-requests"] as const

export const GUILDS_PATH = "/guilds"
export const MESSAGE_PAGE_SIZE = 50

// 채널 채팅 캐시. 오래된 것이 앞이다. hasOlder면 위로 올려 before로 더 불러온다
export type GuildChatCache = { items: GuildMessage[]; hasOlder: boolean }

const MEMBER_RELATIONS: GuildRelation[] = ["MEMBER", "MANAGER", "OWNER"]

export function isGuildMember(guild: GuildDetail | undefined) {
  return !!guild && MEMBER_RELATIONS.includes(guild.me.relation)
}

export function isGuildManager(guild: GuildDetail | undefined) {
  return guild?.me.relation === "MANAGER" || guild?.me.relation === "OWNER"
}

// 길드 화면. 로그인 확인이 끝난 뒤에 부른다 (me.relation이 로그인 여부에 따라 다르다)
//   없는 길드·해산·비길드원의 초대 전용(R001)은 다시 시도하지 않는다
export function useGuild(id: number) {
  const status = useAuthStore((s) => s.status)
  return useQuery({
    queryKey: guildDetailKey(id),
    queryFn: () => api.v1.guild.get(id),
    enabled: Number.isInteger(id) && status !== "unknown",
    retry: (count, error) => toApiError(error).code !== "R001" && count < 2,
  })
}

// 새 메시지를 그 채널 캐시 끝에 붙인다. 이미 있는 id는 건너뛴다 (실시간과 보내기 응답이 겹칠 수 있다)
//   캐시가 없으면(아직 안 연 채널) 붙이지 않는다. 열 때 서버에서 읽는다
export function appendGuildMessages(queryClient: QueryClient, id: number, channelId: number, messages: GuildMessage[]) {
  queryClient.setQueryData<GuildChatCache>(guildMessagesKey(id, channelId), (old) => {
    if (!old) return old
    const known = new Set(old.items.map((m) => m.id))
    const fresh = messages.filter((m) => !known.has(m.id))
    if (fresh.length === 0) return old
    return { ...old, items: [...old.items, ...fresh].sort((a, b) => a.id - b.id) }
  })
}

// 채널 채팅. 처음에는 마지막 50개를 받는다
//   캐시가 이미 있으면(다시 이어져 다시 읽을 때) 마지막 id 뒤의 것만 after로 채워 붙인다 (US3-AC7)
export function useGuildMessages(id: number, channelId: number) {
  const queryClient = useQueryClient()
  return useQuery({
    queryKey: guildMessagesKey(id, channelId),
    staleTime: Infinity,
    queryFn: async (): Promise<GuildChatCache> => {
      const old = queryClient.getQueryData<GuildChatCache>(guildMessagesKey(id, channelId))
      const last = old?.items.at(-1)
      if (!old || !last) {
        const page = await api.v1.guild.messages(id, channelId, { size: MESSAGE_PAGE_SIZE })
        return { items: page.items, hasOlder: page.hasMore }
      }
      const fresh: GuildMessage[] = []
      let after = last.id
      for (;;) {
        const page = await api.v1.guild.messages(id, channelId, { after, size: MESSAGE_PAGE_SIZE })
        fresh.push(...page.items)
        const tail = page.items.at(-1)
        if (!page.hasMore || !tail) break
        after = tail.id
      }
      const known = new Set(old.items.map((m) => m.id))
      return { ...old, items: [...old.items, ...fresh.filter((m) => !known.has(m.id))] }
    },
  })
}

// 위로 올렸을 때 더 오래된 50개를 앞에 붙인다
export async function loadOlderGuildMessages(queryClient: QueryClient, id: number, channelId: number) {
  const key = guildMessagesKey(id, channelId)
  const old = queryClient.getQueryData<GuildChatCache>(key)
  const first = old?.items[0]
  if (!old || !first || !old.hasOlder) return
  const page = await api.v1.guild.messages(id, channelId, { before: first.id, size: MESSAGE_PAGE_SIZE })
  queryClient.setQueryData<GuildChatCache>(key, (current) => {
    if (!current) return current
    const known = new Set(current.items.map((m) => m.id))
    return { items: [...page.items.filter((m) => !known.has(m.id)), ...current.items], hasOlder: page.hasMore }
  })
}
