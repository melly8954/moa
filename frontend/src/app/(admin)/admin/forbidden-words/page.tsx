"use client"

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { Download, ListPlus, Plus } from "lucide-react"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { toast } from "sonner"
import { api } from "@/api"
import { toApiError } from "@/api/error"
import { confirm } from "@/components/kit/confirm-dialog"
import { type Column, DataTable } from "@/components/kit/data-table"
import { ListPage } from "@/components/kit/page-header"
import { KeywordFilter, SearchField, SearchPanel, SearchRow, SelectFilter } from "@/components/kit/search-panel"
import { Button } from "@/components/ui/button"
import { useErrorMessages } from "@/lib/error-messages"
import { formatDateTime } from "@/lib/format"
import { useListSearch } from "@/lib/list-search"
import type { ForbiddenWord } from "@/types/forbidden-word"
import { BulkDialog } from "./bulk-dialog"
import { ACTIONS, ForbiddenWordDialog, TYPES } from "./forbidden-word-dialog"

// 금칙어 관리 (moa, specs/025-forbidden-words US5·US6, 권한 FORBIDDEN_WORD_MANAGE)
//   조건: 키워드 글자·종류·처리 방식. 늘 바꾼 시각 최신순. 조건과 쪽은 주소에 둔다 (011)
//   위 단추: 추가·일괄 등록·내려받기. 줄마다 수정·삭제(확인 창)
const DEFAULTS = { keyword: "", type: "", action: "" }
const NONE = "-"

// 오늘 날짜로 파일 이름을 짓는다 (서버 Content-Disposition과 같은 모양)
function fileName(): string {
  const now = new Date()
  const pad = (n: number) => String(n).padStart(2, "0")
  return `forbidden-words-${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}.txt`
}

function saveFile(blob: Blob, name: string) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement("a")
  link.href = url
  link.download = name
  link.click()
  URL.revokeObjectURL(url)
}

export default function ForbiddenWordsPage() {
  const t = useTranslations("forbiddenWord")
  const queryClient = useQueryClient()
  const { describeError } = useErrorMessages()
  const search = useListSearch({ defaults: DEFAULTS })
  const words = useQuery({
    queryKey: ["admin", "forbidden-words", search.params],
    queryFn: () => api.v1.forbiddenWordAdmin.getPage(search.params),
    placeholderData: keepPreviousData,
  })
  const [creating, setCreating] = useState(false)
  const [bulking, setBulking] = useState(false)
  const [editing, setEditing] = useState<ForbiddenWord>()
  const invalidate = () => queryClient.invalidateQueries({ queryKey: ["admin", "forbidden-words"] })
  const showError = (error: unknown) => toast.error(describeError(toApiError(error)).message)

  const remove = useMutation({
    mutationFn: (word: ForbiddenWord) => api.v1.forbiddenWordAdmin.remove(word.id),
    onSuccess: async () => {
      await invalidate()
      toast.success(t("admin.removed"))
    },
    onError: showError,
  })

  const download = useMutation({
    mutationFn: async () => {
      // 쪽·크기는 빼고 지금 조건만 보낸다 (US6-AC3)
      const filters = Object.fromEntries(Object.entries(search.filters).filter(([, v]) => v !== ""))
      const blob = await api.v1.forbiddenWordAdmin.download(filters)
      saveFile(blob, fileName())
      return (await blob.text()).split("\n").filter((line) => line !== "").length
    },
    onSuccess: (count) => toast.success(t("admin.downloaded", { count })),
    onError: showError,
  })

  const askRemove = async (word: ForbiddenWord) => {
    const ok = await confirm({
      title: t("admin.removeTitle", { keyword: word.keyword }),
      description: t("admin.removeDescription"),
      confirmLabel: t("admin.remove"),
      destructive: true,
    })
    if (ok) remove.mutate(word)
  }

  const columns: Column<ForbiddenWord>[] = [
    { key: "keyword", header: t("admin.keyword") },
    { key: "type", header: t("admin.type"), cell: (w) => t(`types.${w.type}`) },
    { key: "action", header: t("admin.action"), cell: (w) => (w.action ? t(`actions.${w.action}`) : NONE) },
    { key: "updatedAt", header: t("admin.updatedAt"), kind: "datetime", cell: (w) => formatDateTime(w.updatedAt) },
    {
      key: "manage",
      header: t("admin.manage"),
      kind: "actions",
      cell: (w) => (
        <div className="flex justify-end gap-1">
          <Button size="sm" variant="outline" onClick={() => setEditing(w)}>
            {t("admin.edit")}
          </Button>
          <Button
            size="sm"
            variant="outline"
            className="text-destructive"
            disabled={remove.isPending}
            onClick={() => void askRemove(w)}
          >
            {t("admin.remove")}
          </Button>
        </div>
      ),
    },
  ]

  return (
    <ListPage
      title={t("admin.title")}
      description={t("admin.description")}
      actions={
        <>
          <Button variant="outline" disabled={download.isPending} onClick={() => download.mutate()}>
            <Download />
            {t("admin.download")}
          </Button>
          <Button variant="outline" onClick={() => setBulking(true)}>
            <ListPlus />
            {t("admin.bulk")}
          </Button>
          <Button onClick={() => setCreating(true)}>
            <Plus />
            {t("admin.create")}
          </Button>
        </>
      }
      search={
        <SearchPanel search={search}>
          <SearchField label={t("admin.keyword")}>
            <KeywordFilter name="keyword" placeholder={t("admin.keywordPlaceholder")} />
          </SearchField>
          <SearchRow>
            <SearchField label={t("admin.type")}>
              <SelectFilter name="type" options={TYPES.map((value) => ({ value, label: t(`types.${value}`) }))} />
            </SearchField>
            <SearchField label={t("admin.action")}>
              <SelectFilter name="action" options={ACTIONS.map((value) => ({ value, label: t(`actions.${value}`) }))} />
            </SearchField>
          </SearchRow>
        </SearchPanel>
      }
    >
      <DataTable caption={t("admin.title")} columns={columns} query={words} search={search} rowKey={(w) => w.id} />
      {creating && <ForbiddenWordDialog open onOpenChange={setCreating} onSaved={invalidate} />}
      {bulking && <BulkDialog open onOpenChange={setBulking} onSaved={invalidate} />}
      {editing && (
        <ForbiddenWordDialog
          key={editing.id}
          word={editing}
          open
          onOpenChange={(open) => !open && setEditing(undefined)}
          onSaved={invalidate}
        />
      )}
    </ListPage>
  )
}
