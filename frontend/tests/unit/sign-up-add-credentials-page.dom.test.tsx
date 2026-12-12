import { screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ApiError } from "@/api/error"
import AddCredentialsPage from "@/app/(public)/sign-up/add-credentials/page"
import { useAuthStore } from "@/stores/auth"
import { renderWithIntl } from "../intl"

// moa: 소셜 계정에 아이디·비밀번호 더하기 (specs/019-basic-signup FR-025, contracts/screens.md, tasks T070)
// 계정이 바뀌는지는 EmailSignupAcceptanceTest(US5-AC8~AC10)가 본다. 여기서는 화면에 보이는 것과 이동만 본다
// 2026-12-05: 단추 이름을 "아이디·비밀번호 더하기" → "이 계정에 연동하기"로 바꿨다 (spec 019 US5-AC7 변경, 사용자 승인)
const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn() }))
const emailSignup = vi.hoisted(() => ({ addCredentials: vi.fn(), discardTicket: vi.fn() }))
const toast = vi.hoisted(() => ({ success: vi.fn() }))
const landing = vi.hoisted(() => ({ fetchLandingPath: vi.fn() }))

vi.mock("next/navigation", () => ({ useRouter: () => router }))
vi.mock("sonner", () => ({ toast }))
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

const submit = () => userEvent.click(screen.getByRole("button", { name: "이 계정에 연동하기" }))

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

  it("US5-AC7 맨 위 안내 상자에 그 제공자로 가입한 계정이 이미 있고 새 계정 대신 연동한다는 것이 보인다", () => {
    renderWithIntl(<AddCredentialsPage />)

    expect(
      screen.getByText(
        "이 이메일로 구글로 가입한 계정이 이미 있어요 (모아킴#0421). 새 계정을 만들지 않고 이 계정에 아이디·비밀번호 로그인을 연동해요.",
      ),
    ).toBeInTheDocument()
  })

  it('US5-AC7 "내 계정이 아니에요"를 누르면 아무것도 바꾸지 않고 가입 인증 쿠키와 저장한 값을 지우고 로그인 화면으로 간다', async () => {
    emailSignup.discardTicket.mockResolvedValue(undefined)
    renderWithIntl(<AddCredentialsPage />)

    const notMine = screen.getByRole("link", { name: "내 계정이 아니에요" })
    expect(notMine).toHaveAttribute("href", "/sign-in")
    await userEvent.click(notMine)

    expect(emailSignup.discardTicket).toHaveBeenCalledTimes(1)
    expect(emailSignup.addCredentials).not.toHaveBeenCalled()
    expect(sessionStorage.getItem("moa.signUp.email")).toBeNull()
    expect(sessionStorage.getItem("moa.signUp.credentialTarget")).toBeNull()
  })

  it("US5-AC8 연동하면 첫 화면에서 그 제공자 계정과 연동됐다는 토스트가 보인다", async () => {
    emailSignup.addCredentials.mockResolvedValue({ accessToken: "new-token" })
    landing.fetchLandingPath.mockResolvedValue("/home")
    await fill()
    await submit()

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/home"))
    expect(toast.success).toHaveBeenCalledWith("구글 계정과 연동됐어요. 이제 두 방법으로 로그인할 수 있어요")
  })

  // moa 2026-12-12: 닉네임 고르기 (spec 019 US5-AC11·AC12, 사용자 결정). 서버의 규칙·B202·롤백은 EmailSignupAcceptanceTest가 본다
  it('US5-AC11 닉네임은 기본으로 "지금 닉네임 그대로"이고 입력칸이 없으며, 그대로 저장하면 닉네임을 보내지 않는다', async () => {
    emailSignup.addCredentials.mockResolvedValue({ accessToken: "new-token" })
    landing.fetchLandingPath.mockResolvedValue("/home")
    await fill()

    expect(screen.getByRole("radio", { name: "지금 닉네임 그대로" })).toBeChecked()
    expect(screen.getByRole("radio", { name: "새로 정하기" })).not.toBeChecked()
    expect(screen.queryByLabelText("새 닉네임")).not.toBeInTheDocument()
    await submit()

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/home"))
    expect(emailSignup.addCredentials.mock.calls[0][0]).not.toHaveProperty("nickname")
  })

  it('US5-AC12 "새로 정하기"면 닉네임 칸이 나와 규칙대로 확인해 보내고, 변경 간격이 남은 계정은 고를 수 없고 언제부터 되는지 보이며 B202는 닉네임 칸에 보인다', async () => {
    sessionStorage.setItem(
      "moa.signUp.credentialTarget",
      JSON.stringify({
        nickname: "모아킴",
        nicknameTag: "0421",
        providers: ["GOOGLE"],
        nicknameChangeableAt: "2026-12-20T10:00:00+09:00",
      }),
    )
    const locked = renderWithIntl(<AddCredentialsPage />)
    expect(screen.getByRole("radio", { name: "새로 정하기" })).toHaveAttribute("aria-disabled", "true")
    expect(screen.getByText(/최근에 닉네임을 바꿔서 .*2026.*부터 새로 정할 수 있어요./)).toBeInTheDocument()
    locked.unmount()

    sessionStorage.setItem(
      "moa.signUp.credentialTarget",
      JSON.stringify({ nickname: "모아킴", nicknameTag: "0421", providers: ["GOOGLE"], nicknameChangeableAt: null }),
    )
    emailSignup.addCredentials.mockRejectedValueOnce(apiError(409, "B202"))
    emailSignup.addCredentials.mockResolvedValueOnce({ accessToken: "new-token" })
    landing.fetchLandingPath.mockResolvedValue("/home")
    await fill()
    await userEvent.click(screen.getByRole("radio", { name: "새로 정하기" }))
    await submit()
    expect(await screen.findByText("닉네임을 입력해 주세요.")).toBeInTheDocument()
    expect(emailSignup.addCredentials).not.toHaveBeenCalled()

    await userEvent.type(screen.getByLabelText("새 닉네임"), " 새닉네임 ")
    await submit()
    expect(
      await screen.findByText("아직 닉네임을 바꿀 수 없어요. 지금 닉네임 그대로로 연동해 주세요."),
    ).toBeInTheDocument()
    await submit()

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/home"))
    expect(emailSignup.addCredentials).toHaveBeenLastCalledWith({
      loginId: "kim_user",
      password: "moa12345",
      nickname: "새닉네임",
    })
  })
})
