import { screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ApiError } from "@/api/error"
import SocialLinkPage from "@/app/(public)/sign-in/link/page"
import { formatDateTime } from "@/lib/format"
import { useAuthStore } from "@/stores/auth"
import { renderWithIntl } from "../intl"

// moa: 로그인 연동 화면 (specs/010-social-login US6, contracts/users-me-and-screens.md "/sign-in/link", tasks T075)
// 연결·실패 세기·잠금 규칙은 SocialLinkAcceptanceTest가 본다. 여기서는 화면에 보이는 것과 이동만 본다
// 2026-12-05: 단추 이름을 "연결하고 로그인" → "연동하고 로그인"으로 바꿨다 (spec 010 US6-AC1 변경, 사용자 승인)
const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn() }))
const oauth = vi.hoisted(() => ({ linkPending: vi.fn(), link: vi.fn(), discardLink: vi.fn() }))
const toast = vi.hoisted(() => ({ success: vi.fn() }))
const landing = vi.hoisted(() => ({ fetchLandingPath: vi.fn() }))

vi.mock("next/navigation", () => ({ useRouter: () => router }))
vi.mock("sonner", () => ({ toast }))
vi.mock("@/components/shell/landing", () => landing)
vi.mock("@/api", () => ({
  api: { v1: { oauth, auth: { refresh: () => Promise.reject(new Error("no session")) } } },
}))

const LOCKED_UNTIL = "2026-12-05T10:15:00+09:00"

function apiError(status: number, code: string, details: Record<string, string> = {}) {
  return new ApiError(status, code, { code, message: code, details } as never)
}

async function submit(password: string) {
  await userEvent.type(await screen.findByLabelText("비밀번호"), password)
  await userEvent.click(screen.getByRole("button", { name: "연동하고 로그인" }))
}

describe("로그인 연동 화면", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    useAuthStore.setState({ accessToken: null, status: "signedOut", signedOutByUser: false })
    oauth.linkPending.mockResolvedValue({ provider: "GOOGLE", loginId: "kim_user" })
  })

  it("US6-AC1 그 계정의 아이디와 제공자, 비밀번호 칸, 비밀번호 찾기·취소 링크가 보인다", async () => {
    renderWithIntl(<SocialLinkPage />)

    expect(await screen.findByLabelText("아이디")).toHaveValue("kim_user")
    expect(screen.getByText("구글 계정을 이 계정에 연결하려면 비밀번호를 한 번 입력해 주세요.")).toBeInTheDocument()
    expect(screen.getByLabelText("비밀번호")).toHaveAttribute("type", "password")
    expect(screen.getByRole("link", { name: "비밀번호를 잊었어요" })).toHaveAttribute("href", "/sign-in/find")
    expect(screen.getByRole("link", { name: "취소" })).toHaveAttribute("href", "/sign-in")
  })

  it("US6-AC2 맞는 비밀번호면 로그인되고 첫 화면으로 간다", async () => {
    oauth.link.mockResolvedValue({ accessToken: "linked-token" })
    landing.fetchLandingPath.mockResolvedValue("/home")
    renderWithIntl(<SocialLinkPage />)
    await submit("moa12345")

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/home"))
    expect(oauth.link).toHaveBeenCalledWith({ password: "moa12345" })
    expect(useAuthStore.getState().accessToken).toBe("linked-token")
  })

  it("US6-AC4 틀린 비밀번호면 아이디·비밀번호 로그인과 같은 실패 안내가 보이고 로그인되지 않는다", async () => {
    oauth.link.mockRejectedValue(apiError(401, "A006"))
    renderWithIntl(<SocialLinkPage />)
    await submit("wrong1234")

    expect(await screen.findByText("아이디 또는 비밀번호가 맞지 않아요.")).toBeInTheDocument()
    expect(screen.getByRole("button", { name: "연동하고 로그인" })).toBeEnabled()
    expect(useAuthStore.getState().status).not.toBe("signedIn")
  })

  it("US6-AC5 임시 잠금(A501)이면 로그인 화면과 같은 풀리는 시각 안내가 보인다", async () => {
    oauth.link.mockRejectedValue(apiError(401, "A501", { lockedUntil: LOCKED_UNTIL }))
    renderWithIntl(<SocialLinkPage />)
    await submit("wrong1234")

    expect(
      await screen.findByText(
        `로그인을 5번 실패해 ${formatDateTime(LOCKED_UNTIL)}까지 로그인할 수 없어요. 비밀번호를 잊었다면 찾기를 이용해 주세요.`,
      ),
    ).toBeInTheDocument()
  })

  it("US6-AC8 연동 대기가 없거나(A009) 그사이 연동할 수 없게 되면(A015) 처음부터 다시 안내와 로그인 화면 링크가 보인다", async () => {
    oauth.linkPending.mockRejectedValueOnce(apiError(400, "A009"))
    const { unmount } = renderWithIntl(<SocialLinkPage />)

    expect(await screen.findByText(/연결할 수 없어요. 처음부터 다시 로그인해 주세요./)).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "로그인 화면으로" })).toHaveAttribute("href", "/sign-in")
    expect(screen.queryByLabelText("비밀번호")).not.toBeInTheDocument()
    unmount()

    oauth.link.mockRejectedValue(apiError(409, "A015"))
    renderWithIntl(<SocialLinkPage />)
    await submit("moa12345")

    expect(await screen.findByText(/연결할 수 없어요. 처음부터 다시 로그인해 주세요./)).toBeInTheDocument()
    expect(screen.getByRole("button", { name: "연동하고 로그인" })).toBeDisabled()
    expect(useAuthStore.getState().status).not.toBe("signedIn")
  })

  it("US6-AC1 맨 위 안내 상자에 이 이메일의 moa 계정 아이디와 비밀번호 한 번이면 연동된다는 것이 보인다", async () => {
    renderWithIntl(<SocialLinkPage />)

    expect(
      await screen.findByText(
        "이 이메일로 가입한 moa 계정(kim_user)이 있어요. 비밀번호를 한 번 입력하면 구글 계정을 연동해요.",
      ),
    ).toBeInTheDocument()
  })

  it("US6-AC7 취소하면 연결하지 않고 연동 대기 쿠키를 지우고 로그인 화면으로 간다", async () => {
    oauth.discardLink.mockResolvedValue(undefined)
    renderWithIntl(<SocialLinkPage />)
    await screen.findByLabelText("비밀번호")

    await userEvent.click(screen.getByRole("link", { name: "취소" }))

    expect(oauth.discardLink).toHaveBeenCalledTimes(1)
    expect(oauth.link).not.toHaveBeenCalled()
  })

  it("US6-AC2 연동하면 첫 화면에서 그 제공자 계정과 연동됐다는 토스트가 보인다", async () => {
    oauth.link.mockResolvedValue({ accessToken: "linked-token" })
    landing.fetchLandingPath.mockResolvedValue("/home")
    renderWithIntl(<SocialLinkPage />)
    await submit("moa12345")

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/home"))
    expect(toast.success).toHaveBeenCalledWith("구글 계정과 연동됐어요. 이제 두 방법으로 로그인할 수 있어요")
  })
})
