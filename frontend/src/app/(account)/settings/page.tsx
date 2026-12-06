"use client"

import { useTranslations } from "next-intl"
import { WithdrawSection } from "@/components/account-management/withdraw-section"
import { PageHeader } from "@/components/kit/page-header"
import { LegalFooter } from "@/components/legal/legal-footer"
import { PushToggle } from "@/components/notification/push-toggle"
import { AccountActions } from "@/components/settings/account-actions"
import { SettingsSection } from "@/components/settings/settings-row"
import { SupportLinks } from "@/components/settings/support-links"
import { ThemeModeField } from "@/components/settings/theme-mode-field"
import { useMe } from "@/lib/me"

// 설정 화면 (프로필 줄 톱니, 계정 메뉴 "설정"). 이 브라우저의 브라우저 알림 켜기·끄기 (specs/007-notifications FR-008, US4)
// moa 020: 줄마다 왼쪽 이름·설명, 오른쪽 조작이다 (FR-026, design-system.md 6.8~6.10절, 2026-12-06 사용자 결정)
//   차례: 화면(화면 모드), 알림(브라우저 알림), 계정(비밀번호 변경·소셜 계정·로그아웃), 고객센터, 맨 아래 탈퇴하기, 그 아래 푸터 줄
//   푸터 줄은 랜딩과 이 화면에만 둔다(FR-024). 관리자 계정은 알림 칸만 보이고 나머지는 관리 셸의 톱니 메뉴를 쓴다(FR-022)
export default function SettingsPage() {
  const t = useTranslations("settings")
  const me = useMe().data
  const member = me?.role !== "ADMIN"
  return (
    <>
      <PageHeader title={t("title")} description={t("description")} />
      <div className="flex flex-col gap-10">
        {member && (
          <SettingsSection id="settings-display" title={t("display")}>
            <ThemeModeField />
          </SettingsSection>
        )}
        <SettingsSection id="settings-notification" title={t("notification")}>
          <PushToggle />
        </SettingsSection>
        {member && <AccountActions />}
        {member && <SupportLinks />}
        {member && <WithdrawSection hasPassword={me?.hasPassword ?? false} />}
      </div>
      {member && <LegalFooter className="mt-12" />}
    </>
  )
}
