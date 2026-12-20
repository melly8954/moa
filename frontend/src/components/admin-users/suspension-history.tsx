"use client"

import { keepPreviousData, useQuery } from "@tanstack/react-query"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { api } from "@/api"
import { Button } from "@/components/ui/button"
import { formatDateTime } from "@/lib/format"
import type { AdminSuspensionHistory } from "@/types/suspension"

// moa 021: 정지 이력 (specs/021-member-suspension contracts/screens.md "드로어", FR-015). 펼치면 읽는다
//   최근 것부터 5개씩 쪽 번호. 시각, 종류, 기간, 사유, 정지한 관리자, 끝(관리자 해제·바뀜·기간 끝남)
const PAGE_SIZE = 5

export function SuspensionHistory({ userId }: { userId: number }) {
  const t = useTranslations("userAdmin.suspension")
  const [open, setOpen] = useState(false)
  const [page, setPage] = useState(0)
  const history = useQuery({
    queryKey: ["admin", "users", userId, "suspensions", page],
    queryFn: () => api.v1.adminSuspension.history(userId, { page, size: PAGE_SIZE }),
    enabled: open,
    placeholderData: keepPreviousData,
  })
  const data = history.data
  const total = data?.totalPages ?? 0

  return (
    <div className="flex flex-col gap-2">
      <Button
        size="sm"
        variant="ghost"
        className="self-start"
        aria-expanded={open}
        aria-controls={`suspension-history-${userId}`}
        onClick={() => setOpen((value) => !value)}
      >
        {t("history")}
      </Button>
      {open && (
        <div id={`suspension-history-${userId}`} className="flex flex-col gap-2">
          {data && data.content.length === 0 && <p className="text-xs text-muted-foreground">{t("historyEmpty")}</p>}
          <ol className="flex flex-col gap-2">
            {data?.content.map((item) => (
              <HistoryItem key={item.id} item={item} />
            ))}
          </ol>
          {total > 1 && (
            <div className="flex items-center justify-between gap-2 text-xs">
              <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage(page - 1)}>
                {t("previous")}
              </Button>
              <span>{t("pageOf", { page: page + 1, total })}</span>
              <Button size="sm" variant="outline" disabled={page + 1 >= total} onClick={() => setPage(page + 1)}>
                {t("next")}
              </Button>
            </div>
          )}
        </div>
      )}
    </div>
  )
}

function HistoryItem({ item }: { item: AdminSuspensionHistory }) {
  const t = useTranslations("userAdmin.suspension")
  const admin = (name?: string | null) => name ?? t("unknownAdmin")
  return (
    <li className="flex flex-col gap-0.5 rounded-lg border p-2 text-xs">
      <span className="font-medium">
        {t(`types.${item.type}`)} · {t(`periods.${item.period}`)}
      </span>
      <span className="text-muted-foreground">
        {formatDateTime(item.startedAt)} ~ {item.endsAt ? formatDateTime(item.endsAt) : t("permanent")}
      </span>
      <span className="[overflow-wrap:anywhere] break-keep whitespace-pre-wrap">{item.reason}</span>
      <span className="text-muted-foreground">{t("historyBy", { name: admin(item.suspendedBy.name) })}</span>
      <span className="text-muted-foreground">
        {item.end
          ? item.end.by
            ? t("historyEndedBy", { end: t(`ends.${item.end.type}`), name: admin(item.end.by.name) })
            : t(`ends.${item.end.type}`)
          : t("current")}
        {item.end?.at && ` (${formatDateTime(item.end.at)})`}
      </span>
    </li>
  )
}
