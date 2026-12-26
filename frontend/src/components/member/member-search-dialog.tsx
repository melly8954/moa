"use client"

import { keepPreviousData, useQuery } from "@tanstack/react-query"
import { Search } from "lucide-react"
import { useTranslations } from "next-intl"
import { useDeferredValue, useState } from "react"
import { api } from "@/api"
import { AvatarImage } from "@/components/profile/avatar-image"
import { Button } from "@/components/ui/button"
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from "@/components/ui/dialog"
import { Input } from "@/components/ui/input"
import { Spinner } from "@/components/ui/spinner"
import { useErrorMessages } from "@/lib/error-messages"
import type { MemberSearchItem } from "@/types/member"

const PAGE_SIZE = 10

// 회원 찾기 창 (specs/008-party FR-033, 화면 "회원 찾기 창"). 파티·길드 초대가 함께 쓴다
//   고르기 목록: 닉네임 앞부분 검색 + 서버 페이징. 나·관리자·탈퇴 회원은 서버가 뺀다
//   초대하면 창은 열린 채라 이어서 초대한다. 보낸 회원은 이 창에서 "보냄"으로 바뀐다
export function MemberSearchDialog({
  open,
  onOpenChange,
  title,
  description,
  onInvite,
}: {
  open: boolean
  onOpenChange: (open: boolean) => void
  title: string
  description: string
  // 실패하면 ApiError를 던진다. 창이 문구로 보인다
  onInvite: (member: MemberSearchItem) => Promise<void>
}) {
  const t = useTranslations("member.search")
  const [nickname, setNickname] = useState("")
  const [page, setPage] = useState(0)
  const keyword = useDeferredValue(nickname.trim())
  const results = useQuery({
    queryKey: ["members", "search", keyword, page],
    queryFn: () => api.v1.member.search({ nickname: keyword, page, size: PAGE_SIZE }),
    enabled: open && keyword.length > 0,
    placeholderData: keepPreviousData,
  })

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
          <DialogDescription>{description}</DialogDescription>
        </DialogHeader>
        <div className="relative">
          <Search className="absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden />
          <Input
            className="pl-9"
            value={nickname}
            maxLength={20}
            autoFocus
            aria-label={t("label")}
            placeholder={t("placeholder")}
            onChange={(event) => {
              setNickname(event.target.value)
              setPage(0)
            }}
          />
        </div>
        {keyword.length === 0 ? (
          <p className="text-sm text-muted-foreground">{t("hint")}</p>
        ) : results.isPending ? (
          <div className="flex justify-center py-6">
            <Spinner />
          </div>
        ) : results.isError ? (
          <p className="text-sm text-destructive-strong">{t("failed")}</p>
        ) : results.data.content.length === 0 ? (
          <p className="text-sm text-muted-foreground">{t("empty")}</p>
        ) : (
          <>
            <ul className="flex max-h-80 flex-col divide-y overflow-y-auto rounded-xl border">
              {results.data.content.map((member) => (
                <MemberRow key={member.userId} member={member} onInvite={onInvite} />
              ))}
            </ul>
            {results.data.totalPages > 1 && (
              <div className="flex items-center justify-between text-sm">
                <Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage(page - 1)}>
                  {t("prev")}
                </Button>
                <span className="text-muted-foreground tabular-nums">
                  {page + 1}/{results.data.totalPages}
                </span>
                <Button
                  variant="outline"
                  size="sm"
                  disabled={page + 1 >= results.data.totalPages}
                  onClick={() => setPage(page + 1)}
                >
                  {t("next")}
                </Button>
              </div>
            )}
          </>
        )}
      </DialogContent>
    </Dialog>
  )
}

function MemberRow({
  member,
  onInvite,
}: {
  member: MemberSearchItem
  onInvite: (member: MemberSearchItem) => Promise<void>
}) {
  const t = useTranslations("member.search")
  const { describeError } = useErrorMessages()
  const [state, setState] = useState<"idle" | "sending" | "sent">("idle")
  const [error, setError] = useState<string>()
  return (
    <li className="flex items-center gap-3 p-3 text-sm">
      <AvatarImage avatar={member.avatarKey} />
      <div className="flex min-w-0 flex-1 flex-col">
        <span className="wrap-anywhere">
          {member.nickname}
          {member.tag && <span className="text-muted-foreground">#{member.tag}</span>}
        </span>
        {error && <span className="text-destructive-strong">{error}</span>}
      </div>
      <Button
        variant={state === "sent" ? "secondary" : "soft"}
        size="sm"
        disabled={state !== "idle"}
        aria-busy={state === "sending"}
        onClick={async () => {
          setState("sending")
          setError(undefined)
          try {
            await onInvite(member)
            setState("sent")
          } catch (e) {
            setError(describeError(e).message)
            setState("idle")
          }
        }}
      >
        {state === "sending" && <Spinner />}
        {state === "sent" ? t("sent") : t("invite")}
      </Button>
    </li>
  )
}
