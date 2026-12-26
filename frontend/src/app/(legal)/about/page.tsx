import type { Metadata } from "next"
import { getTranslations } from "next-intl/server"
import { publicMetadata } from "@/lib/seo"
import { useTranslations } from "next-intl"

// 소개 (moa: specs/020-ui-foundation FR-024). 로그인 없이 여는 문서 화면. 글은 문구 파일 about.*, 기능 줄은 랜딩과 같은 문구
export async function generateMetadata(): Promise<Metadata> {
  const t = await getTranslations("about")
  return publicMetadata("/about", { title: t("title"), description: t("meta.description") })
}

const FEATURES = ["party", "crew", "feed", "message"] as const

export default function AboutPage() {
  const t = useTranslations("about")
  const tFeature = useTranslations("landing.features")
  return (
    <article className="flex flex-col gap-6">
      <h1 className="text-display font-bold tracking-tight break-keep">{t("title")}</h1>
      <p className="text-xl">{t("lead")}</p>
      <p className="text-base text-muted-foreground">{t("body")}</p>
      <h2 className="mt-4 text-title-sm font-bold">{t("featuresTitle")}</h2>
      <dl className="flex flex-col divide-y border-y">
        {FEATURES.map((feature) => (
          <div key={feature} className="flex flex-col gap-1 py-4">
            <dt className="font-bold">{tFeature(`${feature}.title`)}</dt>
            <dd className="text-muted-foreground">{tFeature(`${feature}.body`)}</dd>
          </div>
        ))}
      </dl>
    </article>
  )
}
