import type { Metadata } from "next"
import { useTranslations } from "next-intl"
import { getTranslations } from "next-intl/server"
import { publicMetadata } from "@/lib/seo"

// 쿠키 (moa: specs/020-ui-foundation FR-024, 2026-12-06). 로그인 없이 여는 문서 화면. 글은 문구 파일 cookies.*
//   moa가 실제로 쓰는 쿠키와 브라우저 저장소만 적는다. 새 쿠키·저장소 키를 더하면 이 목록도 고친다
//   쿠키: application.yaml auth.refresh-cookie, lib/session-hint.ts, OAuthCookies·EmailFlowCookies·RecoveryCookies
//   저장소: 화면 모드(providers/theme-area.tsx), 관리 메뉴 펼침(components/shell/use-open-menus.ts)
export async function generateMetadata(): Promise<Metadata> {
  const t = await getTranslations("cookies")
  return publicMetadata("/cookies", { title: t("title"), description: t("meta.description") })
}

const COOKIES = [
  { key: "refresh_token", name: "refresh_token" },
  { key: "moa_session", name: "moa_session" },
  { key: "oauth", name: "oauth_*" },
  { key: "email", name: "email_signup, password_reset" },
  { key: "withdrawal_recovery", name: "withdrawal_recovery" },
] as const
const STORAGE = ["moa-theme", "theme", "moa:sidebar-open-menus"] as const

export default function CookiesPage() {
  const t = useTranslations("cookies")
  return (
    <article className="flex flex-col gap-6">
      <h1 className="text-display font-bold tracking-tight break-keep">{t("title")}</h1>
      <p className="text-xl">{t("lead")}</p>
      <h2 className="mt-4 text-title-sm font-bold">{t("cookiesTitle")}</h2>
      <dl className="flex flex-col divide-y border-y">
        {COOKIES.map(({ key, name }) => (
          <div key={key} className="flex flex-col gap-1 py-4">
            <dt className="font-mono text-sm font-bold">{name}</dt>
            <dd className="text-muted-foreground">{t(`items.${key}`)}</dd>
          </div>
        ))}
      </dl>
      <h2 className="mt-4 text-title-sm font-bold">{t("storageTitle")}</h2>
      <dl className="flex flex-col divide-y border-y">
        {STORAGE.map((key) => (
          <div key={key} className="flex flex-col gap-1 py-4">
            <dt className="font-mono text-sm font-bold">{key}</dt>
            <dd className="text-muted-foreground">{t(`storage.${key}`)}</dd>
          </div>
        ))}
      </dl>
      <p className="text-muted-foreground">{t("manage")}</p>
    </article>
  )
}
