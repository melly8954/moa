import type { Metadata } from "next"
import { SITE } from "@/lib/site"

// 검색 (moa: specs/020-ui-foundation FR-028, design-system.md 10장). 서버에서만 쓴다
//   검색에 올리는 화면은 로그인 없이 보는 여섯뿐이다. 루트 레이아웃이 나머지를 모두 noindex로 두고, 이 여섯만 publicMetadata로 연다
//   사이트 주소(SITE_URL)는 실행할 때 환경 변수에서 읽는다. 도메인이 정해지기 전에는 로컬 주소다
export const PUBLIC_PATHS = ["/", "/about", "/help", "/cookies", "/terms", "/privacy"] as const
export type PublicPath = (typeof PUBLIC_PATHS)[number]

export function siteUrl(): URL {
  return new URL(process.env.SITE_URL || "http://localhost:3000")
}

// title을 주지 않으면 사이트 이름만 쓴다 (랜딩)
export function publicMetadata(path: PublicPath, { title, description }: { title?: string; description: string }) {
  return {
    title: title ?? { absolute: SITE.name },
    description,
    robots: { index: true, follow: true },
    alternates: { canonical: path },
    openGraph: { type: "website", siteName: SITE.name, title: title ?? SITE.name, description, url: path },
  } satisfies Metadata
}
