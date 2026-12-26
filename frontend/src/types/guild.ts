// 길드 API의 응답·요청 (specs/024-guild contracts/guild-api.md). gen:api를 돌리면 생성 타입과 맞춘다
export type GuildJoinPolicy = "OPEN" | "APPROVAL" | "INVITE_ONLY"
export type GuildRole = "OWNER" | "MANAGER" | "MEMBER"
export type GuildRelation = "NONE" | "MEMBER" | "MANAGER" | "OWNER" | "PENDING" | "BANNED"
export type GuildSystemEvent = "JOINED" | "LEFT" | "KICKED" | "ROLE_CHANGED" | "OWNER_CHANGED"

export type GuildUser = { userId: number; displayName: string }

export type GuildSummary = {
  id: number
  name: string
  description: string
  gameCode: string | null
  joinPolicy: GuildJoinPolicy
  memberCount: number
  capacity: number
  owner: GuildUser
  myRole: GuildRole | null
  createdAt: string
}

export type GuildMember = GuildUser & { role: GuildRole; joinedAt: string }
export type GuildChannel = { id: number; name: string }

export type GuildDetail = Omit<GuildSummary, "myRole"> & {
  members: GuildMember[]
  channels: GuildChannel[]
  me: { relation: GuildRelation; joinRequestId: number | null }
  pendingRequestCount: number | null
}

export type GuildRef = { id: number; name: string; gameCode: string | null }

export type MyGuilds = {
  guilds: GuildSummary[]
  joinRequests: { joinRequestId: number; guild: GuildRef; appliedAt: string }[]
  invitations: { invitationId: number; guild: GuildRef; inviter: GuildUser; invitedAt: string; expiresAt: string }[]
}

export type GuildJoinRequestItem = { joinRequestId: number; user: GuildUser; message: string; appliedAt: string }

export type GuildMessage = {
  id: number
  channelId: number
  type: "CHAT" | "SYSTEM"
  sender: GuildUser | null
  content: string | null
  systemEvent: GuildSystemEvent | null
  subject: GuildUser | null
  sentAt: string
}

export type GuildMessagePage = { items: GuildMessage[]; hasMore: boolean }

export type GuildSaveRequest = {
  name: string
  description: string
  gameCode: string | null
  joinPolicy: GuildJoinPolicy
}

export type GuildQuery = { name?: string; gameCode?: string }

// 실시간 payload (contracts/guild-realtime.md)
export type GuildMembersChanged = { members: GuildMember[]; memberCount: number; ownerUserId: number }
export type GuildUpdated = Pick<GuildDetail, "name" | "description" | "gameCode" | "joinPolicy">
export type GuildChannelsChanged = { channels: GuildChannel[] }
