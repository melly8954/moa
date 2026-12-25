import { useRealtimeSubscription } from "@/providers/realtime-provider"

// 길드 실시간 이벤트 (specs/024-guild contracts/guild-realtime.md "이벤트")
//   모양은 { type, guildId, payload, occurredAt }이다. 커밋 뒤에만 온다
export type GuildEventType =
  | "MESSAGE"
  | "MEMBERS_CHANGED"
  | "GUILD_UPDATED"
  | "CHANNELS_CHANGED"
  | "GUILD_DISBANDED"
  | "KICKED"
  | "JOIN_REQUESTS_CHANGED"

export type GuildEvent<P = unknown> = {
  type: GuildEventType
  guildId: number
  payload: P
  occurredAt: string
}

// 길드 주소 구독. 길드원이 아니면 guildId에 null을 넘겨 구독하지 않는다 (막힌 구독은 알림과 함께 쓰는 연결을 끊을 수 있다)
export function useGuildChannel(guildId: number | null, onEvent: (event: GuildEvent) => void) {
  useRealtimeSubscription<GuildEvent>(guildId == null ? null : `/topic/guilds/${guildId}`, onEvent)
}

// 나에게만 오는 길드 일 (내보내짐, 길드장·운영진에게 오는 신청 변화)
export function useMyGuildQueue(onEvent: (event: GuildEvent) => void) {
  useRealtimeSubscription<GuildEvent>("/user/queue/guilds", onEvent)
}
