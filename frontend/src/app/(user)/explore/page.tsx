"use client"

import { Clapperboard, Film, Upload } from "lucide-react"
import { usePathname, useRouter, useSearchParams } from "next/navigation"
import { useTranslations } from "next-intl"
import { Suspense, useEffect, useRef, useState } from "react"
import { CodeSelect } from "@/components/code/code-select"
import { LinkButton } from "@/components/kit/link-button"
import { PageHeader } from "@/components/kit/page-header"
import { QueryState } from "@/components/kit/query-state"
import { ShortformGrid } from "@/components/shortform/shortform-grid"
import { ShortformUploadDialog } from "@/components/shortform/upload-dialog"
import { useShortformList } from "@/components/shortform/use-shortform-list"
import { Button } from "@/components/ui/button"
import { Empty, EmptyContent, EmptyDescription, EmptyHeader, EmptyMedia } from "@/components/ui/empty"
import { Field, FieldLabel } from "@/components/ui/field"
import { Skeleton } from "@/components/ui/skeleton"
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs"
import { useCodes } from "@/lib/codes"
import { signInPath } from "@/lib/next-path"
import { useAuthStore } from "@/stores/auth"
import type { Shortform, ShortformTab } from "@/types/shortform"

const PATH = "/explore"
const TABS: ShortformTab[] = ["LATEST", "POPULAR"]

// 탐색 (specs/015-game-shortform US2, 화면 "탐색 페이지"). 로그인 없이 연다
//   탭(최신·인기), 게임 → 포지션 거르기. 조건은 주소(?tab=&game=&position=)에 둔다
//   칸을 누르면 같은 조건으로 뷰어가 열려 격자 순서대로 넘긴다 (US3-AC2)
export default function ExplorePage() {
  return (
    <Suspense>
      <Explore />
    </Suspense>
  )
}

function Explore() {
  const t = useTranslations("shortform.explore")
  const router = useRouter()
  const pathname = usePathname()
  const params = useSearchParams()
  const signedIn = useAuthStore((s) => s.status === "signedIn")
  const tab: ShortformTab = params.get("tab") === "POPULAR" ? "POPULAR" : "LATEST"
  const gameCode = params.get("game") ?? ""
  const positionCode = params.get("position") ?? ""
  const [uploading, setUploading] = useState(false)
  const positions = useCodes(`${gameCode}_POSITION`).data ?? []
  const { query, items, loadMore, hasMore } = useShortformList({ tab, gameCode, positionCode, size: 18 })

  const go = (next: { tab?: ShortformTab; game?: string; position?: string }) => {
    const search = new URLSearchParams()
    const nextTab = next.tab ?? tab
    const game = next.game ?? gameCode
    const position = next.game !== undefined ? "" : (next.position ?? positionCode)
    if (nextTab !== "LATEST") search.set("tab", nextTab)
    if (game) search.set("game", game)
    if (position) search.set("position", position)
    const qs = search.toString()
    router.replace(qs ? `${pathname}?${qs}` : pathname, { scroll: false })
  }

  const viewerHref = (item: Shortform) => {
    const search = new URLSearchParams(params.toString())
    const qs = search.toString()
    return qs ? `/shorts/${item.id}?${qs}` : `/shorts/${item.id}`
  }

  // 격자 끝이 보이면 다음 묶음
  const sentinel = useRef<HTMLDivElement>(null)
  useEffect(() => {
    const el = sentinel.current
    if (!el || !hasMore) return
    const observer = new IntersectionObserver((entries) => {
      if (entries[0]?.isIntersecting) loadMore()
    })
    observer.observe(el)
    return () => observer.disconnect()
  }, [hasMore, loadMore])

  const filtered = !!gameCode || !!positionCode
  const openUpload = () => (signedIn ? setUploading(true) : router.push(signInPath(PATH)))

  return (
    <div className="flex flex-col gap-(--page-gap)">
      <PageHeader
        title={t("title")}
        description={t("description")}
        actions={
          <>
            {signedIn && (
              <LinkButton href="/my-shorts" variant="outline">
                <Film aria-hidden />
                {t("myShorts")}
              </LinkButton>
            )}
            <Button onClick={openUpload}>
              <Upload aria-hidden />
              {t("upload")}
            </Button>
          </>
        }
      />

      <Tabs value={tab} onValueChange={(value) => go({ tab: value as ShortformTab })}>
        <TabsList variant="line">
          {TABS.map((value) => (
            <TabsTrigger key={value} value={value}>
              {t(`tab.${value}`)}
            </TabsTrigger>
          ))}
        </TabsList>
      </Tabs>

      <div className="flex flex-col gap-3">
        <Field>
          <FieldLabel id="explore-game-label" htmlFor="explore-game">
            {t("game")}
          </FieldLabel>
          <CodeSelect
            groupCode="GAME"
            id="explore-game"
            value={gameCode}
            onChange={(value) => go({ game: value })}
            placeholder={t("allGames")}
          />
        </Field>
        {gameCode && positions.length > 0 && (
          <Field>
            <FieldLabel id="explore-position-label" htmlFor="explore-position">
              {t("position")}
            </FieldLabel>
            <CodeSelect
              groupCode={`${gameCode}_POSITION`}
              id="explore-position"
              value={positionCode}
              onChange={(value) => go({ position: value })}
              placeholder={t("allPositions")}
            />
          </Field>
        )}
      </div>

      <QueryState query={query} loading={<GridSkeleton />}>
        {() =>
          items.length === 0 ? (
            <Empty>
              <EmptyHeader>
                <EmptyMedia variant="icon">
                  <Clapperboard aria-hidden />
                </EmptyMedia>
                <EmptyDescription>{t(filtered ? "emptyFiltered" : "empty")}</EmptyDescription>
              </EmptyHeader>
              <EmptyContent>
                {filtered ? (
                  <Button variant="outline" onClick={() => router.replace(pathname)}>
                    {t("clearFilters")}
                  </Button>
                ) : (
                  <Button variant="soft" onClick={openUpload}>
                    {t("upload")}
                  </Button>
                )}
              </EmptyContent>
            </Empty>
          ) : (
            <>
              <ShortformGrid items={items} hrefOf={viewerHref} />
              <div ref={sentinel} aria-hidden className="h-px" />
            </>
          )
        }
      </QueryState>

      {uploading && <ShortformUploadDialog open={uploading} onOpenChange={setUploading} />}
    </div>
  )
}

function GridSkeleton() {
  const tc = useTranslations("common")
  return (
    <div className="grid grid-cols-3 gap-0.5" aria-busy="true">
      <span className="sr-only">{tc("loading")}</span>
      {Array.from({ length: 9 }, (_, i) => (
        <Skeleton key={i} className="aspect-3/4 rounded-none" />
      ))}
    </div>
  )
}
