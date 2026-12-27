"use client"

import Link from "next/link"
import { keepPreviousData, useQuery } from "@tanstack/react-query"
import { X } from "lucide-react"
import { useTranslations } from "next-intl"
import { api } from "@/api"
import { type Column, DataTable } from "@/components/kit/data-table"
import { ListPage } from "@/components/kit/page-header"
import {
  KeywordFilter,
  PeriodFilter,
  SearchField,
  SearchPanel,
  SearchRow,
  SelectFilter,
} from "@/components/kit/search-panel"
import { Badge } from "@/components/ui/badge"
import { formatDateTime } from "@/lib/format"
import { useListSearch } from "@/lib/list-search"
import type {
  ActionSuspensionPeriod,
  ActionSuspensionType,
  AdminActionHistory,
  AdminActionType,
} from "@/types/admin-action-history"
import type { ForbiddenWordAction, ForbiddenWordType } from "@/types/forbidden-word"

// 관리자 작업 이력 (moa, specs/023-admin-action-history US3·US4, 권한 ADMIN_ACTION_HISTORY_READ)
// 조건: 기간·작업 종류·작업자 아이디·대상 아이디, 드로어 링크로 온 대상 계정. 처음 기간은 파기 이력과 같다. 늘 최신순이고 보기만 한다
// targetLabel은 칩에 보일 글일 뿐이라 API에 보내지 않는다 (contracts "화면")
const DEFAULTS = {
  from: "",
  to: "",
  actionType: "",
  actorLoginId: "",
  targetLoginId: "",
  targetUserId: "",
  targetLabel: "",
}
const ACTION_TYPES: AdminActionType[] = [
  "SUSPEND",
  "SUSPENSION_CHANGE",
  "SUSPENSION_RELEASE",
  "ADMIN_DELETE",
  "RESTORE",
  "LOCK",
  "UNLOCK",
  // moa 019 US7 (2026-12-27): 로그인 실패 잠금 풀기
  "LOGIN_FAILURE_UNLOCK",
  // moa 018 US6 (2026-12-27): 회원의 탈퇴 신청·탈퇴 취소
  "WITHDRAWAL_REQUEST",
  "WITHDRAWAL_CANCEL",
  // moa 025 US7 (2026-12-27): 금칙어 작업. 대상 계정이 없다
  "FORBIDDEN_WORD_CREATE",
  "FORBIDDEN_WORD_UPDATE",
  "FORBIDDEN_WORD_DELETE",
  "FORBIDDEN_WORD_BULK_CREATE",
]
const NONE = "-"

