import { fileNameFrom } from "@/lib/download"
import type { ExportedFile, ExportFormat, ExportHistory } from "@/types/history-export"
import { http } from "./client"

// 이력 내보내기 (moa, specs/026-history-export, 권한은 그 이력의 조회 권한). api.v1.historyExport로 부른다
// 본문은 바이트로 받는다. 오류 본문(JSON)은 바이트를 글로 풀어 넘겨, 공용 오류 처리(toApiError·토큰 갱신)가 코드를 읽게 한다
const CONTENT_TYPES: Record<ExportFormat, string> = {
  xlsx: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
  pdf: "application/pdf",
}

function decodeErrorBody(data: unknown, _headers: unknown, status?: number) {
  if (status !== undefined && status >= 400 && data instanceof ArrayBuffer) {
    try {
      return JSON.parse(new TextDecoder().decode(data)) as unknown
    } catch {
      return data
    }
  }
  return data
}

// 서버 이름을 못 읽으면 같은 규칙({history}-{yyyyMMdd-HHmm}.{format})으로 만든다. 시각은 이 컴퓨터의 시각이다
function fallbackName(history: ExportHistory, format: ExportFormat) {
  const now = new Date()
  const pad = (n: number) => String(n).padStart(2, "0")
  const stamp = `${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}-${pad(now.getHours())}${pad(now.getMinutes())}`
  return `${history}-${stamp}.${format}`
}

export const historyExportApi = {
  download: async (
    history: ExportHistory,
    format: ExportFormat,
    params: Record<string, string | number | undefined>,
  ): Promise<ExportedFile> => {
    const res = await http.get<ArrayBuffer>(`/api/v1/admin/${history}/export`, {
      params: { ...params, format },
      responseType: "arraybuffer",
      transformResponse: [decodeErrorBody],
    })
    const header = res.headers["content-disposition"] as string | undefined
    return {
      blob: new Blob([res.data], { type: CONTENT_TYPES[format] }),
      fileName: fileNameFrom(header) ?? fallbackName(history, format),
    }
  },
}
