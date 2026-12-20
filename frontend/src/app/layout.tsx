import type { Metadata } from "next"
import { Geist, Geist_Mono, Google_Sans } from "next/font/google"
import { NextIntlClientProvider } from "next-intl"
import { getLocale } from "next-intl/server"
import { siteUrl } from "@/lib/seo"
import { SITE } from "@/lib/site"
import { AppProviders } from "@/providers/app-providers"
import "pretendard/dist/web/variable/pretendardvariable-dynamic-subset.css"
import "./globals.css"
import "./layout-tokens.css"

const sans = Geist({ variable: "--font-sans", subsets: ["latin"] })
const mono = Geist_Mono({ variable: "--font-geist-mono", subsets: ["latin"] })
// moa 020: 사용자 화면 글꼴은 Pretendard 하나다 (specs/020-ui-foundation FR-003, design-system.md 2장). 관리 셸은 위의 Geist 그대로 (FR-022)
//   npm 꾸러미의 동적 조각 CSS라 글꼴 파일을 우리 서버가 내려 주고, 브라우저는 화면에 쓰인 글자의 조각만 받는다
//   사용자 화면 범위(theme.css의 :root:has([data-ui="moa"]))에서만 --font-sans가 이 글꼴을 가리킨다
// Google Sans는 Google 로그인 단추 글자에만 쓴다 (6.4장, Google 브랜드 지침)
const googleSans = Google_Sans({
  variable: "--font-google-sans",
  weight: "500",
  subsets: ["latin"],
  display: "swap",
  preload: false,
})
const FONT_VARIABLES = [sans, mono, googleSans].map((font) => font.variable).join(" ")

// 검색 (moa: specs/020-ui-foundation FR-028). 기본은 noindex이고 공개 화면 여섯만 publicMetadata로 연다
//   검색 엔진 확인 값은 환경 변수가 있을 때만 넣는다. 실행할 때 읽으려고 함수로 둔다
export function generateMetadata(): Metadata {
  const google = process.env.GOOGLE_SITE_VERIFICATION
  const naver = process.env.NAVER_SITE_VERIFICATION
  return {
    metadataBase: siteUrl(),
    title: { default: SITE.name, template: `%s | ${SITE.name}` },
    robots: { index: false, follow: false },
    verification: {
      ...(google && { google }),
      ...(naver && { other: { "naver-site-verification": naver } }),
    },
  }
}

// 셸은 여기에 두지 않는다. 로그인 화면은 (public), 로그인 뒤 화면은 (admin)·(user)·(account) 레이아웃이 셸로 감싼다 (moa: specs/001-admin-menus FR-005)
// 언어는 쿠키에서 읽는다 (src/i18n/request.ts). suppressHydrationWarning: 화면 모드가 <html> 클래스를 바꾼다
// 실시간 연결 주소(WS_URL)는 요청 때 읽어 넘긴다. 프론트 프록시는 WebSocket을 넘기지 못해 브라우저가 백엔드에 직접 붙는다 (moa 007 R2)
export default async function RootLayout({ children }: LayoutProps<"/">) {
  const locale = await getLocale()
  return (
    <html lang={locale} className={`${FONT_VARIABLES} h-full antialiased`} suppressHydrationWarning>
      <body className="flex min-h-full flex-col">
        <NextIntlClientProvider>
          <AppProviders wsUrl={process.env.WS_URL || "ws://localhost:8080/ws"}>{children}</AppProviders>
        </NextIntlClientProvider>
      </body>
    </html>
  )
}
