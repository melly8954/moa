import type { MetadataRoute } from "next"
import { PUBLIC_PATHS, siteUrl } from "@/lib/seo"

// 검색 로봇 안내 (moa: specs/020-ui-foundation FR-028). 검색에 올리는 여섯 화면만 연다
//   "/$"는 첫 주소만이라는 뜻이다. 화면을 그리는 데 쓰는 파일(/_next/, /brands/)은 함께 연다
//   사이트 주소를 실행할 때 읽으려고 빌드 때 굳히지 않는다
export const dynamic = "force-dynamic"

export default function robots(): MetadataRoute.Robots {
  return {
    rules: {
      userAgent: "*",
      allow: [...PUBLIC_PATHS.map((path) => `${path}$`), "/_next/", "/brands/"],
      disallow: "/",
    },
    sitemap: new URL("/sitemap.xml", siteUrl()).href,
  }
}
