"use client"

import { Play } from "lucide-react"
import Link from "next/link"
import { useFormatter, useTranslations } from "next-intl"
import { shortformThumbnailUrl } from "@/api/shortform"
import type { Shortform } from "@/types/shortform"

// 탐색 격자: 3열, 칸은 3:4 썸네일과 왼쪽 아래 조회수 (specs/015-game-shortform 화면 "탐색 페이지", FR-010)
//   칸은 뷰어 주소로 가는 링크다. 이름은 "올린 사람의 숏폼, 조회수 N"
export function ShortformGrid({ items, hrefOf }: { items: Shortform[]; hrefOf: (item: Shortform) => string }) {
  const t = useTranslations("shortform.explore")
  const format = useFormatter()
  return (
    <ul className="grid grid-cols-3 gap-0.5">
      {items.map((item) => {
        const views = format.number(item.viewCount, { notation: "compact", maximumFractionDigits: 1 })
        return (
          <li key={item.id}>
            <Link
              href={hrefOf(item)}
              aria-label={t("tile", { name: item.uploader.displayName, views })}
              className="relative block aspect-3/4 overflow-hidden bg-muted focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none"
            >
              {/* eslint-disable-next-line @next/next/no-img-element -- 서버가 만든 썸네일 (FR-010) */}
              <img src={shortformThumbnailUrl(item.id)} alt="" loading="lazy" className="size-full object-cover" />
              <span className="absolute inset-x-0 bottom-0 flex items-center gap-1 bg-scrim px-2 py-1 text-xs text-scrim-foreground tabular-nums">
                <Play aria-hidden className="size-3.5 fill-current" />
                {views}
              </span>
            </Link>
          </li>
        )
      })}
    </ul>
  )
}
