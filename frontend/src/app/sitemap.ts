import type { MetadataRoute } from "next"
import { PUBLIC_PATHS, siteUrl } from "@/lib/seo"

// 사이트 지도 (moa: specs/020-ui-foundation FR-028). 검색에 올리는 여섯 화면만 싣는다
export const dynamic = "force-dynamic"

export default function sitemap(): MetadataRoute.Sitemap {
  return PUBLIC_PATHS.map((path) => ({ url: new URL(path, siteUrl()).href }))
}
