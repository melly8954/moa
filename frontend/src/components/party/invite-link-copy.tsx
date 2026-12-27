"use client"

import { Copy } from "lucide-react"
import { useTranslations } from "next-intl"
import { toast } from "sonner"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import type { PartyInvite } from "@/types/party"

// 초대 링크를 화면 주소로 바꾼다. 서버가 경로(/invite/{code})만 주면 지금 사이트 주소를 앞에 붙인다
export function inviteUrlOf(invite: PartyInvite): string {
  if (/^https?:\/\//.test(invite.url)) return invite.url
  const path = invite.url.startsWith("/") ? invite.url : `/invite/${invite.code}`
  return typeof window === "undefined" ? path : `${window.location.origin}${path}`
}

// 초대 링크 복사 (specs/008-party US4). 방장만 본다. 만들기 창(비공개)과 파티 화면이 함께 쓴다
// 링크 끝의 코드는 따로 보이지 않는다: 링크와 같은 값이라 하는 일이 겹친다 (spec.md Session 2026-12-27)
export function InviteLinkCopy({ invite }: { invite: PartyInvite }) {
  const t = useTranslations("party.invite")
  const url = inviteUrlOf(invite)
  const copy = async () => {
    try {
      await navigator.clipboard.writeText(url)
      toast.success(t("copied"))
    } catch {
      toast.error(t("copyFailed"))
    }
  }
  return (
    <div className="flex items-center gap-2">
      <Input readOnly value={url} aria-label={t("link")} className="min-w-0" />
      <Button variant="outline" onClick={() => void copy()}>
        <Copy />
        {t("copyLink")}
      </Button>
    </div>
  )
}
