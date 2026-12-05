import { screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ApiError } from "@/api/error"
import AddCredentialsPage from "@/app/(public)/sign-up/add-credentials/page"
import { useAuthStore } from "@/stores/auth"
import { renderWithIntl } from "../intl"

// moa: 소셜 계정에 아이디·비밀번호 더하기 (specs/019-basic-signup FR-025, contracts/screens.md, tasks T070)
// 계정이 바뀌는지는 EmailSignupAcceptanceTest(US5-AC8~AC10)가 본다. 여기서는 화면에 보이는 것과 이동만 본다
const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn() }))
const emailSignup = vi.hoisted(() => ({ addCredentials: vi.fn() }))
const landing = vi.hoisted(() => ({ fetchLandingPath: vi.fn() }))

vi.mock("next/navigation", () => ({ useRouter: () => router }))
vi.mock("@/components/shell/landing", () => landing)
vi.mock("@/api", () => ({
  api: { v1: { emailSignup, auth: { refresh: () => Promise.reject(new Error("no session")) } } },
}))

const EMAIL = "kim@example.com"

function apiError(status: number, code: string) {
  return new ApiError(status, code, { code, message: code, errors: [] } as never)
}

async function fill(loginId = "kim_user", password = "moa12345") {
  renderWithIntl(<AddCredentialsPage />)
  await userEvent.type(screen.getByLabelText("아이디"), loginId)
  await userEvent.type(screen.getByLabelText("비밀번호"), password)
  await userEvent.type(screen.getByLabelText("비밀번호 확인"), password)
}

const submit = () => userEvent.click(screen.getByRole("button", { name: "아이디·비밀번호 더하기" }))

describe("소셜 계정에 아이디·비밀번호 더하기", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    useAuthStore.setState({ accessToken: null, status: "signedOut", signedOutByUser: false })
    sessionStorage.clear()
    sessionStorage.setItem("moa.signUp.email", EMAIL)
    sessionStorage.setItem(
      "moa.signUp.credentialTarget",
      JSON.stringify({ nickname: "모아킴", nicknameTag: "0421", providers: ["GOOGLE"] }),
    )
  })

  it("US5-AC7 그 계정의 닉네임#태그·제공자와 바꿀 수 없는 이메일, 아이디·비밀번호 칸이 있고 닉네임·약관 칸은 없다", () => {
    renderWithIntl(<AddCredentialsPage />)

    expect(screen.getByRole("heading", { name: "구글로 가입된 계정에 아이디·비밀번호를 더해요" })).toBeInTheDocument()
    expect(screen.getByLabelText("계정")).toHaveValue("모아킴#0421")
    expect(screen.getByLabelText("인증한 이메일")).toHaveValue(EMAIL)
    expect(screen.getByLabelText("인증한 이메일")).toHaveAttribute("readonly")
    expect(screen.getByLabelText("아이디")).toBeInTheDocument()
    expect(screen.getByLabelText("비밀번호 확인")).toBeInTheDocument()
    expect(screen.queryByLabelText("닉네임")).not.toBeInTheDocument()
    expect(screen.queryByRole("checkbox")).not.toBeInTheDocument()
  })

  it("US5-AC8 저장하면 로그인되고 첫 화면으로 가며 저장해 둔 이메일·계정 정보를 지운다", async () => {
    emailSignup.addCredentials.mockResolvedValue({ accessToken: "new-token" })
    landing.fetchLandingPath.mockResolvedValue("/home")
    await fill(" Kim_User ")
    await submit()

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/home"))
    expect(emailSignup.addCredentials).toHaveBeenCalledWith({ loginId: "kim_user", password: "moa12345" })
    expect(useAuthStore.getState().accessToken).toBe("new-token")
    expect(sessionStorage.getItem("moa.signUp.email")).toBeNull()
    expect(sessionStorage.getItem("moa.signUp.credentialTarget")).toBeNull()
  })

  it("US5-AC10 이미 쓰는 아이디는 아이디 칸 오류, 더할 수 없게 되면(A502) 처음부터 다시 안내가 보인다", async () => {
    emailSignup.addCredentials.mockRejectedValueOnce(apiError(409, "B508"))
    emailSignup.addCredentials.mockRejectedValueOnce(apiError(401, "A502"))
    await fill()
    await submit()

    expect(await screen.findByText("이미 쓰는 아이디예요.")).toBeInTheDocument()
    expect(screen.getByLabelText("아이디")).toHaveAttribute("aria-invalid", "true")

    await submit()

    expect(
      await screen.findByText(/인증 시간이 지났거나 지금은 더할 수 없는 계정이에요. 처음부터 다시 해 주세요./),
    ).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "회원가입" })).toHaveAttribute("href", "/sign-up")
    expect(useAuthStore.getState().status).not.toBe("signedIn")
  })

  it("Edge 저장한 계정 정보가 없으면(새 탭) 1단계로 돌아간다", async () => {
    sessionStorage.removeItem("moa.signUp.credentialTarget")
    renderWithIntl(<AddCredentialsPage />)

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/sign-up"))
  })
})
