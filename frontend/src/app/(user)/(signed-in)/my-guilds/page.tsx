"use client"

import { Castle } from "lucide-react"
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import Link from "next/link"
import { useRouter } from "next/navigation"
import { useTranslations } from "next-intl"
import { toast } from "sonner"
import { api } from "@/api"
import { CodeName } from "@/components/code/code-select"
import { GuildAvatar, GuildRoleMark } from "@/components/guild/guild-display"
import { confirm } from "@/components/kit/confirm-dialog"
import { LinkButton } from "@/components/kit/link-button"
import { PageHeader } from "@/components/kit/page-header"
import { QueryState } from "@/components/kit/query-state"
import { Button } from "@/components/ui/button"
import { Empty, EmptyContent, EmptyDescription, EmptyHeader, EmptyMedia } from "@/components/ui/empty"
import { useErrorMessages } from "@/lib/error-messages"
import { formatDateTime } from "@/lib/format"
import { useRealtimeSubscription } from "@/providers/realtime-provider"
import type { GuildSummary, MyGuilds } from "@/types/guild"

// 내 길드 (specs/024-guild US4·US7, 화면 "내 길드")
//   받은 초대(맨 위, 받은 순): 길드 이름, 게임, 초대한 회원, 받은 시각, 수락·거절
//   속한 길드: 이름, 게임, 내 역할, 길드원 수. 누르면 길드 화면
//   대기 중인 신청: 길드 이름, 신청 시각, 신청 취소
//   모두 없으면 길드 찾기로 가는 길. 새 초대·승인은 개인 알림이 올 때 다시 읽는다
export default function MyGuildsPage() {
  const t = useTranslations("guild.mine")
  const queryClient = useQueryClient()
  const mine = useQuery({ queryKey: ["guilds", "me"], queryFn: api.v1.guild.me })
  useRealtimeSubscription<unknown>("/user/queue/notifications", () => {
    void queryClient.invalidateQueries({ queryKey: ["guilds", "me"] })
  })

  return (
    <div className="flex flex-col gap-(--page-gap)">
      <PageHeader title={t("title")} description={t("description")} />
      <QueryState query={mine}>
        {({ guilds, joinRequests, invitations }) =>
          guilds.length === 0 && joinRequests.length === 0 && invitations.length === 0 ? (
            <Empty>
              <EmptyHeader>
                <EmptyMedia variant="icon">
                  <Castle aria-hidden />
                </EmptyMedia>
                <EmptyDescription>{t("empty")}</EmptyDescription>
              </EmptyHeader>
              <EmptyContent>
                <LinkButton href="/guilds">{t("toGuilds")}</LinkButton>
              </EmptyContent>
            </Empty>
          ) : (
            <>
              {invitations.length > 0 && (
                <section className="flex flex-col gap-2" aria-labelledby="my-guild-invitations">
                  <h2 id="my-guild-invitations" className="font-medium">
                    {t("invitations")}
                  </h2>
                  <ul className="flex flex-col divide-y overflow-hidden rounded-xl border bg-card">
                    {invitations.map((invitation) => (
                      <InvitationRow key={invitation.invitationId} invitation={invitation} />
                    ))}
                  </ul>
                </section>
              )}
              {guilds.length > 0 && (
                <section className="flex flex-col gap-2" aria-labelledby="my-guild-list">
                  <h2 id="my-guild-list" className="font-medium">
                    {t("guilds", { count: guilds.length })}
                  </h2>
                  <ul className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
                    {guilds.map((guild) => (
                      <li key={guild.id}>
                        <MyGuildCard guild={guild} />
                      </li>
                    ))}
                  </ul>
                </section>
              )}
              {joinRequests.length > 0 && (
                <section className="flex flex-col gap-2" aria-labelledby="my-guild-requests">
                  <h2 id="my-guild-requests" className="font-medium">
                    {t("pendingRequests")}
                  </h2>
                  <ul className="flex flex-col divide-y overflow-hidden rounded-xl border bg-card">
                    {joinRequests.map((request) => (
                      <JoinRequestRow key={request.joinRequestId} request={request} />
                    ))}
                  </ul>
                </section>
              )}
            </>
          )
        }
      </QueryState>
    </div>
  )
}

