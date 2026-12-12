"use client"

import { UserX } from "lucide-react"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { SettingsButtonRow, SettingsRow, SettingsSection } from "@/components/settings/settings-row"
import { useSuspension } from "@/components/suspension/suspension-banner"
import { WithdrawDialog } from "./withdraw-dialog"

// moa: 설정 화면 맨 아래 칸의 "탈퇴하기" (specs/018-member-withdrawal US1-AC1). 누르면 확인 창을 연다
//   020(2026-12-06): 마이페이지 계정 관리 탭에서 설정 맨 아래로 옮겼다. 줄 전체를 누른다(오른쪽 단추 없음)
//   위험 칸(빨간 제목·테두리, 옅은 빨간 바탕)과 아이콘으로 강조한다. 창은 지금 비밀번호(있는 계정만)와 확인 문구를 받는다
//   moa 021: 영구 정지면 누를 수 없는 줄로 그리고 이유를 보인다(창이 열리지 않음). 기간 정지는 그대로 (specs/021-member-suspension P7, P11)
export function WithdrawSection({ hasPassword }: { hasPassword: boolean }) {
  const t = useTranslations("accountManagement.withdraw")
  const tSuspension = useTranslations("suspension")
  const [open, setOpen] = useState(false)
  const suspension = useSuspension().data
  const permanent = !!suspension && !suspension.endsAt

  return (
    <SettingsSection id="settings-withdraw" title={t("sectionTitle")} tone="danger">
      {permanent ? (
        <SettingsRow title={t("open")} description={tSuspension("withdrawBlocked")} />
      ) : (
        <SettingsButtonRow
          icon={UserX}
          title={t("open")}
          description={t("sectionHint")}
          destructive
          onClick={() => setOpen(true)}
        />
      )}
      <WithdrawDialog open={open && !permanent} onOpenChange={setOpen} hasPassword={hasPassword} />
    </SettingsSection>
  )
}
