"use client"

import { useTranslations } from "next-intl"
import { useTheme } from "next-themes"
import { useSyncExternalStore } from "react"
import { ChoiceButtons } from "@/components/form/choice-buttons"
import { SettingsRow } from "./settings-row"

// 설정의 화면 모드 줄 (moa: specs/020-ui-foundation FR-026·FR-027, design-system.md 6.8절, research R10)
//   왼쪽 이름·설명, 오른쪽 어둡게(기본)·밝게·기기 설정 단추. 누르면 바로 적용한다(저장 단추·토스트 없음). 값은 이 브라우저(moa-theme)에 남는다
//   고른 값은 브라우저에서만 안다. 처음 그림에서는 고른 단추를 비워 두고 붙은 뒤 채운다(서버와 다른 그림을 만들지 않는다)
const MODES = ["dark", "light", "system"] as const

const subscribeNothing = () => () => {}

export function ThemeModeField() {
  const t = useTranslations("settings.themeMode")
  const { theme, setTheme } = useTheme()
  const mounted = useSyncExternalStore(
    subscribeNothing,
    () => true,
    () => false,
  )
  return (
    <SettingsRow
      title={t("legend")}
      titleId="theme-mode-label"
      description={t("description")}
      descriptionId="theme-mode-description"
      control={
        <ChoiceButtons
          id="theme-mode"
          aria-describedby="theme-mode-description"
          items={MODES.map((value) => ({ value, label: t(value) }))}
          value={mounted ? (theme as (typeof MODES)[number]) : undefined}
          onChange={setTheme}
        />
      }
    />
  )
}
