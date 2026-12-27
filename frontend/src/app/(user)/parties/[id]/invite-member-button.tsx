"use client"

import { UserPlus } from "lucide-react"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { toast } from "sonner"
import { api } from "@/api"
import { MemberSearchDialog } from "@/components/member/member-search-dialog"
import { Button } from "@/components/ui/button"
import type { PartyDetail } from "@/types/party"

// 회원 초대 (specs/008-party US11, 화면 "회원 찾기 창"). 방장, 공개 파티면 멤버도 연다 (FR-032)
export function InviteMemberButton({ party }: { party: PartyDetail }) {
  const t = useTranslations("party.memberInvite")
  const [open, setOpen] = useState(false)
  return (
    <>
      <Button variant="outline" onClick={() => setOpen(true)}>
        <UserPlus aria-hidden />
        {t("open")}
      </Button>
      <MemberSearchDialog
        open={open}
        onOpenChange={setOpen}
        title={t("title")}
        description={t("description", { title: party.title })}
        onInvite={async (member) => {
          await api.v1.party.invite(party.id, member.userId)
          toast.success(t("sent", { name: member.nickname }))
        }}
      />
    </>
  )
}
