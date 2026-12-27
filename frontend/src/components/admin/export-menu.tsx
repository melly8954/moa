"use client"

import { useMutation } from "@tanstack/react-query"
import { ChevronDown, Download } from "lucide-react"
import { useTranslations } from "next-intl"
import { toast } from "sonner"
import { api } from "@/api"
import { toApiError } from "@/api/error"
import { Button } from "@/components/ui/button"
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from "@/components/ui/dropdown-menu"
import { EXPORT_MAX_ROWS, saveBlob } from "@/lib/download"
import { useErrorMessages } from "@/lib/error-messages"
import type { ExportFormat, ExportHistory } from "@/types/history-export"

// 이력 화면의 "내려받기" (moa, specs/026-history-export contracts/screens.md). 목록 화면 ListPage의 actions에 둔다
// 지금 검색 조건(쪽·크기·정렬은 뺀다)과 고른 형식으로 받고, 서버가 준 이름으로 저장한다
// 한도를 넘으면(B801) 형식별 최대 줄 수를 알려 준다. 줄 수는 응답에 없어 성공 토스트에 쓰지 않는다
type Props = {
  history: ExportHistory
  params: Record<string, unknown>
}

const OMIT = new Set(["page", "size", "sort"])

export function ExportMenu({ history, params }: Props) {
  const t = useTranslations("historyExport")
  const { describeError } = useErrorMessages()
  const download = useMutation({
    mutationFn: async (format: ExportFormat) => {
      const query: Record<string, string | number | undefined> = {}
      for (const [key, value] of Object.entries(params)) {
        if (OMIT.has(key) || value === undefined || value === null || value === "") continue
        query[key] = typeof value === "number" ? value : String(value)
      }
      const file = await api.v1.historyExport.download(history, format, query)
      saveBlob(file.blob, file.fileName)
    },
    onSuccess: () => toast.success(t("done")),
    onError: (error) => {
      const apiError = toApiError(error)
      if (apiError.code === "B801") {
        toast.error(t("tooManyRows", { xlsx: EXPORT_MAX_ROWS.xlsx, pdf: EXPORT_MAX_ROWS.pdf }))
        return
      }
      toast.error(describeError(apiError).message)
    },
  })

  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        render={<Button variant="outline" disabled={download.isPending} aria-busy={download.isPending} />}
      >
        <Download />
        {download.isPending ? t("pending") : t("button")}
        <ChevronDown />
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end">
        <DropdownMenuItem onClick={() => download.mutate("xlsx")}>{t("xlsx")}</DropdownMenuItem>
        <DropdownMenuItem onClick={() => download.mutate("pdf")}>{t("pdf")}</DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
