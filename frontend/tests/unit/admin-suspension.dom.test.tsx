import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { DeleteReasonDialog } from "@/app/(admin)/admin/users/user-delete"
import { UserStatus } from "@/app/(admin)/admin/users/user-drawer"
import { SuspensionSection } from "@/components/admin-users/suspension-section"
import { formatDateTime } from "@/lib/format"
import type { AdminUser } from "@/types/user-admin"
import { renderWithIntl } from "../intl"

// moa 021: 사용자 관리의 정지 화면 (specs/021-member-suspension US1-AC1·AC2 화면, US4-AC4 삭제 창, contracts/screens.md)
//   정지 저장·검증·메일·이력 규칙은 SuspensionAdminAcceptanceTest가 본다. 여기서는 보이는 것과 단추 끄기만 본다
const adminSuspension = vi.hoisted(() => ({
  current: vi.fn(),
  suspend: vi.fn(),
  release: vi.fn(),
  history: vi.fn(),
}))
const userAdmin = vi.hoisted(() => ({ get: vi.fn() }))
vi.mock("sonner", () => ({ toast: { success: vi.fn(), error: vi.fn() } }))
vi.mock("@/api", () => ({ api: { v1: { adminSuspension, userAdmin } } }))

const ENDS_AT = "2026-12-19T10:00:00+09:00"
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

describe("사용자 관리의 정지", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    userAdmin.get.mockResolvedValue({ ...MEMBER, noticeChannel: "MEMBER_EMAIL" })
    adminSuspension.history.mockResolvedValue({ content: [], page: 0, size: 5, totalElements: 0, totalPages: 0 })
  })

  it("US1-AC2 종류·기간·사유(2자 이상)가 모두 맞기 전에는 정지 단추를 쓸 수 없고, 맞으면 정지 요청을 보낸다", async () => {
    adminSuspension.suspend.mockResolvedValue({ suspension: {}, noticeChannel: "MEMBER_EMAIL" })
    renderWithIntl(<SuspensionSection userId={10} loginId="kim_user" suspension={null} />)

    await userEvent.click(screen.getByRole("button", { name: "정지" }))
    const dialog = await screen.findByRole("dialog")
    const submit = () => within(dialog).getByRole("button", { name: "정지" })
    expect(submit()).toBeDisabled()

    await userEvent.click(within(dialog).getByRole("button", { name: "접속 차단" }))
    expect(within(dialog).getByText("모든 기기에서 바로 로그아웃돼요.")).toBeInTheDocument()
    await userEvent.selectOptions(within(dialog).getByLabelText("기간"), "DAYS_7")
    await userEvent.type(within(dialog).getByLabelText("사유"), "가")
    expect(submit()).toBeDisabled()
    expect(await within(dialog).findByText("알림 메일을 보내요.")).toBeInTheDocument()

    await userEvent.type(within(dialog).getByLabelText("사유"), "나")
    expect(submit()).toBeEnabled()
    await userEvent.click(submit())
    await waitFor(() =>
      expect(adminSuspension.suspend).toHaveBeenCalledWith(10, {
        type: "ACCESS_BLOCKED",
        period: "DAYS_7",
        reason: "가나",
      }),
    )
  })

  it("US1-AC1 정지 중인 회원은 목록 상태 칸과 드로어에 종류·끝 시각(영구면 영구)·사유와 바꾸기·해제가 보인다", async () => {
    adminSuspension.current.mockResolvedValue({
      type: "READ_ONLY",
      period: "DAYS_7",
      startedAt: "2026-12-12T10:00:00+09:00",
      endsAt: ENDS_AT,
      reason: "욕설 반복",
    })
    const { unmount } = renderWithIntl(
      <UserStatus user={{ ...MEMBER, locked: true, suspension: { type: "READ_ONLY", endsAt: ENDS_AT } }} />,
    )
    expect(screen.getByText("정지(읽기 전용)")).toBeInTheDocument()
    expect(screen.getByText("잠김")).toBeInTheDocument()
    unmount()

    renderWithIntl(
      <SuspensionSection userId={10} loginId="kim_user" suspension={{ type: "READ_ONLY", endsAt: ENDS_AT }} />,
    )
    expect(screen.getByText(formatDateTime(ENDS_AT))).toBeInTheDocument()
    expect(await screen.findByText("욕설 반복")).toBeInTheDocument()
    expect(screen.getByRole("button", { name: "정지 바꾸기" })).toBeEnabled()
    expect(screen.getByRole("button", { name: "정지 해제" })).toBeEnabled()
  })

  it("US1-AC1 영구 정지는 끝 시각 자리에 영구라고 보인다", () => {
    adminSuspension.current.mockResolvedValue(null)
    renderWithIntl(
      <SuspensionSection userId={10} loginId="kim_user" suspension={{ type: "ACCESS_BLOCKED", endsAt: null }} />,
    )

    expect(screen.getByText("접속 차단")).toBeInTheDocument()
    expect(screen.getByText("영구")).toBeInTheDocument()
  })

  it("US4-AC4 영구 정지 계정의 삭제 창은 영구 정지를 먼저 풀라고 알리고 삭제 단추를 끈다", async () => {
    renderWithIntl(
      <DeleteReasonDialog
        open
        title="kim_user 계정을 지울까요?"
        description="설명"
        blocked="영구 정지 중인 계정이에요. 영구 정지를 먼저 풀어 주세요."
        pending={false}
        onCancel={vi.fn()}
        onConfirm={vi.fn()}
      />,
    )
    await userEvent.type(screen.getByLabelText("사유"), "운영 정책 위반")

    expect(screen.getByText("영구 정지 중인 계정이에요. 영구 정지를 먼저 풀어 주세요.")).toBeInTheDocument()
    expect(screen.getByRole("button", { name: "삭제" })).toBeDisabled()
  })
})
