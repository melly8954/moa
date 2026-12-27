import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import AdminActionHistoriesPage from "@/app/(admin)/admin/action-histories/page"
import { UserDrawer } from "@/app/(admin)/admin/users/user-drawer"
import { addDays, today } from "@/lib/date"
import { formatDateTime } from "@/lib/format"
import type { AdminActionHistory } from "@/types/admin-action-history"
import type { AdminUser } from "@/types/user-admin"
import { renderWithIntl } from "../intl"

// moa 023: 관리자 작업 이력 화면과 사용자 관리 드로어 링크 (specs/023-admin-action-history US3·US4, contracts "화면")
//   기록·조건·권한 규칙은 AdminActionHistoryAcceptanceTest가 본다. 여기서는 보이는 글과 주소만 본다
const navigation = vi.hoisted(() => ({ query: "", push: vi.fn(), replace: vi.fn() }))
const permissions = vi.hoisted(() => ({ granted: new Set<string>() }))
const adminActionHistory = vi.hoisted(() => ({ getPage: vi.fn() }))
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: navigation.push, replace: navigation.replace }),
  usePathname: () => "/admin/action-histories",
  useSearchParams: () => new URLSearchParams(navigation.query),
}))
vi.mock("sonner", () => ({ toast: { success: vi.fn(), error: vi.fn() } }))
vi.mock("@/lib/me", () => ({ useHasPermission: (key: string) => permissions.granted.has(key) }))
vi.mock("@/api", () => ({
  api: {
    v1: {
      adminActionHistory,
      adminSuspension: { current: vi.fn().mockResolvedValue(null), history: vi.fn() },
      role: { list: vi.fn().mockResolvedValue([]), userRoles: vi.fn().mockResolvedValue([]) },
      userAdmin: { get: vi.fn() },
    },
  },
}))

const ENDS_AT = "2026-12-21T10:15:00+09:00"
const NO_DETAILS: AdminActionHistory["details"] = {
  suspensionType: null,
  suspensionPeriod: null,
  suspensionEndsAt: null,
  previousSuspensionType: null,
  previousSuspensionPeriod: null,
  restoreLock: null,
}
const ADMIN = { userId: 2, loginId: "admin" }
const KIM = { userId: 10, loginId: "kim_user", nickname: "모아킴", nicknameTag: "0001" }

function history(id: number, patch: Partial<AdminActionHistory>): AdminActionHistory {
  return {
    id,
    createdAt: "2026-12-14T09:00:05+09:00",
    actionType: "LOCK",
    actor: ADMIN,
    target: KIM,
    reason: null,
    details: NO_DETAILS,
    ...patch,
  }
}

function page(content: AdminActionHistory[]) {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages: 1 }
}

const MEMBER: AdminUser = {
  id: 10,
  loginId: "kim_user",
  name: "모아킴",
  role: "USER",
  locked: false,
  passwordChangeRequired: false,
  hasPassword: true,
  createdAt: "2026-11-01T10:00:00+09:00",
  accessRoles: [],
  superAdmin: false,
  socialProviders: [],
  restorable: false,
}

function renderDrawer() {
  return renderWithIntl(
    <UserDrawer
      user={MEMBER}
      onClose={vi.fn()}
      isSelf={false}
      extraActions={[]}
      onToggleLock={vi.fn()}
      onResetPassword={vi.fn()}
      onRemove={vi.fn()}
    />,
  )
}