export default function AdminActionHistoriesPage() {
  const t = useTranslations("adminActionHistory")
  const tw = useTranslations("forbiddenWord")
  const search = useListSearch({ defaults: DEFAULTS })
  const { targetLabel, ...params } = search.params
  const histories = useQuery({
    queryKey: ["admin", "action-histories", params],
    queryFn: () => api.v1.adminActionHistory.getPage(params),
    placeholderData: keepPreviousData,
  })

  const account = (loginId?: string | null, nickname?: string | null, tag?: string | null) => {
    if (loginId == null) return t("purgedAccount")
    return nickname && tag ? `${loginId} · ${nickname}#${tag}` : loginId
  }
  const suspension = (type?: ActionSuspensionType | null, period?: ActionSuspensionPeriod | null) =>
    type && period ? `${t(`suspensionTypes.${type}`)} · ${t(`suspensionPeriods.${period}`)}` : NONE
  const details = (h: AdminActionHistory) => {
    const d = h.details
    switch (h.actionType) {
      case "SUSPEND":
        return d.suspensionEndsAt
          ? t("detail.suspendUntil", {
              suspension: suspension(d.suspensionType, d.suspensionPeriod),
              endsAt: formatDateTime(d.suspensionEndsAt),
            })
          : suspension(d.suspensionType, d.suspensionPeriod)
      case "SUSPENSION_CHANGE":
        return t("detail.change", {
          previous: suspension(d.previousSuspensionType, d.previousSuspensionPeriod),
          next: suspension(d.suspensionType, d.suspensionPeriod),
        })
      case "SUSPENSION_RELEASE":
        return t("detail.release", { suspension: suspension(d.suspensionType, d.suspensionPeriod) })
      case "RESTORE":
      // moa 018 US6: 관리자가 한 탈퇴 취소는 복구와 같은 잠금 처리, 회원 스스로 한 것은 없다
      case "WITHDRAWAL_CANCEL":
        return d.restoreLock ? t(`restoreLocks.${d.restoreLock}`) : NONE
      // moa 025 US7-AC1·AC2: 종류·처리 방식, 수정이면 바뀌기 전 → 바뀐 뒤
      case "FORBIDDEN_WORD_CREATE":
      case "FORBIDDEN_WORD_DELETE":
      case "FORBIDDEN_WORD_BULK_CREATE":
        return h.forbiddenWord ? forbiddenWordKind(h.forbiddenWord.type, h.forbiddenWord.action) : NONE
      case "FORBIDDEN_WORD_UPDATE": {
        const w = h.forbiddenWord
        if (!w) return NONE
        return t("detail.forbiddenWordChange", {
          previous: `${w.previousKeyword ?? ""} · ${forbiddenWordKind(w.previousType, w.previousAction)}`,
          next: `${w.keyword ?? ""} · ${forbiddenWordKind(w.type, w.action)}`,
        })
      }
      default:
        return NONE
    }
  }
  // moa 025: 예외 단어는 처리 방식이 없다
  const forbiddenWordKind = (type?: ForbiddenWordType | null, action?: ForbiddenWordAction | null) =>
    type
      ? action
        ? t("detail.forbiddenWord", { type: tw(`types.${type}`), action: tw(`actions.${action}`) })
        : tw(`types.${type}`)
      : NONE
  // moa 025 US7: 대상 계정이 없는 기록(금칙어)은 키워드, 일괄 등록은 "N개 등록, M개 건너뜀"
  const target = (h: AdminActionHistory) => {
    if (h.target) return account(h.target.loginId, h.target.nickname, h.target.nicknameTag)
    const w = h.forbiddenWord
    if (!w) return NONE
    if (h.actionType === "FORBIDDEN_WORD_BULK_CREATE")
      return t("detail.bulkTarget", { created: w.bulkCreatedCount ?? 0, skipped: w.bulkSkippedCount ?? 0 })
    return w.keyword ?? NONE
  }

  const columns: Column<AdminActionHistory>[] = [
    {
      key: "createdAt",
      header: t("createdAt"),
      kind: "datetime",
      cell: (h) => formatDateTime(h.createdAt, { seconds: true }),
    },
    { key: "actionType", header: t("actionType"), cell: (h) => t(`actionTypes.${h.actionType}`) },
    {
      key: "target",
      header: t("target"),
      cell: target,
    },
    // moa 018 US6-AC9: 회원 스스로 한 작업(탈퇴 신청·취소)은 작업자가 대상과 같은 계정이라 "본인"
    {
      key: "actor",
      header: t("actor"),
      cell: (h) => (h.actor.userId === h.target?.userId ? t("self") : account(h.actor.loginId)),
    },
    { key: "reason", header: t("reason"), cell: (h) => h.reason ?? NONE },
    { key: "details", header: t("details"), cell: details },
  ]

  return (
    <ListPage
      title={t("title")}
      description={t.rich("description", { link: (chunks) => <Link href="/admin/users">{chunks}</Link> })}
      search={
        <SearchPanel search={search}>
          {/* 사용자 관리 드로어에서 왔을 때만. 지우면 대상 계정 조건이 빠진다 (US4) */}
          {search.filters.targetUserId && (
            <SearchField label={t("targetAccount")}>
              <Badge variant="outline" className="h-7 gap-1 pr-1 font-normal">
                {t("targetChip", { label: targetLabel || search.filters.targetUserId })}
                <button
                  type="button"
                  className="rounded-full p-0.5 hover:bg-muted"
                  aria-label={t("clearTarget")}
                  onClick={() => search.submit({ targetUserId: "", targetLabel: "" })}
                >
                  <X />
                </button>
              </Badge>
            </SearchField>
          )}
          {/* 기간은 빠른 단추와 날짜 칸이 한 줄에 놓이게 한 줄을 다 쓴다 (011 FR-010) */}
          <SearchField label={t("period")}>
            <PeriodFilter from="from" to="to" />
          </SearchField>
          {/* 작업 종류는 7개라 선택 상자 (kit: 선택지 5개 이상) */}
          <SearchField label={t("actionType")}>
            <SelectFilter
              name="actionType"
              options={ACTION_TYPES.map((type) => ({ value: type, label: t(`actionTypes.${type}`) }))}
            />
          </SearchField>
          <SearchRow>
            <SearchField label={t("actorLoginId")}>
              <KeywordFilter name="actorLoginId" placeholder={t("loginIdPlaceholder")} />
            </SearchField>
            <SearchField label={t("targetLoginId")}>
              <KeywordFilter name="targetLoginId" placeholder={t("loginIdPlaceholder")} />
            </SearchField>
          </SearchRow>
        </SearchPanel>
      }
    >
      <DataTable caption={t("title")} columns={columns} query={histories} search={search} rowKey={(h) => h.id} />
    </ListPage>
  )
}
