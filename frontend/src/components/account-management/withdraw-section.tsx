"use client"

import { UserX } from "lucide-react"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { SettingsButtonRow, SettingsSection } from "@/components/settings/settings-row"
import { WithdrawDialog } from "./withdraw-dialog"

// moa: 설정 화면 맨 아래 칸의 "탈퇴하기" (specs/018-member-withdrawal US1-AC1). 누르면 확인 창을 연다
//   020(2026-12-06): 마이페이지 계정 관리 탭에서 설정 맨 아래로 옮겼다. 줄 전체를 누른다(오른쪽 단추 없음)
//   위험 칸(빨간 제목·테두리, 옅은 빨간 바탕)과 아이콘으로 강조한다. 창은 지금 비밀번호(있는 계정만)와 확인 문구를 받는다
export function WithdrawSection({ hasPassword }: { hasPassword: boolean }) {
  const t = useTranslations("accountManagement.withdraw")
  const [open, setOpen] = useState(false)

  return (
    <SettingsSection id="settings-withdraw" title={t("sectionTitle")} tone="danger">
      <SettingsButtonRow
        icon={UserX}
        title={t("open")}
        description={t("sectionHint")}
        destructive
        onClick={() => setOpen(true)}
      />
      <WithdrawDialog open={open} onOpenChange={setOpen} hasPassword={hasPassword} />
    </SettingsSection>
  )
}