describe("관리자 작업 이력", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    navigation.query = ""
    permissions.granted = new Set()
  })

  it("US3-AC1 목록은 작업 시각·종류·대상 계정·작업자·사유·세부 칸과 작업 종류별 세부 글을 보인다", async () => {
    adminActionHistory.getPage.mockResolvedValue(
      page([
        history(1, {
          actionType: "SUSPEND",
          reason: "욕설 반복",
          details: {
            ...NO_DETAILS,
            suspensionType: "READ_ONLY",
            suspensionPeriod: "DAYS_7",
            suspensionEndsAt: ENDS_AT,
          },
        }),
        history(2, {
          actionType: "SUSPENSION_CHANGE",
          reason: "운영 정책 위반",
          details: {
            ...NO_DETAILS,
            suspensionType: "ACCESS_BLOCKED",
            suspensionPeriod: "PERMANENT",
            previousSuspensionType: "READ_ONLY",
            previousSuspensionPeriod: "DAYS_7",
          },
        }),
        history(3, {
          actionType: "SUSPENSION_RELEASE",
          details: { ...NO_DETAILS, suspensionType: "READ_ONLY", suspensionPeriod: "DAYS_7" },
        }),
        history(4, { actionType: "RESTORE", details: { ...NO_DETAILS, restoreLock: "UNLOCKED" } }),
        history(5, {
          actionType: "LOCK",
          target: { userId: 20, loginId: "ops_admin", nickname: null, nicknameTag: null },
        }),
      ]),
    )
    renderWithIntl(<AdminActionHistoriesPage />)

    await screen.findByText("ops_admin")
    const table = screen.getByRole("table")
    for (const header of ["작업 시각", "작업 종류", "대상 계정", "작업자", "사유", "세부"]) {
      expect(within(table).getByRole("columnheader", { name: header })).toBeInTheDocument()
    }
    expect(within(table).getByText(`읽기 전용 · 7일 · ${formatDateTime(ENDS_AT)}까지`)).toBeInTheDocument()
    expect(within(table).getByText("읽기 전용 · 7일 → 접속 차단 · 영구")).toBeInTheDocument()
    expect(within(table).getByText("푼 정지: 읽기 전용 · 7일")).toBeInTheDocument()
    expect(within(table).getByText("잠금도 함께 풂")).toBeInTheDocument()
    expect(within(table).getAllByText("kim_user · 모아킴#0001").length).toBeGreaterThan(0)
    expect(within(table).getByText("ops_admin")).toBeInTheDocument()
    expect(within(table).getAllByText(formatDateTime("2026-12-14T09:00:05+09:00", { seconds: true }))).toHaveLength(5)
    expect(screen.queryByRole("button", { name: /수정|삭제/ })).not.toBeInTheDocument()
  })

  it("US3-AC6 대상이 파기된 기록은 대상 계정이 '파기된 계정', 사유가 '-'로 보이고 나머지는 그대로다", async () => {
    adminActionHistory.getPage.mockResolvedValue(
      page([
        history(1, {
          actionType: "ADMIN_DELETE",
          target: { userId: 10, loginId: null, nickname: null, nicknameTag: null },
          reason: null,
        }),
      ]),
    )
    renderWithIntl(<AdminActionHistoriesPage />)

    const row = (await screen.findByText("파기된 계정")).closest("tr")!
    expect(within(row).getByText("관리자 삭제")).toBeInTheDocument()
    expect(within(row).getByText("admin")).toBeInTheDocument()
    expect(within(row).getAllByText("-").length).toBe(2)
  })

  // moa 018 US6-AC9 (2026-12-27): 회원 스스로 한 탈퇴 신청·취소는 작업자 칸이 "본인", 관리자가 한 탈퇴 취소는 잠금 처리를 보인다
  it('018 US6-AC9 탈퇴 신청·탈퇴 취소가 보이고, 작업자가 대상과 같은 계정이면 작업자 칸이 "본인"이다', async () => {
    const self = { userId: KIM.userId, loginId: KIM.loginId }
    adminActionHistory.getPage.mockResolvedValue(
      page([
        history(1, { actionType: "WITHDRAWAL_REQUEST", actor: self }),
        history(2, { actionType: "WITHDRAWAL_CANCEL", actor: self }),
        history(3, { actionType: "WITHDRAWAL_CANCEL", details: { ...NO_DETAILS, restoreLock: "KEPT" } }),
      ]),
    )
    renderWithIntl(<AdminActionHistoriesPage />)

    await screen.findAllByText("본인")
    const table = screen.getByRole("table")
    const request = within(table).getByText("탈퇴 신청").closest("tr")!
    expect(within(request).getByText("본인")).toBeInTheDocument()
    const [selfCancel, adminCancel] = within(table)
      .getAllByText("탈퇴 취소")
      .map((cell) => cell.closest("tr")!)
    expect(within(selfCancel).getByText("본인")).toBeInTheDocument()
    expect(within(adminCancel).getByText("admin")).toBeInTheDocument()
    expect(within(adminCancel).getByText("잠금은 그대로 둠")).toBeInTheDocument()
    expect(within(adminCancel).queryByText("본인")).not.toBeInTheDocument()
  })

  // moa 025 US7 (2026-12-27): 금칙어 작업은 대상 계정이 없어 대상 칸에 키워드(일괄 등록은 수)를 보인다
  const word = (patch: Partial<NonNullable<AdminActionHistory["forbiddenWord"]>>) => ({
    keyword: null,
    type: "PROFANITY" as const,
    action: null,
    previousKeyword: null,
    previousType: null,
    previousAction: null,
    bulkCreatedCount: null,
    bulkSkippedCount: null,
    ...patch,
  })

  it("025 US7-AC1 금칙어 추가·수정·삭제는 대상 칸에 키워드, 세부에 종류·처리 방식(수정은 바뀌기 전 → 바뀐 뒤)을 보인다", async () => {
    adminActionHistory.getPage.mockResolvedValue(
      page([
        history(1, {
          actionType: "FORBIDDEN_WORD_CREATE",
          target: null,
          forbiddenWord: word({ keyword: "새욕설", action: "BLOCK" }),
        }),
        history(2, {
          actionType: "FORBIDDEN_WORD_UPDATE",
          target: null,
          forbiddenWord: word({
            keyword: "고친말",
            action: "MASK",
            previousKeyword: "고칠말",
            previousType: "PROFANITY",
            previousAction: "BLOCK",
          }),
        }),
        history(3, {
          actionType: "FORBIDDEN_WORD_DELETE",
          target: null,
          forbiddenWord: word({ keyword: "시발점", type: "EXCEPTION" }),
        }),
      ]),
    )
    renderWithIntl(<AdminActionHistoriesPage />)

    await screen.findByText("새욕설")
    const table = screen.getByRole("table")
    const created = within(table).getByText("금칙어 추가").closest("tr")!
    expect(within(created).getByText("새욕설")).toBeInTheDocument()
    expect(within(created).getByText("욕설 · 막기")).toBeInTheDocument()
    expect(within(created).getByText("admin")).toBeInTheDocument()
    const updated = within(table).getByText("금칙어 수정").closest("tr")!
    expect(within(updated).getByText("고친말")).toBeInTheDocument()
    expect(within(updated).getByText("고칠말 · 욕설 · 막기 → 고친말 · 욕설 · 가리기")).toBeInTheDocument()
    const deleted = within(table).getByText("금칙어 삭제").closest("tr")!
    expect(within(deleted).getByText("시발점")).toBeInTheDocument()
    expect(within(deleted).getByText("예외 단어")).toBeInTheDocument()
    expect(screen.queryByText("파기된 계정")).not.toBeInTheDocument()
  })

  it("025 US7-AC2 금칙어 일괄 등록은 대상 칸에 등록 수·건너뛴 수, 세부에 종류·처리 방식을 보인다", async () => {
    adminActionHistory.getPage.mockResolvedValue(
      page([
        history(1, {
          actionType: "FORBIDDEN_WORD_BULK_CREATE",
          target: null,
          forbiddenWord: word({ action: "MASK", bulkCreatedCount: 2, bulkSkippedCount: 0 }),
        }),
      ]),
    )
    renderWithIntl(<AdminActionHistoriesPage />)

    await screen.findByText("2개 등록, 0개 건너뜀")
    const row = within(screen.getByRole("table")).getByText("금칙어 일괄 등록").closest("tr")!
    expect(within(row).getByText("2개 등록, 0개 건너뜀")).toBeInTheDocument()
    expect(within(row).getByText("욕설 · 가리기")).toBeInTheDocument()
  })

  // moa 026 US2-AC1·AC2 (2026-12-27): 이력 내려받기는 대상 칸이 비고, 세부에 이력·형식·줄 수와 조건 줄을 보이며 작업 종류로 거를 수 있다
  it("026 US2-AC1 이력 내려받기 기록은 대상이 '-'이고, 세부에 이력·형식·줄 수(천 단위 쉼표)와 조건을 보인다", async () => {
    adminActionHistory.getPage.mockResolvedValue(
      page([
        history(1, {
          actionType: "HISTORY_EXPORT",
          target: null,
          historyExport: {
            history: "LOGIN_HISTORY",
            format: "XLSX",
            conditions: { from: "2026-12-01", to: "2026-12-27", success: false, loginId: "kim" },
            rowCount: 1200,
          },
        }),
        history(2, {
          actionType: "HISTORY_EXPORT",
          target: null,
          historyExport: { history: "PURGE_LOG", format: "PDF", conditions: {}, rowCount: 0 },
        }),
      ]),
    )
    renderWithIntl(<AdminActionHistoriesPage />)

    const row = (await screen.findByText("접속 이력 · 엑셀 · 1,200줄")).closest("tr")!
    expect(within(row).getByText("이력 내려받기")).toBeInTheDocument()
    expect(within(row).getByText("조건: 기간 2026-12-01 ~ 2026-12-27, 결과 실패, 아이디 kim")).toBeInTheDocument()
    expect(within(row).getAllByText("-").length).toBe(2)
    const empty = screen.getByText("파기 이력 · PDF · 0줄").closest("tr")!
    expect(within(empty).getByText("조건: 전체")).toBeInTheDocument()
  })

  it('026 US2-AC2 주소의 작업 종류 "이력 내려받기"로 거르면 그 조건으로 목록을 읽고 선택 상자에 보인다', async () => {
    navigation.query = "actionType=HISTORY_EXPORT"
    adminActionHistory.getPage.mockResolvedValue(page([]))
    renderWithIntl(<AdminActionHistoriesPage />)

    await waitFor(() =>
      expect(adminActionHistory.getPage).toHaveBeenCalledWith(
        expect.objectContaining({ actionType: "HISTORY_EXPORT" }),
      ),
    )
    expect(screen.getAllByText("이력 내려받기").length).toBeGreaterThan(0)
  })

  it("US4-AC1 드로어 링크는 그 계정과 최근 1년으로 작업 이력을 열고, 목록은 대상 계정 칩을 보이며 지우면 조건이 빠진다", async () => {
    permissions.granted = new Set(["ADMIN_ACTION_HISTORY_READ"])
    const { unmount } = renderDrawer()

    const link = screen.getByRole("link", { name: "이 계정의 작업 이력 보기" })
    const url = new URL(link.getAttribute("href")!, "http://localhost")
    expect(url.pathname).toBe("/admin/action-histories")
    expect(url.searchParams.get("targetUserId")).toBe("10")
    expect(url.searchParams.get("targetLabel")).toBe("kim_user")
    expect(url.searchParams.get("to")).toBe(today())
    expect(url.searchParams.get("from")).toBe(addDays(today(), -365))
    unmount()

    navigation.query = url.search
    adminActionHistory.getPage.mockResolvedValue(page([history(1, {})]))
    renderWithIntl(<AdminActionHistoriesPage />)

    expect(await screen.findByText("대상 계정: kim_user")).toBeInTheDocument()
    await waitFor(() => expect(adminActionHistory.getPage).toHaveBeenCalled())
    const sent = adminActionHistory.getPage.mock.calls[0][0]
    expect(sent).toMatchObject({ targetUserId: "10", from: addDays(today(), -365), to: today() })
    expect(sent).not.toHaveProperty("targetLabel")

    await userEvent.click(screen.getByRole("button", { name: "대상 계정 조건 지우기" }))
    const pushed = new URL(navigation.push.mock.calls.at(-1)![0], "http://localhost")
    expect(pushed.searchParams.has("targetUserId")).toBe(false)
    expect(pushed.searchParams.has("targetLabel")).toBe(false)
    expect(pushed.searchParams.get("from")).toBe(addDays(today(), -365))
  })

  it("US4-AC2 작업 이력 조회 권한이 없으면 드로어에 작업 이력 링크가 없다", () => {
    permissions.granted = new Set(["USER_MANAGE"])
    renderDrawer()

    expect(screen.getAllByText("kim_user").length).toBeGreaterThan(0)
    expect(screen.queryByRole("link", { name: "이 계정의 작업 이력 보기" })).not.toBeInTheDocument()
  })
})
