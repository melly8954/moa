import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { ApiError } from "@/api/error"
import type { AccountManagementItem } from "@/components/account-management/items"
import { MypageFrame } from "@/components/profile/mypage-frame"
import { WithdrawSection } from "@/components/account-management/withdraw-section"
import { AccountActions } from "@/components/settings/account-actions"
import { renderWithIntl } from "../intl"

// moa: 계정 관리 항목과 탈퇴 확인 창 (specs/018-member-withdrawal US1-AC1·AC2·AC3·AC5·AC9, US4-AC1·AC2)
//   020(2026-12-06): 계정 관리 탭이 설정 화면의 계정 칸(AccountActions)으로 옮겼다 (specs/020-ui-foundation FR-026)
const mocks = vi.hoisted(() => ({
  withdraw: vi.fn(),
  unsubscribeBrowserOnly: vi.fn(),
  items: [] as AccountManagementItem[],
}))
vi.mock("next/navigation", () => ({ useRouter: () => ({ push: vi.fn(), replace: vi.fn() }) }))
vi.mock("@/lib/me", () => ({
  ME_QUERY_KEY: ["me"],
  useMe: () => ({
    data: { name: "MoaKim", mypageAllowed: true },
    error: null,
    isPending: false,
    isError: false,
    refetch: vi.fn(),
  }),
}))
vi.mock("@/api", () => ({ api: { v1: { withdrawal: { withdraw: mocks.withdraw } } } }))
vi.mock("@/lib/web-push", () => ({ unsubscribeBrowserOnly: mocks.unsubscribeBrowserOnly }))
vi.mock("@/components/shell/use-sign-out", () => ({ useSignOut: () => vi.fn() }))
vi.mock("@/components/account-management/items", async (importOriginal) => {
  const actual = await importOriginal<typeof import("@/components/account-management/items")>()
  return {
    ...actual,
    get ACCOUNT_MANAGEMENT_ITEMS() {
      return mocks.items
    },
  }
})

const replace = vi.fn()
const originalLocation = window.location

function openDialog() {
  return userEvent.click(screen.getByRole("button", { name: "탈퇴하기" }))
}

function confirmButton() {
  return within(screen.getByRole("alertdialog")).getByRole("button", { name: "탈퇴하기" })
}

