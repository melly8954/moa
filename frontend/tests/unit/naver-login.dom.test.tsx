import { screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { ApiError } from "@/api/error"
import SocialLinkPage from "@/app/(public)/sign-in/link/page"
import VerifyEmailPage from "@/app/(public)/sign-in/verify-email/page"
import { SocialBadges } from "@/app/(admin)/admin/users/user-social"
import { OAuthErrorAlert } from "@/components/auth/oauth-error-alert"
import { SignInForm } from "@/components/auth/sign-in-form"
import { useAuthStore } from "@/stores/auth"
import type { AdminUser } from "@/types/user-admin"
import { renderWithIntl } from "../intl"

// moa 022: 네이버 로그인 화면 (specs/022-naver-login contracts/screens.md, tasks T041 "AC와 테스트"의 화면 줄)
// 코드·연동·점유 규칙은 NaverLoginAcceptanceTest가 본다. 여기서는 화면에 보이는 것과 이동만 본다
const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn() }))
const oauth = vi.hoisted(() => ({
  providers: vi.fn(),
  emailPending: vi.fn(),
  requestEmailCode: vi.fn(),
  verifyEmailCode: vi.fn(),
  linkPending: vi.fn(),
  link: vi.fn(),
  linkVerified: vi.fn(),
  discardLink: vi.fn(),
  authorizePath: vi.fn(
    (provider: string, _next?: string, reprompt?: boolean) =>
      `/api/v1/auth/oauth/${provider}/authorize${reprompt ? "?reprompt=true" : ""}`,
  ),
}))
const toast = vi.hoisted(() => ({ success: vi.fn() }))
const landing = vi.hoisted(() => ({ fetchLandingPath: vi.fn() }))
let search = ""
// jsdom에 없는 것. 인증 코드 칸(input-otp)이 쓴다 (019 sign-up-page 테스트와 같다)
document.elementFromPoint ??= () => null

vi.mock("next/navigation", () => ({
  useRouter: () => router,
  useSearchParams: () => new URLSearchParams(search),
}))
vi.mock("sonner", () => ({ toast }))
vi.mock("@/components/shell/landing", () => landing)
vi.mock("@/api", () => ({
  api: {
    v1: { oauth, auth: { login: vi.fn(), refresh: () => Promise.reject(new Error("no session")) } },
  },
}))

function apiError(status: number, code: string, details: Record<string, unknown> = {}) {
  return new ApiError(status, code, { code, message: code, details } as never)
}

async function typeCode(code: string) {
  const input = await screen.findByLabelText("인증 코드")
  await waitFor(() => expect(input).toBeEnabled())
  await userEvent.type(input, code)
  await userEvent.click(screen.getByRole("button", { name: "확인" }))
}

beforeEach(() => {
  vi.clearAllMocks()
  search = ""
  useAuthStore.setState({ accessToken: null, status: "signedOut", signedOutByUser: false })
  oauth.emailPending.mockResolvedValue({ email: "lee@example.com", provider: "NAVER", next: null })
  oauth.requestEmailCode.mockResolvedValue({ expiresInSeconds: 600, resendAfterSeconds: 60 })
  oauth.linkPending.mockResolvedValue({
    provider: "NAVER",
    method: "CODE",
    loginId: null,
    nickname: "모아킴",
    tag: "0421",
  })
})

