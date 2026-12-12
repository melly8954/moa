import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ApiError } from "@/api/error"
import { SocialAccountsItem } from "@/components/account-management/social-accounts"
import { WithdrawSection } from "@/components/account-management/withdraw-section"
import { renderWithIntl } from "../intl"

// moa 021: 설정 화면의 본인 항목 (specs/021-member-suspension US2-AC4·US4-AC1 화면, P7·P11)
//   영구 정지 탈퇴 막기(A407)와 정지 중 연결 막기(A406)의 서버 규칙은 인수 테스트가 본다. 여기서는 미리 꺼진 단추와 문구만 본다
const mocks = vi.hoisted(() => ({
  suspension: null as null | { type: string; endsAt: string | null; reason: string; supportEmail: string | null },
  withdraw: vi.fn(),
  complete: vi.fn(),
}))
const params = vi.hoisted(() => ({ value: "" }))

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: vi.fn(), replace: vi.fn() }),
  usePathname: () => "/settings",
  useSearchParams: () => new URLSearchParams(params.value),
}))
vi.mock("@/components/suspension/suspension-banner", () => ({
  useSuspension: () => ({ data: mocks.suspension }),
}))
vi.mock("@/lib/web-push", () => ({ unsubscribeBrowserOnly: vi.fn() }))
vi.mock("@/api", () => ({
  api: {
    v1: {
      withdrawal: { withdraw: mocks.withdraw },
      socialAccounts: {
        list: () => Promise.resolve({ accounts: [], hasPassword: true }),
        start: vi.fn(),
        complete: mocks.complete,
        disconnect: vi.fn(),
      },
      oauth: { providers: () => Promise.resolve({ providers: ["google"] }) },
    },
  },
}))

const PERMANENT = { type: "READ_ONLY", endsAt: null, reason: "사유", supportEmail: null }
const TERM = { type: "READ_ONLY", endsAt: "2026-12-19T10:00:00+09:00", reason: "사유", supportEmail: null }

describe("정지 중 설정 화면", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    params.value = ""
    mocks.suspension = null
  })

  it("US4-AC1 영구 정지면 탈퇴 줄을 누를 수 없고 영구 정지 중에는 탈퇴할 수 없다고 알린다", () => {
    mocks.suspension = PERMANENT
    renderWithIntl(<WithdrawSection hasPassword />)

    expect(screen.getByText("탈퇴하기")).toBeInTheDocument()
    expect(screen.getByText("영구 정지 중에는 탈퇴할 수 없어요")).toBeInTheDocument()
    expect(screen.queryByRole("button", { name: /탈퇴하기/ })).not.toBeInTheDocument()
  })

  it("US4-AC1 기간 정지는 창이 열리고, 창을 연 사이 영구 정지돼 서버가 A407이면 창 안에 같은 문구가 보인다", async () => {
    mocks.suspension = TERM
    mocks.withdraw.mockRejectedValue(new ApiError(409, "A407", { code: "A407", message: "A407" } as never))
    renderWithIntl(<WithdrawSection hasPassword />)

    await userEvent.click(screen.getByRole("button", { name: /탈퇴하기/ }))
    const dialog = screen.getByRole("alertdialog")
    await userEvent.type(within(dialog).getByLabelText("지금 비밀번호"), "member1234!")
    await userEvent.type(within(dialog).getByLabelText("확인 문구"), "탈퇴하겠습니다")
    await userEvent.click(within(dialog).getByRole("button", { name: "탈퇴하기" }))

    expect(await within(dialog).findByText("영구 정지 중에는 탈퇴할 수 없어요")).toBeInTheDocument()
  })

  it('US2-AC4 정지 중이면 소셜 "연결" 단추가 꺼져 있고 정지 중에는 연결할 수 없다고 알린다', async () => {
    mocks.suspension = TERM
    renderWithIntl(<SocialAccountsItem />)

    expect(await screen.findAllByText("정지 중에는 소셜 계정을 연결할 수 없어요")).not.toHaveLength(0)
    expect(screen.getByRole("button", { name: /계정 연결$/ })).toBeDisabled()
  })

  it("US2-AC4 제공자에서 돌아와 마치기가 A406이면 정지 중에는 연결할 수 없다고 알린다", async () => {
    params.value = "socialLink=confirm&provider=google"
    mocks.complete.mockRejectedValue(new ApiError(403, "A406", { code: "A406", message: "A406" } as never))
    renderWithIntl(<SocialAccountsItem />)

    await waitFor(() => expect(mocks.complete).toHaveBeenCalledWith("google"))
    expect(await screen.findByText("정지 중에는 소셜 계정을 연결할 수 없어요")).toBeInTheDocument()
  })
})