describe("설정의 계정 칸 (계정 관리)", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mocks.items = []
    mocks.unsubscribeBrowserOnly.mockResolvedValue(undefined)
    Object.defineProperty(window, "location", { configurable: true, value: { ...originalLocation, replace } })
  })

  afterEach(() => {
    Object.defineProperty(window, "location", { configurable: true, value: originalLocation })
  })

  it("US1-AC1 마이페이지에는 탭이 없고, 설정의 탈퇴 칸에 탈퇴하기가 있다", () => {
    const { unmount } = renderWithIntl(
      <MypageFrame>
        <p>내용</p>
      </MypageFrame>,
    )
    expect(screen.queryByRole("link", { name: "계정 관리" })).not.toBeInTheDocument()
    expect(screen.queryByRole("navigation")).not.toBeInTheDocument()
    unmount()

    // 설정 맨 아래 "탈퇴" 칸의 줄: 왼쪽 이름·설명, 오른쪽 단추 (specs/020-ui-foundation FR-026, 2026-12-06)
    renderWithIntl(<WithdrawSection hasPassword />)
    expect(screen.getByRole("heading", { name: "탈퇴" })).toBeInTheDocument()
    expect(screen.getByText(/탈퇴한 뒤 30일 안에 다시 로그인하면 복구할 수 있지만/)).toBeInTheDocument()
    expect(screen.getByRole("button", { name: "탈퇴하기" })).toBeEnabled()
  })

  it("US1-AC2 탈퇴하기를 누르면 30일 복구, 완전 삭제, 남는 글의 안내가 보이고 아직 탈퇴되지 않았다", async () => {
    renderWithIntl(<WithdrawSection hasPassword />)
    await openDialog()

    const dialog = screen.getByRole("alertdialog")
    expect(within(dialog).getByText(/30일 안에 다시 로그인하면/)).toBeInTheDocument()
    expect(within(dialog).getByText(/완전히 삭제되고 되돌릴 수 없어요/)).toBeInTheDocument()
    expect(within(dialog).getByText(/"탈퇴한 회원"으로 보여요\. 남기고 싶지 않으면/)).toBeInTheDocument()
    expect(mocks.withdraw).not.toHaveBeenCalled()
  })

  // moa 020(2026-12-06): 닉네임 대신 지금 비밀번호와 확인 문구 "탈퇴하겠습니다"를 받는다
  it("US1-AC3 비밀번호가 비었거나 확인 문구가 다르면 탈퇴 단추를 쓸 수 없고, 문구 앞뒤 공백만 다르면 쓸 수 있다", async () => {
    renderWithIntl(<WithdrawSection hasPassword />)
    await openDialog()
    const phrase = screen.getByLabelText("확인 문구")

    expect(confirmButton()).toBeDisabled()
    await userEvent.type(phrase, "  탈퇴하겠습니다 ")
    expect(confirmButton()).toBeDisabled()
    await userEvent.type(screen.getByLabelText("지금 비밀번호"), "member1234!")
    expect(confirmButton()).toBeEnabled()
    await userEvent.clear(phrase)
    await userEvent.type(phrase, "탈퇴합니다")
    expect(confirmButton()).toBeDisabled()
  })

  it("비밀번호가 없는 계정(소셜로만 가입)은 비밀번호 칸 없이 확인 문구만 받는다", async () => {
    mocks.withdraw.mockResolvedValue({ purgeAt: "2026-12-26T10:00:00+09:00" })
    renderWithIntl(<WithdrawSection hasPassword={false} />)
    await openDialog()

    expect(screen.queryByLabelText("지금 비밀번호")).not.toBeInTheDocument()
    await userEvent.type(screen.getByLabelText("확인 문구"), "탈퇴하겠습니다")
    await userEvent.click(confirmButton())

    await waitFor(() =>
      expect(mocks.withdraw).toHaveBeenCalledWith({ password: undefined, confirmation: "탈퇴하겠습니다" }),
    )
  })

  it("US1-AC9 취소하면 탈퇴하지 않고, 다시 열면 입력이 비어 있다", async () => {
    renderWithIntl(<WithdrawSection hasPassword />)
    await openDialog()
    await userEvent.type(screen.getByLabelText("지금 비밀번호"), "member1234!")
    await userEvent.type(screen.getByLabelText("확인 문구"), "탈퇴하겠습니다")

    await userEvent.click(within(screen.getByRole("alertdialog")).getByRole("button", { name: "취소" }))
    await waitFor(() => expect(screen.queryByRole("alertdialog")).not.toBeInTheDocument())
    await openDialog()

    expect(screen.getByLabelText("지금 비밀번호")).toHaveValue("")
    expect(screen.getByLabelText("확인 문구")).toHaveValue("")
    expect(mocks.withdraw).not.toHaveBeenCalled()
  })

  it("서버가 비밀번호가 틀렸다고 하면(V001, 칸 password) 칸 아래에 알리고 창을 닫지 않는다", async () => {
    mocks.withdraw.mockRejectedValue(
      new ApiError(400, "V001", {
        code: "V001",
        message: "입력값이 올바르지 않습니다.",
        errors: [{ field: "password", reason: "x" }],
      } as never),
    )
    renderWithIntl(<WithdrawSection hasPassword />)
    await openDialog()
    await userEvent.type(screen.getByLabelText("지금 비밀번호"), "wrong-password!")
    await userEvent.type(screen.getByLabelText("확인 문구"), "탈퇴하겠습니다")
    await userEvent.click(confirmButton())

    expect(await screen.findByText("비밀번호가 맞지 않아요.")).toBeInTheDocument()
    expect(screen.getByRole("alertdialog")).toBeInTheDocument()
    expect(replace).not.toHaveBeenCalled()
  })

  it("US1-AC5 탈퇴하면 브라우저 구독만 해제하고 복구 기한을 붙인 로그인 화면을 새로 연다", async () => {
    mocks.withdraw.mockResolvedValue({ purgeAt: "2026-12-26T10:00:00+09:00" })
    renderWithIntl(<WithdrawSection hasPassword />)
    await openDialog()
    await userEvent.type(screen.getByLabelText("지금 비밀번호"), "member1234!")
    await userEvent.type(screen.getByLabelText("확인 문구"), "탈퇴하겠습니다")
    await userEvent.click(confirmButton())

    await waitFor(() =>
      expect(replace).toHaveBeenCalledWith("/sign-in?withdrawnUntil=2026-12-26T10%3A00%3A00%2B09%3A00"),
    )
    expect(mocks.withdraw).toHaveBeenCalledWith({ password: "member1234!", confirmation: "탈퇴하겠습니다" })
    expect(mocks.unsubscribeBrowserOnly).toHaveBeenCalled()
  })

  it("US4-AC1 더해진 항목은 정해진 순서로 계정 칸의 줄로 보이고, 로그아웃이 그 아래다", () => {
    mocks.items = [
      { key: "second", order: 20, Component: () => <p>둘째 항목</p> },
      { key: "first", order: 10, Component: () => <p>첫째 항목</p> },
    ]
    renderWithIntl(<AccountActions />)

    const first = screen.getByText("첫째 항목")
    const second = screen.getByText("둘째 항목")
    const signOut = screen.getByRole("button", { name: "로그아웃" })
    expect(first.compareDocumentPosition(second) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
    expect(second.compareDocumentPosition(signOut) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
  })

  it("US4-AC2 더해진 항목이 없으면 빈 자리 없이 계정 칸에 로그아웃 줄만 있다", () => {
    renderWithIntl(<AccountActions />)

    expect(screen.getAllByRole("listitem")).toHaveLength(1)
    expect(screen.getByRole("button", { name: "로그아웃" })).toBeInTheDocument()
  })
})