describe("로그인 화면의 네이버 단추와 안내", () => {
  it("US1-AC1 네이버가 설정돼 있으면 구글 뒤에 네이버로 계속하기 단추가 보인다", async () => {
    oauth.providers.mockResolvedValue({ providers: ["google", "naver"] })

    renderWithIntl(<SignInForm />)

    const naver = await screen.findByRole("button", { name: "네이버로 계속하기" })
    const google = screen.getByRole("button", { name: "Google로 계속하기" })
    expect(google.compareDocumentPosition(naver) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
  })

  describe("이메일 미동의", () => {
    const assign = vi.fn()
    const original = window.location

    beforeEach(() => {
      Object.defineProperty(window, "location", { configurable: true, value: { ...original, assign } })
    })

    afterEach(() => {
      Object.defineProperty(window, "location", { configurable: true, value: original })
    })

    it("US4-AC1·AC2 emailConsent면 동의 안내와 다시 동의하기가 보이고, 누르면 재동의 주소로 간다", async () => {
      search = "oauthError=emailConsent&provider=naver"

      renderWithIntl(<OAuthErrorAlert />)

      expect(screen.getByText("이메일 제공에 동의해야 가입할 수 있어요.")).toBeInTheDocument()
      await userEvent.click(screen.getByRole("button", { name: "다시 동의하기" }))
      expect(oauth.authorizePath).toHaveBeenCalledWith("naver", undefined, true)
      expect(assign).toHaveBeenCalledWith("/api/v1/auth/oauth/naver/authorize?reprompt=true")
    })
  })
})

describe("이메일 확인 화면", () => {
  it("US1-AC2 받은 이메일이 보이고 열릴 때 코드를 한 번만 보낸다", async () => {
    renderWithIntl(<VerifyEmailPage />)

    expect(await screen.findByRole("heading", { name: "이메일 확인" })).toBeInTheDocument()
    expect(await screen.findByText("lee@example.com로 인증 코드를 보냈어요.")).toBeInTheDocument()
    expect(oauth.requestEmailCode).toHaveBeenCalledTimes(1)
  })

  it("US1-AC3 맞는 코드면 닉네임 화면으로 간다", async () => {
    oauth.verifyEmailCode.mockResolvedValue({ next: "SIGN_UP" })
    renderWithIntl(<VerifyEmailPage />)

    await typeCode("042195")

    expect(oauth.verifyEmailCode).toHaveBeenCalledWith("042195")
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/sign-up/nickname"))
  })

  it("US1-AC5 틀린 코드는 남은 횟수, 다시 받기 간격은 남은 초 안내가 보인다", async () => {
    oauth.requestEmailCode.mockRejectedValueOnce(apiError(429, "B504", { retryAfterSeconds: 42 }))
    oauth.verifyEmailCode.mockRejectedValue(apiError(400, "B501", { remainingAttempts: 3 }))
    renderWithIntl(<VerifyEmailPage />)

    expect(await screen.findByRole("alert")).toHaveTextContent(/42/)
    await typeCode("000000")

    expect(await screen.findByRole("alert")).toHaveTextContent(/3/)
    expect(router.replace).not.toHaveBeenCalled()
  })

  it("US1-AC7 코드를 받을 수 없어요를 펼치면 안내와 네이버로 다시 시작·다른 방법으로 가입이 보인다", async () => {
    renderWithIntl(<VerifyEmailPage />)

    await userEvent.click(await screen.findByText("코드를 받을 수 없어요"))

    expect(
      screen.getByText(
        "네이버 내정보에서 연락처 이메일을 내 메일로 바꾼 뒤 다시 시도하거나 다른 방법으로 가입해 주세요.",
      ),
    ).toBeVisible()
    expect(screen.getByRole("button", { name: "네이버로 다시 시작" })).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "다른 방법으로 가입" })).toHaveAttribute("href", "/sign-up")
  })

  it("US1-AC8 같은 네이버로 코드를 이미 맞혔으면 코드를 보내지 않고 닉네임 화면으로 간다", async () => {
    oauth.emailPending.mockResolvedValue({ email: "lee@example.com", provider: "NAVER", next: "SIGN_UP" })
    renderWithIntl(<VerifyEmailPage />)

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/sign-up/nickname"))
    expect(oauth.requestEmailCode).not.toHaveBeenCalled()
  })

  it("US3-AC1 이미 쓰는 이메일이어도 같은 화면이고, 코드를 맞히면 연동 화면으로 간다", async () => {
    oauth.verifyEmailCode.mockResolvedValue({ next: "LINK" })
    renderWithIntl(<VerifyEmailPage />)

    await typeCode("042195")

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/sign-in/link"))
  })

  it("US3-AC6·AC7 연동할 수 없으면(A015) 다른 방식 가입 안내, 읽기 전용 정지(A406)면 정지 안내와 로그인 화면 링크", async () => {
    oauth.verifyEmailCode.mockRejectedValueOnce(apiError(409, "A015"))
    const { unmount } = renderWithIntl(<VerifyEmailPage />)
    await typeCode("042195")

    expect(
      await screen.findByText(/다른 방식으로 가입된 이메일이에요. 원래 방식으로 로그인해 주세요./),
    ).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "로그인 화면으로" })).toHaveAttribute("href", "/sign-in")
    unmount()

    oauth.verifyEmailCode.mockRejectedValueOnce(apiError(403, "A406", { until: "2026-12-31T00:00:00+09:00" }))
    renderWithIntl(<VerifyEmailPage />)
    await typeCode("042195")

    expect(
      await screen.findByText(/정지 중에는 소셜 계정을 연결할 수 없어요. 아이디·비밀번호로 로그인해 주세요./),
    ).toBeInTheDocument()
  })

  it("Edge 이메일 확인 대기가 없으면(A009) 처음부터 다시 안내와 로그인 화면 링크가 보이고 코드를 보내지 않는다", async () => {
    oauth.emailPending.mockRejectedValue(apiError(400, "A009"))
    renderWithIntl(<VerifyEmailPage />)

    expect(await screen.findByText(/확인할 수 있는 시간이 지났어요/)).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "로그인 화면으로" })).toHaveAttribute("href", "/sign-in")
    expect(oauth.requestEmailCode).not.toHaveBeenCalled()
  })
})

