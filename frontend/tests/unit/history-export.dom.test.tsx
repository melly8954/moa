import { screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { toast } from "sonner"
import { beforeEach, describe, expect, it, vi } from "vitest"
import AdminActionHistoriesPage from "@/app/(admin)/admin/action-histories/page"
import LoginHistoriesPage from "@/app/(admin)/admin/login-histories/page"
import PurgeLogsPage from "@/app/(admin)/admin/purge-logs/page"
import { ApiError } from "@/api/error"
import { fileNameFrom } from "@/lib/download"
import { renderWithIntl } from "../intl"

// moa 026: 세 이력 화면의 내려받기 메뉴 (specs/026-history-export US1·US3, contracts/screens.md)
//   파일 내용·기록·권한은 HistoryExportAcceptanceTest가 본다. 여기서는 메뉴, 보내는 조건, 저장 이름, 알림 글만 본다
const navigation = vi.hoisted(() => ({ query: "", path: "/admin/login-histories" }))
const apis = vi.hoisted(() => ({
  adminActionHistory: { getPage: vi.fn() },
  loginHistory: { getPage: vi.fn() },
  purgeLog: { getPage: vi.fn() },
  historyExport: { download: vi.fn() },
}))
const download = vi.hoisted(() => ({ saveBlob: vi.fn() }))
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: vi.fn(), replace: vi.fn() }),
  usePathname: () => navigation.path,
  useSearchParams: () => new URLSearchParams(navigation.query),
}))
vi.mock("sonner", () => ({ toast: { success: vi.fn(), error: vi.fn() } }))
vi.mock("@/lib/me", () => ({ useHasPermission: () => true }))
vi.mock("@/api", () => ({ api: { v1: apis } }))
vi.mock("@/lib/download", async (importOriginal) => ({
  ...(await importOriginal<typeof import("@/lib/download")>()),
  saveBlob: download.saveBlob,
}))

const EMPTY = { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 }

async function choose(format: "엑셀(.xlsx)" | "PDF") {
  await userEvent.click(await screen.findByRole("button", { name: /내려받기/ }))
  await userEvent.click(await screen.findByRole("menuitem", { name: format }))
}

describe("이력 내려받기 메뉴", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    navigation.query = ""
    for (const api of [apis.adminActionHistory, apis.loginHistory, apis.purgeLog]) api.getPage.mockResolvedValue(EMPTY)
    apis.historyExport.download.mockResolvedValue({
      blob: new Blob(["x"]),
      fileName: "login-histories-20261227-1830.xlsx",
    })
  })

  it("US1-AC4 접속 이력은 지금 조건(쪽·크기 빼고)과 고른 형식으로 받아 서버가 준 이름으로 저장하고 알린다", async () => {
    navigation.path = "/admin/login-histories"
    navigation.query = "success=false&loginId=kim&page=3&size=50"
    renderWithIntl(<LoginHistoriesPage />)

    await choose("엑셀(.xlsx)")

    await waitFor(() =>
      expect(apis.historyExport.download).toHaveBeenCalledWith("login-histories", "xlsx", {
        success: "false",
        loginId: "kim",
      }),
    )
    expect(download.saveBlob).toHaveBeenCalledWith(expect.any(Blob), "login-histories-20261227-1830.xlsx")
    expect(toast.success).toHaveBeenCalledWith("내려받았어요")
  })

  it("US1-AC5 파기 이력도 메뉴가 있고 PDF로 고르면 그 조건으로 받는다", async () => {
    navigation.path = "/admin/purge-logs"
    navigation.query = "target=NOTIFICATION&from=2026-12-01&to=2026-12-27"
    renderWithIntl(<PurgeLogsPage />)

    await choose("PDF")

    await waitFor(() =>
      expect(apis.historyExport.download).toHaveBeenCalledWith("purge-logs", "pdf", {
        target: "NOTIFICATION",
        from: "2026-12-01",
        to: "2026-12-27",
      }),
    )
  })

  it("US1-AC6 작업 이력은 드로어 링크 조건(대상 계정 ID)을 함께 보내고, 화면용 대상 이름은 보내지 않는다", async () => {
    navigation.path = "/admin/action-histories"
    navigation.query = "targetUserId=10&targetLabel=kim_user&actionType=SUSPEND"
    renderWithIntl(<AdminActionHistoriesPage />)

    await choose("엑셀(.xlsx)")

    await waitFor(() =>
      expect(apis.historyExport.download).toHaveBeenCalledWith("action-histories", "xlsx", {
        targetUserId: "10",
        actionType: "SUSPEND",
      }),
    )
  })

  it("US3-AC1 한도를 넘으면(B801) 형식별 최대 줄 수를 알리고 저장하지 않는다", async () => {
    navigation.path = "/admin/login-histories"
    apis.historyExport.download.mockRejectedValue(
      new ApiError(400, "B801", { code: "B801", message: "한 번에 받을 수 있는 줄 수를 넘었습니다." } as never),
    )
    renderWithIntl(<LoginHistoriesPage />)

    await choose("PDF")

    await waitFor(() =>
      expect(toast.error).toHaveBeenCalledWith(
        "한 번에 받을 수 있는 줄 수를 넘었어요. 엑셀은 10,000줄, PDF는 2,000줄까지예요. 기간이나 조건을 좁혀 주세요.",
      ),
    )
    expect(download.saveBlob).not.toHaveBeenCalled()
  })

  it('만드는 동안에는 단추가 "만드는 중…"으로 바뀌고 눌리지 않는다', async () => {
    navigation.path = "/admin/purge-logs"
    let finish: (value: unknown) => void = () => {}
    apis.historyExport.download.mockReturnValue(new Promise((resolve) => (finish = resolve)))
    renderWithIntl(<PurgeLogsPage />)

    await choose("엑셀(.xlsx)")

    const button = await screen.findByRole("button", { name: /만드는 중/ })
    expect(button).toBeDisabled()
    finish({ blob: new Blob(["x"]), fileName: "purge-logs-20261227-1830.xlsx" })
    expect(await screen.findByRole("button", { name: /내려받기/ })).toBeEnabled()
  })

  it("파일 이름은 Content-Disposition에서 읽고, 없으면 null이다", () => {
    expect(fileNameFrom('attachment; filename="purge-logs-20261227-1830.pdf"')).toBe("purge-logs-20261227-1830.pdf")
    expect(fileNameFrom("attachment; filename*=UTF-8''a%20b.xlsx")).toBe("a b.xlsx")
    expect(fileNameFrom(undefined)).toBeNull()
  })
})
