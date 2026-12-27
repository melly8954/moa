import type { PageRequest, PageResponse } from "@/types/api"
import type {
  GuildChannel,
  GuildDetail,
  GuildJoinRequestItem,
  GuildMessage,
  GuildMessagePage,
  GuildQuery,
  GuildRole,
  GuildSaveRequest,
  GuildSummary,
  MyGuilds,
} from "@/types/guild"
import { http } from "./client"

// 길드 (specs/024-guild contracts/guild-api.md)
//   api.v1.guild: 길드 찾기·길드 화면·가입과 신청·초대·채널과 채팅
const base = "/api/v1/guilds"

export const guildApi = {
  // 길드 찾기. 로그인 없이 연다. 공개·승인 길드만 길드원 많은 순
  search: (params?: GuildQuery & PageRequest) =>
    http.get<PageResponse<GuildSummary>>(base, { params, skipAuth: true }).then((res) => res.data),
  create: (data: GuildSaveRequest) => http.post<GuildDetail>(base, data).then((res) => res.data),
  // 내 길드: 속한 길드, 대기 신청, 받은 초대
  me: () => http.get<MyGuilds>(`${base}/me`).then((res) => res.data),
  // 길드 화면. 로그인 없이도 공개·승인 길드를 본다. 토큰이 있으면 실어 me.relation을 받는다
  get: (id: number) => http.get<GuildDetail>(`${base}/${id}`).then((res) => res.data),
  modify: (id: number, data: GuildSaveRequest) => http.put<GuildDetail>(`${base}/${id}`, data).then((res) => res.data),
  disband: (id: number) => http.delete<void>(`${base}/${id}`).then(() => undefined),
  // 길드원
  join: (id: number) => http.post<GuildDetail>(`${base}/${id}/members`).then((res) => res.data),
  leave: (id: number) => http.delete<void>(`${base}/${id}/members/me`).then(() => undefined),
  kick: (id: number, userId: number) => http.delete<void>(`${base}/${id}/members/${userId}`).then(() => undefined),
  changeRole: (id: number, userId: number, role: GuildRole) =>
    http.put<GuildDetail>(`${base}/${id}/members/${userId}/role`, { role }).then((res) => res.data),
  transferOwner: (id: number, userId: number) =>
    http.post<GuildDetail>(`${base}/${id}/owner`, { userId }).then((res) => res.data),
  // 가입 신청
  apply: (id: number, message: string) =>
    http.post<{ joinRequestId: number }>(`${base}/${id}/join-requests`, { message }).then((res) => res.data),
  joinRequests: (id: number) => http.get<GuildJoinRequestItem[]>(`${base}/${id}/join-requests`).then((res) => res.data),
  approve: (id: number, requestId: number) =>
    http.post<GuildDetail>(`${base}/${id}/join-requests/${requestId}/approve`).then((res) => res.data),
  reject: (id: number, requestId: number) =>
    http.post<void>(`${base}/${id}/join-requests/${requestId}/reject`).then(() => undefined),
  cancelApplication: (id: number) => http.delete<void>(`${base}/${id}/join-requests/me`).then(() => undefined),
  // 초대. 받은 초대 목록은 me()의 invitations다
  invite: (id: number, userId: number) =>
    http.post<{ invitationId: number }>(`${base}/${id}/invitations`, { userId }).then((res) => res.data),
  acceptInvitation: (invitationId: number) =>
    http.post<GuildDetail>(`${base}/invitations/${invitationId}/accept`).then((res) => res.data),
  declineInvitation: (invitationId: number) =>
    http.post<void>(`${base}/invitations/${invitationId}/decline`).then(() => undefined),
  // 채널
  createChannel: (id: number, name: string) =>
    http.post<GuildChannel>(`${base}/${id}/channels`, { name }).then((res) => res.data),
  renameChannel: (id: number, channelId: number, name: string) =>
    http.put<GuildChannel>(`${base}/${id}/channels/${channelId}`, { name }).then((res) => res.data),
  deleteChannel: (id: number, channelId: number) =>
    http.delete<void>(`${base}/${id}/channels/${channelId}`).then(() => undefined),
  // 채팅. before: 위로 올려 더 오래된 것, after: 다시 이은 뒤 빠진 것
  messages: (id: number, channelId: number, params?: { before?: number; after?: number; size?: number }) =>
    http.get<GuildMessagePage>(`${base}/${id}/channels/${channelId}/messages`, { params }).then((res) => res.data),
  sendMessage: (id: number, channelId: number, content: string) =>
    http.post<GuildMessage>(`${base}/${id}/channels/${channelId}/messages`, { content }).then((res) => res.data),
}
