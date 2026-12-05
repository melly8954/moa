import { screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ApiError } from "@/api/error"
import SignUpPage from "@/app/(public)/sign-up/page"
import { useAuthStore } from "@/stores/auth"
import { renderWithIntl } from "../intl"

// moa: 이메일 가입 1단계 (specs/019-basic-signup contracts/screens.md, tasks T025·T026)
// 메일 발송·코드 확인의 서버 규칙은 EmailSignupAcceptanceTest가 본다. 여기서는 화면에 보이는 것만 본다
const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn() }))
const emailSignup = vi.hoisted(() => ({
  availability: vi.fn(),
  requestCode: vi.fn(),
  verifyCode: vi.fn(),
}))
const landing = vi.hoisted(() => ({ fetchLandingPath: vi.fn() }))

vi.mock("next/navigation", () => ({ useRouter: () => router }))
vi.mock("@/components/shell/landing", () => landing)
vi.mock("@/api", () => ({
  api: { v1: { emailSignup, auth: { refresh: () => Promise.reject(new Error("no session")) } } },
}))

const EMAIL = "kim@example.com"

// 코드 칸(input-otp)이 쓰는 함수. jsdom에는 없다
document.elementFromPoint ??= () => null

function apiError(code: string, details: Record<string, number> = {}) {
  return new ApiError(400, code, { code, message: code, details } as never)
}

async function requestCode() {
  renderWithIntl(<SignUpPage />)
  await userEvent.type(screen.getByLabelText("이메일"), EMAIL)
  await userEvent.click(screen.getByRole("button", { name: "코드 받기" }))
}

async function typeCode(code: string) {
  await userEvent.type(await screen.findByLabelText("인증 코드"), code)
}

