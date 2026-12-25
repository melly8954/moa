"use client"

import { Clapperboard, Compass, Film, Upload } from "lucide-react"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { LinkButton } from "@/components/kit/link-button"
import { PageHeader } from "@/components/kit/page-header"
import { QueryState } from "@/components/kit/query-state"
import { ShortsFeed } from "@/components/shortform/shorts-feed"
import { ShortformUploadDialog } from "@/components/shortform/upload-dialog"
import { useShortformList } from "@/components/shortform/use-shortform-list"
import { Button } from "@/components/ui/button"
import { Empty, EmptyContent, EmptyDescription, EmptyHeader, EmptyMedia } from "@/components/ui/empty"
import { Skeleton } from "@/components/ui/skeleton"

// 로그인 뒤 첫 화면(홈). 공개 숏폼의 세로 피드다 (moa: specs/015-game-shortform US6, FR-017)
// moa 020: `/`가 세션 표시를 보고 랜딩과 홈 중 고른다. 홈은 app/(home)/page.tsx가 그린다 (research R3)
//   위쪽: 제목, 탐색·내 숏폼으로 가는 길, 올리기(US6-AC5). 그 아래를 피드가 화면 높이만큼 채운다
export function HomePage() {
  const t = useTranslations("home")
  const [uploading, setUploading] = useState(false)
  const { query, items, loadMore, hasMore } = useShortformList({ tab: "LATEST" })

  return (
    // 머리 줄·아래 탭 줄(좁은 화면)과 본문 안쪽 여백을 뺀 높이
    <div className="flex h-[calc(100svh-var(--header-height)-var(--tabbar-height)-env(safe-area-inset-bottom)-2*var(--page-padding))] min-h-96 flex-col gap-3 md:h-[calc(100svh-2*var(--page-padding))]">
      <PageHeader
        title={t("title")}
        actions={
          <>
            <LinkButton href="/explore" variant="outline">
              <Compass aria-hidden />
              {t("explore")}
            </LinkButton>
            <LinkButton href="/my-shorts" variant="ghost">
              <Film aria-hidden />
              {t("myShorts")}
            </LinkButton>
            <Button onClick={() => setUploading(true)}>
              <Upload aria-hidden />
              {t("upload")}
            </Button>
          </>
        }
      />
      <div className="min-h-0 flex-1">
        <QueryState query={query} loading={<FeedSkeleton />}>
          {() =>
            items.length === 0 ? (
              <Empty className="h-full">
                <EmptyHeader>
                  <EmptyMedia variant="icon">
                    <Clapperboard aria-hidden />
                  </EmptyMedia>
                  <EmptyDescription>{t("empty")}</EmptyDescription>
                </EmptyHeader>
                <EmptyContent>
                  <Button variant="soft" onClick={() => setUploading(true)}>
                    {t("upload")}
                  </Button>
                </EmptyContent>
              </Empty>
            ) : (
              <ShortsFeed items={items} hasMore={hasMore} onLoadMore={loadMore} label={t("feed")} />
            )
          }
        </QueryState>
      </div>
      <ShortformUploadDialog open={uploading} onOpenChange={setUploading} />
    </div>
  )
}

// 처음 불러오는 동안: 9:16 틀 하나
function FeedSkeleton() {
  const tc = useTranslations("common")
  return (
    <div className="flex h-full justify-center" aria-busy="true">
      <span className="sr-only">{tc("loading")}</span>
      <Skeleton className="aspect-9/16 h-full max-w-full rounded-xl" />
    </div>
  )
}
