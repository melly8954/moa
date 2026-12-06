"use client"

import { useTranslations } from "next-intl"
import { ACCOUNT_MANAGEMENT_ITEMS, sortedItems } from "@/components/account-management/items"
import { useSignOut } from "@/components/shell/use-sign-out"
import { useMe } from "@/lib/me"
import { PASSWORD_PATH } from "@/lib/next-path"
import { SettingsButtonRow, SettingsLinkRow, SettingsSection } from "./settings-row"

// 설정의 계정 칸: 비밀번호 변경, 계정 관리 항목(소셜 계정 등), 로그아웃
//   (moa: specs/020-ui-foundation FR-023·FR-026, design-system.md 6.10절, 2026-12-06)
//   비밀번호 변경·로그아웃은 줄 전체를 누른다(오른쪽 단추 없음). 소셜 계정은 연결 상태가 있는 옵션 줄이라 오른쪽에 연결·해제를 둔다. 비밀번호 변경·로그아웃은 프로필 줄 메뉴에서, 계정 관리 항목은 마이페이지 "계정 관리" 탭에서 옮겼다
//   계정 관리 항목은 specs/018-member-withdrawal FR-016의 배열과 순서를 그대로 따르고, 이 칸의 줄로 그린다. "탈퇴하기"는 설정 맨 아래 칸이다
//   비밀번호 변경은 비밀번호가 있는 계정만 (소셜로만 가입한 계정은 숨김, specs/010-social-login US2-AC3)
export function AccountActions() {
  const t = useTranslations("settings.account")
  const me = useMe().data
  const signOut = useSignOut()
  return (
    <SettingsSection id="settings-account" title={t("title")}>
      {me?.hasPassword && (
        <SettingsLinkRow href={PASSWORD_PATH} title={t("changePassword")} description={t("changePasswordHint")} />
      )}
      {sortedItems(ACCOUNT_MANAGEMENT_ITEMS).map(({ key, Component }) => (
        <Component key={key} />
      ))}
      <SettingsButtonRow danger title={t("signOut")} description={t("signOutHint")} onClick={() => void signOut()} />
    </SettingsSection>
  )
}
