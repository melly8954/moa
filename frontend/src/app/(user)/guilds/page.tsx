"use client"

import { keepPreviousData, useQuery } from "@tanstack/react-query"
import { Castle, Plus, Search } from "lucide-react"
import { usePathname, useRouter, useSearchParams } from "next/navigation"
import { useTranslations } from "next-intl"
import { Suspense, useState } from "react"
import { api } from "@/api"
import { CodeSelect } from "@/components/code/code-select"
import { GuildCard } from "@/components/guild/guild-display"
import { GuildFormDialog } from "@/components/guild/guild-form-dialog"
import { PageHeader } from "@/components/kit/page-header"
import { QueryState } from "@/components/kit/query-state"
import { Button } from "@/components/ui/button"
import { Empty, EmptyContent, EmptyDescription, EmptyHeader, EmptyMedia } from "@/components/ui/empty"
import { Field, FieldLabel } from "@/components/ui/field"
import { Input } from "@/components/ui/input"
import { Skeleton } from "@/components/ui/skeleton"
import { signInPath } from "@/lib/next-path"
import { useAuthStore } from "@/stores/auth"

const SIZE = 12
const PATH = "/guilds"

// 길드 찾기 (specs/024-guild US2-AC1·AC2, 화면 "길드 찾기"). 로그인 없이 연다
//   업무 목록: 이름 검색, 게임 거르기, 쪽 번호. 조건과 쪽은 주소(?name=&game=&page=)에 둔다
//   로그인하지 않은 사람이 "길드 만들기"를 누르면 로그인한 뒤 돌아온다
export default function GuildsPage() {
  return (
    <Suspense>
      <GuildList />
    </Suspense>
  )
}

function GuildList() {
  const t = useTranslations("guild.list")
  const tt = useTranslations("table")
  const router = useRouter()
  const pathname = usePathname()
  const params = useSearchParams()
  const signedIn = useAuthStore((s) => s.status === "signedIn")
  const name = params.get("name") ?? ""
  const gameCode = params.get("game") ?? ""
  const page = Math.max(0, Number(params.get("page") ?? "0") || 0)
  const [keyword, setKeyword] = useState(name)
  const [creating, setCreating] = useState(false)

  const guilds = useQuery({
    queryKey: ["guilds", "list", { name, gameCode, page }],
    queryFn: () => api.v1.guild.search({ name: name || undefined, gameCode: gameCode || undefined, page, size: SIZE }),
    placeholderData: keepPreviousData,
  })

  const go = (next: { name?: string; game?: string; page?: number }) => {
    const query = new URLSearchParams()
    const n = next.name ?? name
    const g = next.game ?? gameCode
    const p = next.page ?? 0
    if (n) query.set("name", n)
    if (g) query.set("game", g)
    if (p > 0) query.set("page", String(p))
    const qs = query.toString()
    router.push(qs ? `${pathname}?${qs}` : pathname)
  }

  const openCreate = () => (signedIn ? setCreating(true) : router.push(signInPath(PATH)))
  const createButton = (
    <Button onClick={openCreate}>
      <Plus aria-hidden />
      {t("create")}
    </Button>
  )

  return (
    <div className="flex flex-col gap-(--page-gap)">
      <PageHeader title={t("title")} description={t("description")} actions={createButton} />

      <div className="flex flex-col gap-3">
        <form
          role="search"
          className="flex items-end gap-2"
          onSubmit={(e) => {
            e.preventDefault()
            go({ name: keyword.trim() })
          }}
        >
          <Field className="max-w-sm">
            <FieldLabel htmlFor="guild-search">{t("searchLabel")}</FieldLabel>
            <Input
              id="guild-search"
              type="search"
              value={keyword}
              maxLength={20}
              placeholder={t("searchPlaceholder")}
              onChange={(e) => setKeyword(e.target.value)}
            />
          </Field>
          <Button type="submit" variant="outline" className="h-10">
            <Search aria-hidden />
            {t("search")}
          </Button>
        </form>
        <Field>
          <FieldLabel id="guild-game-filter-label" htmlFor="guild-game-filter">
            {t("game")}
          </FieldLabel>
          <CodeSelect
            groupCode="GAME"
            id="guild-game-filter"
            value={gameCode}
            onChange={(value) => go({ game: value })}
            placeholder={t("allGames")}
          />
        </Field>
      </div>

      <QueryState query={guilds} loading={<GuildCardsSkeleton />}>
        {(data) =>
          data.content.length === 0 ? (
            <Empty>
              <EmptyHeader>
                <EmptyMedia variant="icon">
                  <Castle aria-hidden />
                </EmptyMedia>
                <EmptyDescription>{t(name || gameCode ? "emptyFiltered" : "empty")}</EmptyDescription>
              </EmptyHeader>
              <EmptyContent>
                {name || gameCode ? (
                  <Button
                    variant="outline"
                    onClick={() => {
                      setKeyword("")
                      router.push(pathname)
                    }}
                  >
                    {t("clearFilters")}
                  </Button>
                ) : (
                  <Button variant="soft" onClick={openCreate}>
                    {t("create")}
                  </Button>
                )}
              </EmptyContent>
            </Empty>
          ) : (
            <>
              <ul className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
                {data.content.map((guild) => (
                  <li key={guild.id}>
                    <GuildCard guild={guild} />
                  </li>
                ))}
              </ul>
              {data.totalPages > 1 && (
                <nav aria-label={tt("pagination")} className="flex items-center justify-center gap-2">
                  <Button variant="outline" size="sm" disabled={page === 0} onClick={() => go({ page: page - 1 })}>
                    {tt("previous")}
                  </Button>
                  <span className="text-sm tabular-nums">
                    {page + 1} / {data.totalPages}
                  </span>
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={page + 1 >= data.totalPages}
                    onClick={() => go({ page: page + 1 })}
                  >
                    {tt("next")}
                  </Button>
                </nav>
              )}
            </>
          )
        }
      </QueryState>

      {creating && (
        <GuildFormDialog
          open={creating}
          onOpenChange={setCreating}
          mode="create"
          onSubmit={(data) => api.v1.guild.create(data)}
          onSaved={(guild) => router.push(`/guilds/${guild.id}`)}
        />
      )}
    </div>
  )
}

// 처음 불러오는 동안: 카드와 같은 모양 여섯 개
function GuildCardsSkeleton() {
  const tc = useTranslations("common")
  return (
    <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3" aria-busy="true">
      <span className="sr-only">{tc("loading")}</span>
      {[0, 1, 2, 3, 4, 5].map((i) => (
        <div key={i} className="flex flex-col gap-3 rounded-xl border bg-card p-4">
          <div className="flex items-center gap-3">
            <Skeleton className="size-10 rounded-xl" />
            <Skeleton className="h-4 flex-1" />
          </div>
          <Skeleton className="h-10" />
          <Skeleton className="h-3 w-20" />
        </div>
      ))}
    </div>
  )
}
