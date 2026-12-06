"use client"

import { useTranslations } from "next-intl"
import { SettingsLinkRow, SettingsSection } from "./settings-row"

// 설정의 고객센터 칸 (moa: specs/020-ui-foundation FR-026, design-system.md 6.9절, 2026-12-06)
//   메뉴 띠에서 뺀 고객센터의 자리다. FAQ(/support)와 내 문의(/support/inquiries)로 간다 (specs/017-customer-center)
//   이용이 제한된 계정도 로그인은 되고 기능만 막히므로, 고객센터는 늘 쓸 수 있다 (2026-12-06 사용자 결정)
const LINKS = [
  { href: "/support", key: "faq" },
  { href: "/support/inquiries", key: "inquiries" },
] as const

export function SupportLinks() {
  const t = useTranslations("settings.support")
  return (
    <SettingsSection id="settings-support" title={t("title")} description={t("description")}>
      {LINKS.map(({ href, key }) => (
        <SettingsLinkRow key={key} href={href} title={t(key)} description={t(`${key}Hint`)} />
      ))}
    </SettingsSection>
  )
}
