import { screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ApiError } from "@/api/error"
import { OAuthErrorAlert } from "@/components/auth/oauth-error-alert"
import { SignInForm } from "@/components/auth/sign-in-form"
import { formatDateTime } from "@/lib/format"
import { renderWithIntl } from "../intl"

// moa 021: 접속 차단 정지 안내 (specs/021-member-suspension US3-AC1·AC3 화면, contracts/screens.md "접속 차단 안내", P5)
//   비밀번호를 맞혔을 때만 A405가 온다는 규칙은 AccessBlockedSuspensionAcceptanceTest가 본다. 여기서는 보이는 안내만 본다
const auth = vi.hoisted(() => ({ login: vi.fn(), supportContact: vi.fn() }))
const params = vi.hoisted(() => ({ value: "" }))
const UNTIL = "2026-12-19T10:00:00+09:00"

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: vi.fn() }),
  useSearchParams: () => new URLSearchParams(params.value),
}))
vi.mock("@/api", () => ({
  api: { v1: { auth, oauth: { providers: () => Promise.resolve({ providers: [] }) } } },
}))

function suspended(details: Record<string, string>) {
  return new ApiError(401, "A405", { code: "A405", message: "A405", details } as never)
}

async function submit() {
  renderWithIntl(<SignInForm />)
  await userEvent.type(screen.getByLabelText("아이디"), "kim_user")
  await userEvent.type(screen.getByLabelText("비밀번호"), "moa12345")
  await userEvent.click(screen.getByRole("button", { name: "로그인" }))
}

describe("접속 차단 정지 안내", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    params.value = ""
  })

  it("US3-AC1 아이디·비밀번호 로그인이 A405면 폼 위에 끝 시각과 운영 이메일이 든 정지 안내가 보인다", async () => {
    auth.login.mockRejectedValue(suspended({ until: UNTIL, supportEmail: "help@moa.example" }))
    await submit()

    expect(
      await screen.findByText(
        `이용이 정지된 계정이에요. ${formatDateTime(UNTIL)}까지 이용할 수 없어요. 문의: help@moa.example`,
      ),
    ).toBeInTheDocument()
  })

  it("US3-AC1 영구 정지(until 없음)는 해제될 때까지라고 하고, 운영 이메일이 없으면 문의 줄을 뺀다", async () => {
    auth.login.mockRejectedValue(suspended({}))
    await submit()

    expect(await screen.findByText("이용이 정지된 계정이에요. 해제될 때까지 이용할 수 없어요.")).toBeInTheDocument()
  })

  it("US3-AC3 소셜 로그인이 oauthError=suspended로 돌아오면 운영 이메일을 읽어 같은 안내가 보인다", async () => {
    params.value = `oauthError=suspended&suspendedUntil=${encodeURIComponent(UNTIL)}`
    auth.supportContact.mockResolvedValue({ email: "help@moa.example" })
    renderWithIntl(<OAuthErrorAlert />)

    expect(
      await screen.findByText(
        `이용이 정지된 계정이에요. ${formatDateTime(UNTIL)}까지 이용할 수 없어요. 문의: help@moa.example`,
      ),
    ).toBeInTheDocument()
  })
})