describe("코드 연동 화면 (/sign-in/link, method CODE)", () => {
  it("US3-AC2 비밀번호 칸 대신 그 계정의 닉네임#태그 안내와 연동하고 로그인·내 계정이 아니에요가 보인다", async () => {
    renderWithIntl(<SocialLinkPage />)

    expect(
      await screen.findByText("이 이메일로 가입된 계정이 있어요 (모아킴#0421). 이 계정에 네이버를 연동할까요?"),
    ).toBeInTheDocument()
    expect(screen.queryByLabelText("비밀번호")).not.toBeInTheDocument()
    const submit = screen.getByRole("button", { name: "연동하고 로그인" })
    const notMine = screen.getByRole("button", { name: "내 계정이 아니에요" })
    expect(submit.compareDocumentPosition(notMine) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
  })

  it("US3-AC3 연동하고 로그인하면 로그인되고 첫 화면에서 연동됐다는 토스트가 보인다", async () => {
    oauth.linkVerified.mockResolvedValue({ accessToken: "linked-token" })
    landing.fetchLandingPath.mockResolvedValue("/home")
    renderWithIntl(<SocialLinkPage />)

    await userEvent.click(await screen.findByRole("button", { name: "연동하고 로그인" }))

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/home"))
    expect(oauth.link).not.toHaveBeenCalled()
    expect(useAuthStore.getState().accessToken).toBe("linked-token")
    expect(toast.success).toHaveBeenCalledWith("네이버 계정과 연동됐어요. 이제 두 방법으로 로그인할 수 있어요")
  })

  it("US3-AC5 내 계정이 아니에요를 누르면 연동 대기를 버리고 새로 가입할 수 없다는 안내가 보인다", async () => {
    oauth.discardLink.mockResolvedValue(undefined)
    renderWithIntl(<SocialLinkPage />)

    await userEvent.click(await screen.findByRole("button", { name: "내 계정이 아니에요" }))

    expect(oauth.discardLink).toHaveBeenCalledTimes(1)
    expect(oauth.linkVerified).not.toHaveBeenCalled()
    expect(
      screen.getByText(
        "이 이메일은 이미 moa 계정에서 쓰고 있어 새로 가입할 수 없어요. 네이버 내정보에서 연락처 이메일을 바꾸거나 다른 방법으로 가입해 주세요.",
      ),
    ).toBeInTheDocument()
  })

  it("US3-AC8 그사이 연동할 수 없게 되면(A012) 처음부터 다시 안내가 보인다", async () => {
    oauth.linkVerified.mockRejectedValue(apiError(409, "A012"))
    renderWithIntl(<SocialLinkPage />)

    await userEvent.click(await screen.findByRole("button", { name: "연동하고 로그인" }))

    expect(await screen.findByText(/처음부터 다시 로그인해 주세요./)).toBeInTheDocument()
    expect(useAuthStore.getState().status).not.toBe("signedIn")
  })
})

describe("관리자 표시", () => {
  it("US7-AC1 네이버가 연결된 회원은 로그인 방식 배지가 네이버다", () => {
    renderWithIntl(<SocialBadges user={{ socialProviders: ["NAVER"] } as unknown as AdminUser} />)

    expect(screen.getByText("네이버")).toBeInTheDocument()
  })
})
