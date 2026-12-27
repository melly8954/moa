// 이력 내보내기 (moa, specs/026-history-export contracts/history-export-api.md)

// 쿼리 format 값
export type ExportFormat = "xlsx" | "pdf"

// 내려받을 이력. 파일 이름 앞부분과 API 경로가 같다
export type ExportHistory = "action-histories" | "login-histories" | "purge-logs"

// 받은 파일: 본문과 서버가 정한 이름(Content-Disposition. 읽지 못하면 화면이 같은 규칙으로 만든다)
export type ExportedFile = { blob: Blob; fileName: string }
