import type { Metadata } from "next"
import { Chakra_Petch, Geist, Geist_Mono, IBM_Plex_Mono, IBM_Plex_Sans_KR } from "next/font/google"
import { NextIntlClientProvider } from "next-intl"
import { getLocale } from "next-intl/server"
import { SITE } from "@/lib/site"
import { AppProviders } from "@/providers/app-providers"
import "./globals.css"
import "./layout-tokens.css"

const sans = Geist({ variable: "--font-sans", subsets: ["latin"] })
const mono = Geist_Mono({ variable: "--font-geist-mono", subsets: ["latin"] })
// moa 020: 사용자 화면 글꼴 세 벌 (specs/020-ui-foundation FR-003, research R4). 관리 셸은 위의 Geist 그대로 (FR-022)
//   한글 글꼴은 한글 subset 값이 없어 preload하지 않고, 쓰이는 unicode-range 조각만 브라우저가 받는다
//   사용자 화면 범위(theme.css의 :root:has([data-ui="moa"]))에서만 --font-sans·--font-mono가 이 변수를 가리킨다
const plexKr = IBM_Plex_Sans_KR({
  variable: "--font-plex-kr",
  weight: ["400", "500", "700"],
  display: "swap",
  preload: false,
})
const display = Chakra_Petch({ variable: "--font-chakra", weight: ["600", "700"], subsets: ["latin"], display: "swap" })
const plexMono = IBM_Plex_Mono({
  variable: "--font-plex-mono",
  weight: ["400", "500"],
  subsets: ["latin"],
  display: "swap",
  preload: false,
})
const FONT_VARIABLES = [sans, mono, plexKr, display, plexMono].map((font) => font.variable).join(" ")

export const metadata: Metadata = {
  title: { default: SITE.name, template: `%s | ${SITE.name}` },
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