describe("이메일 가입 1단계", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    useAuthStore.setState({ accessToken: null, status: "signedOut", signedOutByUser: false })
    emailSignup.availability.mockResolvedValue({ emailSignupEnabled: true })
    emailSignup.requestCode.mockResolvedValue({ expiresInSeconds: 600, resendAfterSeconds: 60 })
    sessionStorage.clear()
  })

  it("US1-AC2 코드를 받으면 코드 입력 칸과 남은 시간 10:00, 스팸함 안내가 보인다", async () => {
    await requestCode()

    expect(emailSignup.requestCode).toHaveBeenCalledWith({ email: EMAIL })
    expect(await screen.findByLabelText("인증 코드")).toBeInTheDocument()
    expect(screen.getByText(/남은 시간 10:00/)).toBeInTheDocument()
    expect(screen.getByText(`${EMAIL}로 인증 코드를 보냈어요.`)).toBeInTheDocument()
    expect(screen.getByText("메일이 안 보이면 스팸함을 확인해 주세요.")).toBeInTheDocument()
    expect(screen.getByLabelText("이메일")).toHaveAttribute("readonly")
  })

  it("US1-AC3 맞는 코드를 넣으면 인증한 이메일을 들고 계정 정보 화면으로 간다 (주소에는 이메일이 없다)", async () => {
    emailSignup.verifyCode.mockResolvedValue({ email: EMAIL })
    await requestCode()
    await typeCode("123456")
    await userEvent.click(screen.getByRole("button", { name: "확인" }))

    expect(emailSignup.verifyCode).toHaveBeenCalledWith({ email: EMAIL, code: "123456" })
    await waitFor(() => expect(router.push).toHaveBeenCalledWith("/sign-up/account"))
    expect(sessionStorage.getItem("moa.signUp.email")).toBe(EMAIL)
  })

  it("US5-AC7 소셜 회원의 이메일이면(next ADD_CREDENTIALS) 그 계정 정보를 들고 아이디·비밀번호 더하기 화면으로 간다", async () => {
    emailSignup.verifyCode.mockResolvedValue({
      email: EMAIL,
      next: "ADD_CREDENTIALS",
      nickname: "모아킴",
      nicknameTag: "0421",
      providers: ["GOOGLE"],
    })
    await requestCode()
    await typeCode("123456")
    await userEvent.click(screen.getByRole("button", { name: "확인" }))

    await waitFor(() => expect(router.push).toHaveBeenCalledWith("/sign-up/add-credentials"))
    expect(router.push).not.toHaveBeenCalledWith("/sign-up/account")
    expect(sessionStorage.getItem("moa.signUp.email")).toBe(EMAIL)
    expect(JSON.parse(sessionStorage.getItem("moa.signUp.credentialTarget") ?? "null")).toEqual({
      nickname: "모아킴",
      nicknameTag: "0421",
      providers: ["GOOGLE"],
    })
  })

  it("US1-AC12 로그인한 사람이 열면 가입 화면 대신 로그인 뒤 첫 화면으로 간다", async () => {
    useAuthStore.setState({ accessToken: "token", status: "signedIn", signedOutByUser: false })
    landing.fetchLandingPath.mockResolvedValue("/home")

    renderWithIntl(<SignUpPage />)

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/home"))
    expect(screen.queryByLabelText("이메일")).not.toBeInTheDocument()
  })

  it("US2-AC1 만료된 코드를 넣으면 만료 안내와 다시 받기 단추가 보인다", async () => {
    emailSignup.verifyCode.mockRejectedValue(apiError("B502"))
    await requestCode()
    await typeCode("123456")
    await userEvent.click(screen.getByRole("button", { name: "확인" }))

    expect(await screen.findByText("인증 코드가 만료됐어요. 다시 받아 주세요.")).toBeInTheDocument()
    expect(screen.getByRole("button", { name: "다시 받기" })).toBeEnabled()
    expect(screen.getByRole("button", { name: "확인" })).toBeDisabled()
  })

  it("US2-AC5 틀린 코드를 넣으면 남은 시도 횟수가 보인다", async () => {
    emailSignup.verifyCode.mockRejectedValue(apiError("B501", { remainingAttempts: 3 }))
    await requestCode()
    await typeCode("000000")
    await userEvent.click(screen.getByRole("button", { name: "확인" }))

    expect(await screen.findByText("인증 코드가 맞지 않아요. 3번 더 시도할 수 있어요.")).toBeInTheDocument()
  })

  it("US5-AC5 코드를 맞혔는데 그사이 회원 이메일로 쓰이면(B506) 안내와 찾기·로그인 링크가 보인다", async () => {
    emailSignup.verifyCode.mockRejectedValue(apiError("B506"))
    await requestCode()
    await typeCode("123456")
    await userEvent.click(screen.getByRole("button", { name: "확인" }))

    expect(await screen.findByText(/이미 가입된 이메일이에요./)).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "아이디·비밀번호 찾기" })).toHaveAttribute("href", "/sign-in/find")
    expect(router.push).not.toHaveBeenCalled()
  })

  it("US2-AC2 코드를 받은 지 60초 안에는 다시 받기 단추가 꺼져 있고 남은 초가 보인다", async () => {
    await requestCode()

    const resend = await screen.findByRole("button", { name: /초 뒤 다시 받기/ })
    expect(resend).toBeDisabled()
    expect(resend).toHaveTextContent(/^(60|59)초 뒤 다시 받기$/)

    // 이메일을 바꿨다가 같은 이메일로 다시 받으려 하면 서버가 알려 준 초(retryAfterSeconds)로 맞춘다 (T031)
    emailSignup.requestCode.mockRejectedValueOnce(apiError("B504", { retryAfterSeconds: 42 }))
    await userEvent.click(screen.getByRole("button", { name: "이메일 바꾸기" }))
    await userEvent.click(screen.getByRole("button", { name: "코드 받기" }))

    expect(await screen.findByText("42초 뒤에 다시 받을 수 있어요.")).toBeInTheDocument()
    expect(screen.getByRole("button", { name: /초 뒤 다시 받기/ })).toHaveTextContent(/^(42|41)초 뒤 다시 받기$/)
    expect(screen.getByRole("button", { name: /초 뒤 다시 받기/ })).toBeDisabled()
    expect(emailSignup.requestCode).toHaveBeenCalledTimes(2)
  })
})
