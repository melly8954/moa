import type { Metadata } from "next"
import { getTranslations } from "next-intl/server"
import { LegalPage } from "@/components/legal/legal-page"
import { loadLegalDocument } from "@/lib/legal-server"
import { publicMetadata } from "@/lib/seo"

// 개인정보처리방침 (specs/012-terms-privacy US1-AC1)
//   moa 020: 검색 로봇이 본문을 읽도록 서버에서 받아 그린다 (specs/020-ui-foundation FR-028). 못 받으면 브라우저가 다시 받는다
export async function generateMetadata(): Promise<Metadata> {
  const t = await getTranslations("legal")
  return publicMetadata("/privacy", { title: t("privacy"), description: t("metaDescription.privacy") })
}

export default async function PrivacyPage() {
  return <LegalPage document="privacy" initialData={await loadLegalDocument("privacy")} />
}
