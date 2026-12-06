import type { Metadata } from "next"
import { cookies } from "next/headers"
import { redirect } from "next/navigation"
import { getTranslations } from "next-intl/server"
import { HomePage } from "@/components/home/home-page"
import { Landing } from "@/components/landing/landing"
import { ADMIN_HOME } from "@/components/shell/landing"
import { UserFrame } from "@/components/shell/user-frame"
import { SITE } from "@/lib/site"
import { readSessionHint } from "@/lib/session-hint"
import { ThemeArea } from "@/providers/theme-area"

// 첫 주소(/): 세션 표시 쿠키로 랜딩과 홈을 서버에서 고른다 (moa: specs/020-ui-foundation FR-025, contracts/areas-and-routes.md "`/` 고르기")
//   없음 → 랜딩. member → 홈(사용자 셸. 로그인이 이어지지 않으면 AuthGate가 표시를 지우고 다시 열어 랜딩). admin → 관리 셸
//   서버가 처음부터 고르므로 로그인한 회원에게 랜딩이 잠깐도 보이지 않는다 (US9-AC2)
export async function generateMetadata(): Promise<Metadata> {
  const hint = readSessionHint(await cookies())
  if (hint) {
    const t = await getTranslations("home")
    return { title: t("title"), robots: { index: false, follow: false } }
  }
  const t = await getTranslations("landing.meta")
  return {
    title: { absolute: SITE.name },
    description: t("description"),
    openGraph: { title: SITE.name, description: t("description") },
  }
}

export default async function RootPage() {
  const hint = readSessionHint(await cookies())
  if (hint === "admin") redirect(ADMIN_HOME)
  if (hint === "member") {
    return (
      <ThemeArea area="moa">
        <UserFrame>
          <HomePage />
        </UserFrame>
      </ThemeArea>
    )
  }
  return (
    <ThemeArea area="moa">
      <Landing />
    </ThemeArea>
  )
}
