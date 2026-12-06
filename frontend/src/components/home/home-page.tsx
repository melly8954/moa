import { useTranslations } from "next-intl"
import { PageHeader } from "@/components/kit/page-header"
import { Card, CardContent } from "@/components/ui/card"

// 로그인 뒤 첫 화면(홈). 프로젝트의 첫 화면으로 바꾼다
// moa 020: `/`가 세션 표시를 보고 랜딩과 홈 중 고른다. 홈은 app/(home)/page.tsx가 그린다 (research R3)
export function HomePage() {
  const t = useTranslations("home")
  return (
    <>
      <PageHeader title={t("title")} description={t("description")} />
      <Card>
        <CardContent className="text-sm text-muted-foreground">{t("body")}</CardContent>
      </Card>
    </>
  )
}
