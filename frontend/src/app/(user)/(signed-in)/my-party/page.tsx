"use client"

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { Users } from "lucide-react"
import { useRouter } from "next/navigation"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { toast } from "sonner"
import { api } from "@/api"
import { CodeName } from "@/components/code/code-select"
import { confirm } from "@/components/kit/confirm-dialog"
import { LinkButton } from "@/components/kit/link-button"
import { PageHeader } from "@/components/kit/page-header"
import { QueryState } from "@/components/kit/query-state"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "@/components/ui/card"
import { Empty, EmptyContent, EmptyDescription, EmptyHeader } from "@/components/ui/empty"
import { useErrorMessages } from "@/lib/error-messages"
import { formatDateTime } from "@/lib/format"
import { positionGroupOf } from "@/lib/schemas/party"
import { useRealtimeSubscription } from "@/providers/realtime-provider"
import type { MyPartyInvitation, MyPartyJoinRequest, PartyDetail } from "@/types/party"
import { JoinDialog, needsJoinDialog } from "@/app/(user)/parties/[id]/join-dialog"

// 내 파티 (specs/008-party US8, 화면 "내 파티", T038)
//   속한 파티: 카드(게임, 제목, 내 역할, 인원)와 파티 화면 버튼
//   대기 중인 신청: 신청순으로 파티 이름, 고른 포지션, 신청 시각, "신청 취소"
//   받은 초대(US11): 맨 위에 받은 순으로 파티 이름, 게임, 초대한 회원, 받은 시각, 수락·거절. 포지션·티어 조건이 있으면 수락이 참가 창을 연다
//   모두 없으면 모집 페이지로 가는 길. 새 초대는 개인 알림이 올 때 다시 읽는다
export default function MyPartyPage() {
  const t = useTranslations("party.myParty")
  const queryClient = useQueryClient()
  const myParty = useQuery({ queryKey: ["parties", "me"], queryFn: api.v1.party.me })
  useRealtimeSubscription<unknown>("/user/queue/notifications", () => {
    void queryClient.invalidateQueries({ queryKey: ["parties", "me"] })
  })

  return (
    <div className="flex flex-col gap-(--page-gap)">
      <PageHeader title={t("title")} description={t("description")} />
      <QueryState query={myParty}>
        {({ party, joinRequests, invitations }) =>
          !party && joinRequests.length === 0 && invitations.length === 0 ? (
            <Empty>
              <EmptyHeader>
                <EmptyDescription>{t("empty")}</EmptyDescription>
              </EmptyHeader>
              <EmptyContent>
                <LinkButton href="/recruit">{t("toRecruit")}</LinkButton>
              </EmptyContent>
            </Empty>
          ) : (
            <>
              {invitations.length > 0 && (
                <section className="flex flex-col gap-2" aria-labelledby="my-party-invitations">
                  <h2 id="my-party-invitations" className="font-medium">
                    {t("invitations")}
                  </h2>
                  <ul className="flex flex-col divide-y overflow-hidden rounded-xl border bg-card">
                    {invitations.map((invitation) => (
                      <InvitationRow key={invitation.invitationId} invitation={invitation} />
                    ))}
                  </ul>
                </section>
              )}
              {party && (
                <section className="flex flex-col gap-2" aria-labelledby="my-party-current">
                  <h2 id="my-party-current" className="font-medium">
                    {t("current")}
                  </h2>
                  <Card>
                    <CardHeader>
                      <CardDescription>
                        <CodeName groupCode="GAME" code={party.gameCode} />
                      </CardDescription>
                      <CardTitle className="break-words">{party.title}</CardTitle>
                    </CardHeader>
                    <CardContent className="flex flex-wrap items-center gap-2 text-sm">
                      <Badge variant={party.myRole === "HOST" ? "default" : "secondary"}>
                        {t(`role.${party.myRole}`)}
                      </Badge>
                      <span className="flex items-center gap-1 tabular-nums">
                        <Users className="size-4" aria-hidden />
                        <span className="sr-only">{t("members")}</span>
                        {party.memberCount}/{party.capacity}
                      </span>
                    </CardContent>
                    <CardFooter>
                      <LinkButton href={`/parties/${party.id}`}>{t("openParty")}</LinkButton>
                    </CardFooter>
                  </Card>
                </section>
              )}
              {joinRequests.length > 0 && (
                <section className="flex flex-col gap-2" aria-labelledby="my-party-requests">
                  <h2 id="my-party-requests" className="font-medium">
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

function JoinRequestRow({ request }: { request: MyPartyJoinRequest }) {
  const t = useTranslations("party.myParty")
  const queryClient = useQueryClient()
  const { describeError } = useErrorMessages()
  const cancel = useMutation({
    mutationFn: () => api.v1.party.cancelApplication(request.party.id),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ["parties"] })
      toast.success(t("cancelled"))
    },
    onError: (error) => toast.error(describeError(error).message),
  })
  return (
    <li className="flex flex-wrap items-center justify-between gap-2 p-3 text-sm">
      <div className="flex min-w-0 flex-col gap-0.5">
        <LinkButton href={`/parties/${request.party.id}`} variant="link" className="h-auto justify-start p-0">
          <span className="truncate">{request.party.title}</span>
        </LinkButton>
        <span className="text-muted-foreground">
          <CodeName groupCode="GAME" code={request.party.gameCode} />
          {request.positionCode && (
            <>
              {" · "}
              <CodeName groupCode={positionGroupOf(request.party.gameCode)} code={request.positionCode} />
            </>
          )}
          {" · "}
          <time dateTime={request.appliedAt}>{formatDateTime(request.appliedAt)}</time>
        </span>
      </div>
      <Button
        variant="outline"
        size="sm"
        disabled={cancel.isPending}
        onClick={async () => {
          if (await confirm({ title: t("cancelTitle", { title: request.party.title }), confirmLabel: t("cancel") }))
            cancel.mutate()
        }}
      >
        {t("cancel")}
      </Button>
    </li>
  )
}

function InvitationRow({ invitation }: { invitation: MyPartyInvitation }) {
  const t = useTranslations("party.myParty")
  const router = useRouter()
  const queryClient = useQueryClient()
  const { describeError } = useErrorMessages()
  const [dialogParty, setDialogParty] = useState<PartyDetail>()

  const done = async (partyId: number) => {
    await queryClient.invalidateQueries({ queryKey: ["parties"] })
    toast.success(t("accepted"))
    router.push(`/parties/${partyId}`)
  }
  const accept = useMutation({
    mutationFn: async () => {
      const party = await api.v1.party.getInvitationParty(invitation.invitationId)
      if (needsJoinDialog(party)) {
        setDialogParty(party)
        return null
      }
      return api.v1.party.acceptInvitation(invitation.invitationId)
    },
    onSuccess: async (joined) => {
      if (joined) await done(joined.id)
    },
    onError: async (error) => {
      toast.error(describeError(error).message)
      await queryClient.invalidateQueries({ queryKey: ["parties", "me"] })
    },
  })
  const decline = useMutation({
    mutationFn: () => api.v1.party.declineInvitation(invitation.invitationId),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ["parties", "me"] })
      toast.success(t("declined"))
    },
    onError: (error) => toast.error(describeError(error).message),
  })
  const busy = accept.isPending || decline.isPending

  return (
    <li className="flex flex-wrap items-center justify-between gap-2 p-3 text-sm">
      <div className="flex min-w-0 flex-col gap-0.5">
        <span className="font-medium break-words">{invitation.party.title}</span>
        <span className="text-muted-foreground">
          <CodeName groupCode="GAME" code={invitation.party.gameCode} />
          {" · "}
          {t("invitedBy", { name: invitation.inviter.displayName })}
          {" · "}
          <time dateTime={invitation.invitedAt}>{formatDateTime(invitation.invitedAt)}</time>
        </span>
      </div>
      <div className="flex gap-2">
        <Button variant="outline" size="sm" disabled={busy} onClick={() => decline.mutate()}>
          {t("decline")}
        </Button>
        <Button size="sm" disabled={busy} aria-busy={accept.isPending} onClick={() => accept.mutate()}>
          {t("accept")}
        </Button>
      </div>
      {dialogParty && (
        <JoinDialog
          party={dialogParty}
          open
          onOpenChange={(open) => {
            if (!open) setDialogParty(undefined)
          }}
          submitLabel={t("accept")}
          onSubmit={async (input) => {
            const joined = await api.v1.party.acceptInvitation(invitation.invitationId, input)
            setDialogParty(undefined)
            await done(joined.id)
          }}
        />
      )}
    </li>
  )
}
