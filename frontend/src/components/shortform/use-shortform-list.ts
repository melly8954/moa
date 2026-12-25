"use client"

import { useInfiniteQuery } from "@tanstack/react-query"
import { useCallback, useMemo } from "react"
import { api } from "@/api"
import type { ShortformTab } from "@/types/shortform"

// 공개 숏폼 목록 묶음 (FR-011, FR-017). 끝에서 nextCursor로 다음 묶음을 부른다
//   startCursor: 뷰어처럼 어떤 숏폼 다음부터 이어 볼 때 (최신 탭은 그 숏폼 ID)
export function useShortformList({
  tab = "LATEST",
  gameCode = "",
  positionCode = "",
  startCursor,
  size = 12,
  enabled = true,
}: {
  tab?: ShortformTab
  gameCode?: string
  positionCode?: string
  startCursor?: string
  size?: number
  enabled?: boolean
}) {
  const query = useInfiniteQuery({
    queryKey: ["shortforms", "list", { tab, gameCode, positionCode, startCursor, size }],
    queryFn: ({ pageParam }) =>
      api.v1.shortform.list({
        tab,
        gameCode: gameCode || undefined,
        positionCode: positionCode || undefined,
        cursor: pageParam,
        size,
      }),
    initialPageParam: startCursor,
    getNextPageParam: (last) => last.nextCursor ?? undefined,
    enabled,
  })
  // 인기 탭은 점수가 바뀌어 묶음 사이에 겹칠 수 있다. 같은 숏폼은 한 번만 (research R6)
  const items = useMemo(() => {
    const seen = new Set<number>()
    return (query.data?.pages ?? [])
      .flatMap((page) => page.items)
      .filter((item) => !seen.has(item.id) && !!seen.add(item.id))
  }, [query.data])
  const { hasNextPage, isFetchingNextPage, fetchNextPage } = query
  const loadMore = useCallback(() => {
    if (hasNextPage && !isFetchingNextPage) void fetchNextPage()
  }, [hasNextPage, isFetchingNextPage, fetchNextPage])
  return { query, items, loadMore, hasMore: !!hasNextPage }
}
