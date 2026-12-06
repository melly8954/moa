import { screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ApiError } from "@/api/error"
import { SignInForm as SignInPage } from "@/components/auth/sign-in-form"
import { OAuthErrorAlert } from "@/components/auth/oauth-error-alert"
import { renderWithIntl } from "../intl"

// moa 018: 관리자가 지운 계정의 로그인 안내 (specs/018-member-withdrawal US5-AC10·AC11, tasks T080)
// 비밀번호를 맞혔을 때만 A404가 온다는 규칙은 AdminDeletionNoticeAcceptanceTest가 본다. 여기서는 보이는 안내만 본다
const auth = vi.hoisted(() => ({ login: vi.fn(), supportContact: vi.fn() }))
const params = vi.hoisted(() => ({ value: "" }))

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: vi.fn() }),
  useSearchParams: () => new URLSearchParams(params.value),
}))
vi.mock("@/api", () => ({
  api: { v1: { auth, oauth: { providers: () => Promise.resolve({ providers: [] }) } } },
}))

function deleted(details: Record<string, string>) {
  return new ApiError(401, "A404", { code: "A404", message: "A404", details } as never)
}

async function submit() {
  renderWithIntl(<SignInPage />)
  await userEvent.type(screen.getByLabelText("아이디"), "kim_user")
  await userEvent.type(screen.getByLabelText("비밀번호"), "moa12345")
  await userEvent.click(screen.getByRole("button", { name: "로그인" }))
}

describe("관리자가 지운 계정의 로그인 안내", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    params.value = ""
  })

  it("US5-AC10 아이디·비밀번호 로그인이 A404면 폼 위에 삭제 안내와 운영 이메일이 보인다", async () => {
    auth.login.mockRejectedValue(deleted({ supportEmail: "help@moa.example" }))
    await submit()

    expect(await screen.findByText("관리자가 삭제한 계정이에요. 문의: help@moa.example")).toBeInTheDocument()
  })

  it("US5-AC11 소셜 로그인이 deletedByAdmin으로 돌아오면 운영 이메일을 읽어 같은 안내가 보인다", async () => {
    params.value = "oauthError=deletedByAdmin"
    auth.supportContact.mockResolvedValue({ email: "help@moa.example" })
    renderWithIntl(<OAuthErrorAlert />)

    expect(await screen.findByText("관리자가 삭제한 계정이에요. 문의: help@moa.example")).toBeInTheDocument()
    expect(screen.queryByText(/다른 방식으로 가입된 이메일/)).not.toBeInTheDocument()
  })

  it('Edge 운영 이메일 설정이 없으면 "운영팀에 문의해 주세요"로 안내한다', async () => {
    auth.login.mockRejectedValue(deleted({}))
    await submit()

    expect(await screen.findByText("관리자가 삭제한 계정이에요. 운영팀에 문의해 주세요.")).toBeInTheDocument()
  })
})
