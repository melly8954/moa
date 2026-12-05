import { screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { SocialAccountsItem } from "@/components/account-management/social-accounts"
import { renderWithIntl } from "../intl"

// moa 010 US5: 계정 관리 탭의 "소셜 계정" 항목 (specs/010-social-login US5, 결정 D1·D9, tasks T078)
// 연결·해제 규칙(점유, 시작한 회원과 마치는 회원, 마지막 수단)은 SocialAccountConnectAcceptanceTest가 본다. 여기서는 화면만 본다
const router = vi.hoisted(() => ({ replace: vi.fn() }))
const params = vi.hoisted(() => ({ value: "" }))
const socialAccounts = vi.hoisted(() => ({
  list: vi.fn(),
  start: vi.fn(),
  complete: vi.fn(),
  disconnect: vi.fn(),
}))
const toast = vi.hoisted(() => ({ success: vi.fn() }))
const confirm = vi.hoisted(() => vi.fn())

vi.mock("next/navigation", () => ({
  useRouter: () => router,
  usePathname: () => "/account/profile/manage",
  useSearchParams: () => new URLSearchParams(params.value),
}))
vi.mock("sonner", () => ({ toast }))
vi.mock("@/components/kit/confirm-dialog", () => ({ confirm }))
vi.mock("@/api", () => ({
  api: { v1: { socialAccounts, oauth: { providers: () => Promise.resolve({ providers: ["google"] }) } } },
}))

const LINKED = { provider: "GOOGLE", email: "kim@example.com", linkedAt: "2026-12-05T10:00:00+09:00" }

describe("계정 관리 탭의 소셜 계정", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    params.value = ""
    socialAccounts.list.mockResolvedValue({ accounts: [], hasPassword: true })
  })

  it('US5-AC1 연결하지 않은 제공자의 "연결"을 누르면 로그인한 요청으로 시작해 받은 주소로 이동한다', async () => {
    const assign = vi.fn()
    Object.defineProperty(window, "location", { value: { ...window.location, assign }, writable: true })
    socialAccounts.start.mockResolvedValue({ authorizeUrl: "/api/v1/auth/oauth/google/authorize?mode=link" })
    renderWithIntl(<SocialAccountsItem />)

    expect(await screen.findByText("연결 안 됨")).toBeInTheDocument()
    await userEvent.click(screen.getByRole("button", { name: "연결" }))

    expect(socialAccounts.start).toHaveBeenCalledWith("google")
    await waitFor(() => expect(assign).toHaveBeenCalledWith("/api/v1/auth/oauth/google/authorize?mode=link"))
  })

  it('US5-AC5 연결된 제공자는 이메일과 "해제"가 보이고, 확인하면 해제한다', async () => {
    socialAccounts.list.mockResolvedValue({ accounts: [LINKED], hasPassword: true })
    socialAccounts.disconnect.mockResolvedValue(undefined)
    confirm.mockResolvedValue(true)
    renderWithIntl(<SocialAccountsItem />)

    expect(await screen.findByText("kim@example.com로 연결됨")).toBeInTheDocument()
    await userEvent.click(screen.getByRole("button", { name: "해제" }))

    await waitFor(() => expect(socialAccounts.disconnect).toHaveBeenCalledWith("google"))
    expect(toast.success).toHaveBeenCalledWith("연결을 해제했어요.")
  })

  it('US5-AC6 비밀번호가 없고 연결이 하나뿐이면 "해제"가 꺼져 있고 유일한 로그인 수단 안내가 보인다', async () => {
    socialAccounts.list.mockResolvedValue({ accounts: [LINKED], hasPassword: false })
    renderWithIntl(<SocialAccountsItem />)

    expect(await screen.findByText(/유일한 로그인 수단이라 해제할 수 없어요/)).toBeInTheDocument()
    expect(screen.getByRole("button", { name: "해제" })).toBeDisabled()
  })

  it("US5-AC11 제공자에서 socialLink=failed로 돌아오면 연결하지 못했다는 안내가 보이고 주소의 쿼리를 지운다", async () => {
    params.value = "socialLink=failed&provider=google"
    renderWithIntl(<SocialAccountsItem />)

    expect(await screen.findByText("소셜 계정을 연결하지 못했어요. 다시 시도해 주세요.")).toBeInTheDocument()
    expect(router.replace).toHaveBeenCalledWith("/account/profile/manage")
    expect(socialAccounts.complete).not.toHaveBeenCalled()
  })

  it("US5-AC1 (돌아온 뒤) 제공자에서 socialLink=confirm으로 돌아오면 로그인한 요청으로 연결을 마치고 연결했다고 알린다", async () => {
    params.value = "socialLink=confirm&provider=google"
    socialAccounts.list
      .mockResolvedValueOnce({ accounts: [], hasPassword: true })
      .mockResolvedValue({ accounts: [LINKED], hasPassword: true })
    socialAccounts.complete.mockResolvedValue({ accounts: [LINKED], hasPassword: true })
    renderWithIntl(<SocialAccountsItem />)

    await waitFor(() => expect(socialAccounts.complete).toHaveBeenCalledWith("google"))
    expect(toast.success).toHaveBeenCalledWith("소셜 계정을 연결했어요.")
    expect(await screen.findByText("kim@example.com로 연결됨")).toBeInTheDocument()
  })
})
