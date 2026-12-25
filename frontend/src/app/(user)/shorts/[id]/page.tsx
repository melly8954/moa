"use client"

import { useQuery } from "@tanstack/react-query"
import { X } from "lucide-react"
import { useParams, useRouter, useSearchParams } from "next/navigation"
import { useTranslations } from "next-intl"
import { Suspense, useEffect, useMemo } from "react"
import { api } from "@/api"
import { QueryState } from "@/components/kit/query-state"
import { ShortsFeed } from "@/components/shortform/shorts-feed"
import { useShortformList } from "@/components/shortform/use-shortform-list"
import { Button } from "@/components/ui/button"
import { Skeleton } from "@/components/ui/skeleton"
import type { ShortformTab } from "@/types/shortform"

// 세로 뷰어 (specs/015-game-shortform US3, 화면 "세로 뷰어"). 전체 화면 위에 9:16 틀, 양옆은 어둡게
//   고른 숏폼부터 열고, 탐색에서 왔으면 그 탭·거르기 순서대로 이어 넘긴다. 주소를 보내면 그 숏폼부터 열린다 (US3-AC7)
//   닫기·Esc: 온 화면(격자)으로 돌아간다. 처음 연 주소면 탐색으로 간다
export default function ShortViewerPage() {
  return (
    <Suspense>
      <ShortViewer />
    </Suspense>
  )
}

function ShortViewer() {
  const t = useTranslations("shortform.viewer")
  const router = useRouter()
  const params = useSearchParams()
  const id = Number(useParams<{ id: string }>().id)
  const tab: ShortformTab = params.get("tab") === "POPULAR" ? "POPULAR" : "LATEST"
  const gameCode = params.get("game") ?? ""
  const positionCode = params.get("position") ?? ""

  const selected = useQuery({
    queryKey: ["shortforms", "detail", id],
    queryFn: () => api.v1.shortform.get(id),
    enabled: Number.isFinite(id),
  })
  // 최신 탭은 고른 숏폼 다음(더 오래된 것)부터, 인기 탭은 처음부터 이어 본다
  const rest = useShortformList({
    tab,
    gameCode,
    positionCode,
    startCursor: tab === "LATEST" ? String(id) : undefined,
    enabled: selected.isSuccess,
  })
  const items = useMemo(
    () => (selected.data ? [selected.data, ...rest.items.filter((item) => item.id !== id)] : []),
    [selected.data, rest.items, id],
  )

  const close = () => {
    if (window.history.length > 1) router.back()
    else router.push("/explore")
  }

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if (event.key !== "Escape" || event.defaultPrevented) return
      if (window.history.length > 1) router.back()
      else router.push("/explore")
    }
    window.addEventListener("keydown", onKey)
    return () => window.removeEventListener("keydown", onKey)
  }, [router])

  return (
    <div role="dialog" aria-modal="true" aria-labelledby="short-viewer-title" className="fixed inset-0 z-50 bg-scrim">
      <h1 id="short-viewer-title" className="sr-only">
        {t("title")}
      </h1>
      <Button
        variant="secondary"
        size="icon-lg"
        className="absolute top-3 left-3 z-10 rounded-full"
        aria-label={t("close")}
        onClick={close}
      >
        <X aria-hidden />
      </Button>
      <div className="mx-auto h-svh max-w-full p-3">
        <QueryState
          query={selected}
          loading={
            <div className="flex h-full justify-center" aria-busy="true">
              <Skeleton className="aspect-9/16 h-full max-w-full rounded-xl" />
            </div>
          }
        >
          {() => (
            <ShortsFeed items={items} hasMore={rest.hasMore} onLoadMore={rest.loadMore} label={t("title")} autoFocus />
          )}
        </QueryState>
      </div>
    </div>
  )
}
