"use client"

import { useInfiniteQuery, useQueryClient } from "@tanstack/react-query"
import { Clapperboard, Eye, Heart, LoaderCircle, Pencil, Trash2, TriangleAlert, Upload } from "lucide-react"
import Link from "next/link"
import { useFormatter, useTranslations } from "next-intl"
import { useEffect, useRef, useState } from "react"
import { toast } from "sonner"
import { api } from "@/api"
import { shortformThumbnailUrl } from "@/api/shortform"
import { CodeName } from "@/components/code/code-select"
import { confirm } from "@/components/kit/confirm-dialog"
import { PageHeader } from "@/components/kit/page-header"
import { QueryState } from "@/components/kit/query-state"
import { ShortformEditDialog } from "@/components/shortform/edit-dialog"
import { ShortformUploadDialog } from "@/components/shortform/upload-dialog"
import { Button } from "@/components/ui/button"
import { Empty, EmptyContent, EmptyDescription, EmptyHeader, EmptyMedia } from "@/components/ui/empty"
import { Skeleton } from "@/components/ui/skeleton"
import { useErrorMessages } from "@/lib/error-messages"
import type { Shortform } from "@/types/shortform"

// 처리 중인 숏폼이 있으면 이 간격으로 다시 묻는다 (처리가 끝나면 알림도 온다)
const PROCESSING_REFRESH_MS = 10_000

// 내 숏폼 (specs/015-game-shortform US5, 화면 "내 숏폼 목록"). 처리 중·실패를 포함해 최근 순으로 보고 고치기·지우기를 한다
export default function MyShortsPage() {
  const t = useTranslations("shortform.mine")
  const [uploading, setUploading] = useState(false)
  const [editing, setEditing] = useState<Shortform>()
  const shorts = useInfiniteQuery({
    queryKey: ["shortforms", "mine"],
    queryFn: ({ pageParam }) => api.v1.shortform.mine({ cursor: pageParam, size: 12 }),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (last) => last.nextCursor ?? undefined,
    refetchInterval: (query) =>
      query.state.data?.pages.some((page) => page.items.some((item) => item.status === "PROCESSING"))
        ? PROCESSING_REFRESH_MS
        : false,
  })
  const items = shorts.data?.pages.flatMap((page) => page.items) ?? []

  const sentinel = useRef<HTMLDivElement>(null)
  const { hasNextPage, isFetchingNextPage, fetchNextPage } = shorts
  useEffect(() => {
    const el = sentinel.current
    if (!el || !hasNextPage) return
    const observer = new IntersectionObserver((entries) => {
      if (entries[0]?.isIntersecting && !isFetchingNextPage) void fetchNextPage()
    })
    observer.observe(el)
    return () => observer.disconnect()
  }, [hasNextPage, isFetchingNextPage, fetchNextPage])

  return (
    <div className="flex flex-col gap-(--page-gap)">
      <PageHeader
        title={t("title")}
        description={t("description")}
        actions={
          <Button onClick={() => setUploading(true)}>
            <Upload aria-hidden />
            {t("upload")}
          </Button>
        }
      />
      <QueryState query={shorts} loading={<ListSkeleton />}>
        {() =>
          items.length === 0 ? (
            <Empty>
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
            <>
              <ul className="flex flex-col divide-y rounded-xl border bg-card">
                {items.map((item) => (
                  <MyShortRow key={item.id} item={item} onEdit={() => setEditing(item)} />
                ))}
              </ul>
              <div ref={sentinel} aria-hidden className="h-px" />
            </>
          )
        }
      </QueryState>
      {uploading && <ShortformUploadDialog open={uploading} onOpenChange={setUploading} />}
      {editing && <ShortformEditDialog item={editing} onClose={() => setEditing(undefined)} />}
    </div>
  )
}

