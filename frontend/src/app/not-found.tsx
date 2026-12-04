import { useTranslations } from "next-intl"
import { LinkButton } from "@/components/kit/link-button"
import { ThemeArea } from "@/providers/theme-area"

// moa 020: 없는 주소는 처음 온 사람이 가장 많이 보므로 사용자 영역으로 그린다 (specs/020-ui-foundation research R2)
export default function NotFound() {
  const t = useTranslations()
  return (
    <ThemeArea area="moa">
      <main className="flex min-h-svh flex-col items-center justify-center gap-4 p-4 text-center">
        <h1 className="text-xl font-bold break-keep">{t("notFound.title")}</h1>
        <p className="text-sm text-muted-foreground">{t("notFound.description")}</p>
        <LinkButton href="/">{t("common.home")}</LinkButton>
      </main>
    </ThemeArea>
  )
}
