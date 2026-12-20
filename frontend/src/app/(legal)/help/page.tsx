import type { Metadata } from "next"
import Link from "next/link"
import { useTranslations } from "next-intl"
import { getTranslations } from "next-intl/server"
import { publicMetadata } from "@/lib/seo"

// 도움말 (moa: specs/020-ui-foundation FR-024, 2026-12-06). 로그인 없이 여는 문서 화면. 글은 문구 파일 help.*
//   이용이 제한돼도 로그인은 되고 기능만 막힌다는 안내를 둔다. 자세한 문의는 로그인 뒤 설정의 고객센터다
export async function generateMetadata(): Promise<Metadata> {
  const t = await getTranslations("help")
  return publicMetadata("/help", { title: t("title"), description: t("meta.description") })
}

const SECTIONS = ["signUp", "findAccount", "restricted", "withdraw", "more"] as const

export default function HelpPage() {
  const t = useTranslations("help")
  return (
    <article className="flex flex-col gap-6">
      <h1 className="text-display font-bold tracking-tight break-keep">{t("title")}</h1>
      <p className="text-xl">{t("lead")}</p>
      <dl className="flex flex-col divide-y border-y">
        {SECTIONS.map((key) => (
          <div key={key} className="flex flex-col gap-1 py-4">
            <dt className="font-bold">{t(`sections.${key}.title`)}</dt>
            <dd className="text-muted-foreground">
              {t(`sections.${key}.body`)}
              {key === "findAccount" && (
                <>
                  {" "}
                  <Link href="/sign-in/find" className="text-foreground underline underline-offset-4">
                    {t("findLink")}
                  </Link>
                </>
              )}
            </dd>
          </div>
        ))}
      </dl>
    </article>
  )
}
