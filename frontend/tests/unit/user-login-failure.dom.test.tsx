import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { toast } from "sonner"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { UserLoginFailure } from "@/app/(admin)/admin/users/user-login-failure"
import { ApiError } from "@/api/error"
import { ConfirmHost } from "@/components/kit/confirm-dialog"
import { formatDateTime } from "@/lib/format"
import { renderWithIntl } from "../intl"

// moa 019 US7: 사용자 드로어의 로그인 실패 잠금 (specs/019-basic-signup FR-026, contracts/screens.md "관리 화면")
//   풀기·B509·B001·작업 이력 규칙은 LoginFailureUnlockAcceptanceTest가 본다. 여기서는 보이는 것과 단추만 본다
const userAdmin = vi.hoisted(() => ({ loginFailure: vi.fn(), releaseLoginFailure: vi.fn() }))
vi.mock("sonner", () => ({ toast: { success: vi.fn(), error: vi.fn(), info: vi.fn() } }))
vi.mock("@/api", () => ({ api: { v1: { userAdmin } } }))

const LOCKED_UNTIL = "2026-12-27T14:30:00+09:00"

function renderRow(props: Partial<{ superAdmin: boolean; disabled: boolean }> = {}) {
  return renderWithIntl(
    <>
      <UserLoginFailure userId={10} loginId="kim_user" superAdmin={false} disabled={false} {...props} />
      <ConfirmHost />
    </>,
  )
}

describe("사용자 드로어의 로그인 실패 잠금", () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it("US7-AC1 잠겨 있으면 '로그인 실패로 잠김 · {시각}까지'(관리 화면 시각 모양)와 잠금 풀기 단추가 보인다", async () => {
    userAdmin.loginFailure.mockResolvedValue({ lockedUntil: LOCKED_UNTIL })
    renderRow()

    expect(await screen.findByText(`로그인 실패로 잠김 · ${formatDateTime(LOCKED_UNTIL)}까지`)).toBeInTheDocument()
    expect(screen.getByText("로그인 실패 잠금")).toBeInTheDocument()
    expect(screen.getByRole("button", { name: "잠금 풀기" })).toBeEnabled()
    expect(userAdmin.loginFailure).toHaveBeenCalledWith(10)
  })

  it("US7-AC2 잠금 풀기는 확인 창을 거쳐 풀기를 요청하고, 다시 읽어 잠금이 없으면 줄이 사라진다", async () => {
    userAdmin.loginFailure.mockResolvedValueOnce({ lockedUntil: LOCKED_UNTIL }).mockResolvedValue({ lockedUntil: null })
    userAdmin.releaseLoginFailure.mockResolvedValue(undefined)
    renderRow()

    await userEvent.click(await screen.findByRole("button", { name: "잠금 풀기" }))
    const dialog = await screen.findByRole("alertdialog")
    expect(within(dialog).getByText("kim_user 계정의 로그인 실패 잠금을 풀까요?")).toBeInTheDocument()
    expect(within(dialog).getByText("바로 다시 로그인할 수 있어요.")).toBeInTheDocument()
    await userEvent.click(within(dialog).getByRole("button", { name: "잠금 풀기" }))

    await waitFor(() => expect(userAdmin.releaseLoginFailure).toHaveBeenCalledWith(10))
    await waitFor(() => expect(screen.queryByText("로그인 실패 잠금")).not.toBeInTheDocument())
    expect(toast.success).toHaveBeenCalledWith("로그인 실패 잠금을 풀었어요.")
  })

  it("US7-AC4 잠기지 않았으면(lockedUntil null) 줄과 단추가 보이지 않는다", async () => {
    userAdmin.loginFailure.mockResolvedValue({ lockedUntil: null })
    renderRow()

    await waitFor(() => expect(userAdmin.loginFailure).toHaveBeenCalled())
    expect(screen.queryByText("로그인 실패 잠금")).not.toBeInTheDocument()
    expect(screen.queryByRole("button", { name: "잠금 풀기" })).not.toBeInTheDocument()
  })

  it("US7-AC6 이미 풀렸으면(B509) '이미 풀렸어요' 안내 뒤 다시 읽어 줄이 사라진다", async () => {
    userAdmin.loginFailure.mockResolvedValueOnce({ lockedUntil: LOCKED_UNTIL }).mockResolvedValue({ lockedUntil: null })
    userAdmin.releaseLoginFailure.mockRejectedValue(new ApiError(409, "B509"))
    renderRow()

    await userEvent.click(await screen.findByRole("button", { name: "잠금 풀기" }))
    const dialog = await screen.findByRole("alertdialog")
    await userEvent.click(within(dialog).getByRole("button", { name: "잠금 풀기" }))

    await waitFor(() => expect(toast.info).toHaveBeenCalledWith("이미 풀렸어요."))
    expect(toast.error).not.toHaveBeenCalled()
    await waitFor(() => expect(screen.queryByText("로그인 실패 잠금")).not.toBeInTheDocument())
  })

  it("US7-AC7 최고 관리자 계정은 잠금 줄은 보이고 잠금 풀기 단추는 없다", async () => {
    userAdmin.loginFailure.mockResolvedValue({ lockedUntil: LOCKED_UNTIL })
    renderRow({ superAdmin: true })

    expect(await screen.findByText("로그인 실패 잠금")).toBeInTheDocument()
    expect(screen.queryByRole("button", { name: "잠금 풀기" })).not.toBeInTheDocument()
  })

  it("US7-AC8 다룰 수 없는 계정은 잠금 풀기 단추가 꺼진다", async () => {
    userAdmin.loginFailure.mockResolvedValue({ lockedUntil: LOCKED_UNTIL })
    renderRow({ disabled: true })

    expect(await screen.findByRole("button", { name: "잠금 풀기" })).toBeDisabled()
  })
})