function MyShortRow({ item, onEdit }: { item: Shortform; onEdit: () => void }) {
  const t = useTranslations("shortform.mine")
  const format = useFormatter()
  const queryClient = useQueryClient()
  const { describeError } = useErrorMessages()
  const [busy, setBusy] = useState(false)
  const ready = item.status === "READY"

  const remove = async () => {
    const ok = await confirm({
      title: t("deleteTitle"),
      description: t("deleteDescription"),
      confirmLabel: t("delete"),
      destructive: true,
    })
    if (!ok) return
    setBusy(true)
    try {
      await api.v1.shortform.remove(item.id)
      await queryClient.invalidateQueries({ queryKey: ["shortforms"] })
      toast.success(t("deleted"))
    } catch (error) {
      toast.error(describeError(error).message)
    } finally {
      setBusy(false)
    }
  }

  const thumbnail = (
    <span className="relative flex aspect-3/4 w-16 shrink-0 items-center justify-center overflow-hidden rounded-md bg-muted text-muted-foreground">
      {ready ? (
        // eslint-disable-next-line @next/next/no-img-element -- 서버가 만든 썸네일
        <img src={shortformThumbnailUrl(item.id)} alt="" className="size-full object-cover" />
      ) : item.status === "PROCESSING" ? (
        <LoaderCircle aria-hidden className="size-5 animate-spin motion-reduce:animate-none" />
      ) : (
        <TriangleAlert aria-hidden className="size-5" />
      )}
    </span>
  )

  return (
    <li className="flex items-center gap-4 px-4 py-3.5">
      {ready ? (
        <Link href={`/shorts/${item.id}`} aria-label={t("open")} className="rounded-md">
          {thumbnail}
        </Link>
      ) : (
        thumbnail
      )}
      <div className="flex min-w-0 flex-1 flex-col gap-1">
        <div className="flex flex-wrap items-center gap-2 text-sm">
          <StatusBadge status={item.status} />
          <span className="font-medium">
            <CodeName groupCode="GAME" code={item.gameCode} />
          </span>
          {item.positionCode && (
            <span className="text-muted-foreground">
              <CodeName groupCode={`${item.gameCode}_POSITION`} code={item.positionCode} />
            </span>
          )}
        </div>
        <p className="line-clamp-2 text-sm wrap-anywhere text-muted-foreground">
          {item.description || t("noDescription")}
        </p>
        <div className="flex flex-wrap items-center gap-3 text-meta text-muted-foreground tabular-nums">
          <span>{format.dateTime(new Date(item.createdAt), { dateStyle: "medium", timeStyle: "short" })}</span>
          {ready && (
            <>
              <span className="flex items-center gap-1">
                <Heart aria-hidden className="size-3.5" />
                <span className="sr-only">{t("likes")}</span>
                {format.number(item.likeCount)}
              </span>
              <span className="flex items-center gap-1">
                <Eye aria-hidden className="size-3.5" />
                <span className="sr-only">{t("views")}</span>
                {format.number(item.viewCount)}
              </span>
            </>
          )}
        </div>
      </div>
      <div className="flex shrink-0 gap-1">
        {item.status !== "FAILED" && (
          <Button variant="ghost" size="icon" aria-label={t("edit")} onClick={onEdit}>
            <Pencil aria-hidden />
          </Button>
        )}
        <Button variant="ghost" size="icon" aria-label={t("delete")} disabled={busy} aria-busy={busy} onClick={remove}>
          <Trash2 aria-hidden className="text-destructive-strong" />
        </Button>
      </div>
    </li>
  )
}

function StatusBadge({ status }: { status: Shortform["status"] }) {
  const t = useTranslations("shortform.status")
  if (status === "READY")
    return <span className="rounded-md bg-success/10 px-2 py-0.5 text-xs text-success-strong">{t("READY")}</span>
  if (status === "FAILED")
    return (
      <span className="rounded-md bg-destructive/10 px-2 py-0.5 text-xs text-destructive-strong">{t("FAILED")}</span>
    )
  return <span className="rounded-md bg-muted px-2 py-0.5 text-xs text-muted-foreground">{t("PROCESSING")}</span>
}

function ListSkeleton() {
  const tc = useTranslations("common")
  return (
    <div className="flex flex-col divide-y rounded-xl border bg-card" aria-busy="true">
      <span className="sr-only">{tc("loading")}</span>
      {[0, 1, 2].map((i) => (
        <div key={i} className="flex items-center gap-4 px-4 py-3.5">
          <Skeleton className="aspect-3/4 w-16 rounded-md" />
          <div className="flex flex-1 flex-col gap-2">
            <Skeleton className="h-4 w-40" />
            <Skeleton className="h-3 w-full" />
          </div>
        </div>
      ))}
    </div>
  )
}