function MyGuildCard({ guild }: { guild: GuildSummary }) {
  const t = useTranslations("guild.mine")
  return (
    <Link
      href={`/guilds/${guild.id}`}
      className="flex items-center gap-3 rounded-xl border bg-card p-4 outline-none hover:bg-muted/50 focus-visible:ring-3 focus-visible:ring-ring/50"
    >
      <GuildAvatar name={guild.name} />
      <span className="flex min-w-0 flex-1 flex-col gap-0.5">
        <span className="truncate font-medium">{guild.name}</span>
        <span className="text-meta text-muted-foreground tabular-nums">
          {guild.gameCode ? <CodeName groupCode="GAME" code={guild.gameCode} /> : t("noGame")}
          {" / "}
          {t("members", { count: guild.memberCount, capacity: guild.capacity })}
        </span>
      </span>
      {guild.myRole && <GuildRoleMark role={guild.myRole} withText />}
    </Link>
  )
}

function JoinRequestRow({ request }: { request: MyGuilds["joinRequests"][number] }) {
  const t = useTranslations("guild.mine")
  const queryClient = useQueryClient()
  const { describeError } = useErrorMessages()
  const cancel = useMutation({
    mutationFn: () => api.v1.guild.cancelApplication(request.guild.id),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ["guilds"] })
      toast.success(t("cancelled"))
    },
    onError: (error) => toast.error(describeError(error).message),
  })
  return (
    <li className="flex flex-wrap items-center justify-between gap-2 p-3 text-sm">
      <div className="flex min-w-0 flex-col gap-0.5">
        <LinkButton href={`/guilds/${request.guild.id}`} variant="link" className="h-auto justify-start p-0">
          <span className="truncate">{request.guild.name}</span>
        </LinkButton>
        <span className="text-muted-foreground">
          {request.guild.gameCode && (
            <>
              <CodeName groupCode="GAME" code={request.guild.gameCode} />
              {" · "}
            </>
          )}
          <time dateTime={request.appliedAt}>{formatDateTime(request.appliedAt)}</time>
        </span>
      </div>
      <Button
        variant="outline"
        size="sm"
        disabled={cancel.isPending}
        onClick={async () => {
          if (await confirm({ title: t("cancelTitle", { name: request.guild.name }), confirmLabel: t("cancel") }))
            cancel.mutate()
        }}
      >
        {t("cancel")}
      </Button>
    </li>
  )
}

function InvitationRow({ invitation }: { invitation: MyGuilds["invitations"][number] }) {
  const t = useTranslations("guild.mine")
  const router = useRouter()
  const queryClient = useQueryClient()
  const { describeError } = useErrorMessages()
  const accept = useMutation({
    mutationFn: () => api.v1.guild.acceptInvitation(invitation.invitationId),
    onSuccess: async (guild) => {
      await queryClient.invalidateQueries({ queryKey: ["guilds"] })
      toast.success(t("accepted", { name: guild.name }))
      router.push(`/guilds/${guild.id}`)
    },
    onError: async (error) => {
      toast.error(describeError(error).message)
      await queryClient.invalidateQueries({ queryKey: ["guilds", "me"] })
    },
  })
  const decline = useMutation({
    mutationFn: () => api.v1.guild.declineInvitation(invitation.invitationId),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ["guilds", "me"] })
      toast.success(t("declined"))
    },
    onError: (error) => toast.error(describeError(error).message),
  })
  const busy = accept.isPending || decline.isPending

  return (
    <li className="flex flex-wrap items-center justify-between gap-2 p-3 text-sm">
      <div className="flex min-w-0 flex-col gap-0.5">
        <span className="truncate font-medium">{invitation.guild.name}</span>
        <span className="text-muted-foreground">
          {invitation.guild.gameCode && (
            <>
              <CodeName groupCode="GAME" code={invitation.guild.gameCode} />
              {" · "}
            </>
          )}
          {t("invitedBy", { name: invitation.inviter.displayName })}
          {" · "}
          <time dateTime={invitation.invitedAt}>{formatDateTime(invitation.invitedAt)}</time>
        </span>
      </div>
      <div className="flex gap-2">
        <Button size="sm" variant="soft" disabled={busy} onClick={() => accept.mutate()}>
          {t("accept")}
        </Button>
        <Button size="sm" variant="outline" disabled={busy} onClick={() => decline.mutate()}>
          {t("decline")}
        </Button>
      </div>
    </li>
  )
}
