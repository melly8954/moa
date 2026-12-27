// 파일 내려받기 도우미 (moa 026, specs/026-history-export research R14)

// 이력 내보내기 최대 줄 수. 백엔드 HistoryExportService의 MAX_XLSX_ROWS·MAX_PDF_ROWS와 함께 바꾼다 (research R1)
export const EXPORT_MAX_ROWS = { xlsx: 10_000, pdf: 2_000 } as const

// 받은 파일을 브라우저 내려받기로 저장한다
export function saveBlob(blob: Blob, name: string) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement("a")
  link.href = url
  link.download = name
  document.body.append(link)
  link.click()
  link.remove()
  URL.revokeObjectURL(url)
}

// Content-Disposition의 파일 이름. 없거나 읽지 못하면 null (서버는 영문 이름만 준다)
export function fileNameFrom(contentDisposition?: string | null): string | null {
  if (!contentDisposition) return null
  const encoded = /filename\*=UTF-8''([^;]+)/i.exec(contentDisposition)
  if (encoded) return decodeURIComponent(encoded[1].trim())
  const plain = /filename="?([^";]+)"?/i.exec(contentDisposition)
  return plain ? plain[1].trim() : null
}
