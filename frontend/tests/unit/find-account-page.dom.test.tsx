import { screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ApiError } from "@/api/error"
import FindAccountPage from "@/app/(public)/sign-in/find/page"
import { useAuthStore } from "@/stores/auth"
import { renderWithIntl } from "../intl"

// moa: 아이디·비밀번호 찾기 (specs/019-basic-signup contracts/screens.md, US3, tasks T034)
// 계정 유무와 메일·비밀번호 규칙은 PasswordResetAcceptanceTest가 본다. 여기서는 화면에 보이는 것과 이동만 본다
const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn() }))
const passwordReset = vi.hoisted(() => ({ requestCode: vi.fn(), verifyCode: vi.fn(), reset: vi.fn() }))

vi.mock("next/navigation", () => ({ useRouter: () => router }))
vi.mock("@/components/shell/landing", () => ({ fetchLandingPath: vi.fn() }))
vi.mock("@/api", () => ({
  api: {
    v1: {
      passwordReset,
      emailSignup: { availability: () => Promise.resolve({ emailSignupEnabled: true }) },
      auth: { refresh: () => Promise.reject(new Error("no session")) },
    },
  },
}))

// 코드 칸(input-otp)이 쓰는 함수. jsdom에는 없다
document.elementFromPoint ??= () => null

const EMAIL = "kim@example.com"

async function verifyCode() {
  renderWithIntl(<FindAccountPage />)
  await userEvent.type(screen.getByLabelText("이메일"), EMAIL)
  await userEvent.click(screen.getByRole("button", { name: "코드 받기" }))
  await userEvent.type(await screen.findByLabelText("인증 코드"), "123456")
  await userEvent.click(screen.getByRole("button", { name: "확인" }))
}

async function submitNewPassword() {
  await userEvent.type(await screen.findByLabelText("새 비밀번호"), "newpass789")
  await userEvent.type(screen.getByLabelText("새 비밀번호 확인"), "newpass789")
  await userEvent.click(screen.getByRole("button", { name: "비밀번호 바꾸기" }))
}

describe("아이디·비밀번호 찾기", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    useAuthStore.setState({ accessToken: null, status: "signedOut", signedOutByUser: false })
    passwordReset.requestCode.mockResolvedValue({ expiresInSeconds: 600, resendAfterSeconds: 60 })
    passwordReset.verifyCode.mockResolvedValue({ loginId: "kim_user" })
  })

  it("US3-AC1 코드를 받으면 계정 유무를 드러내지 않는 안내와 코드 칸, 소셜 가입 안내가 보인다", async () => {
    renderWithIntl(<FindAccountPage />)
    await userEvent.type(screen.getByLabelText("이메일"), EMAIL)
    await userEvent.click(screen.getByRole("button", { name: "코드 받기" }))

    expect(passwordReset.requestCode).toHaveBeenCalledWith({ email: EMAIL })
    expect(await screen.findByText("가입된 이메일이면 코드를 보냈어요.")).toBeInTheDocument()
    expect(screen.getByLabelText("인증 코드")).toBeInTheDocument()
    expect(screen.getByText("소셜 계정으로 가입했다면 그 계정으로 로그인해 주세요.")).toBeInTheDocument()
  })

  it("US3-AC3 맞는 코드를 넣으면 그 회원의 아이디와 새 비밀번호·확인 칸이 보인다", async () => {
    await verifyCode()

    expect(await screen.findByText("아이디는 kim_user예요")).toBeInTheDocument()
    expect(screen.getByLabelText("새 비밀번호")).toBeInTheDocument()
    expect(screen.getByLabelText("새 비밀번호 확인")).toBeInTheDocument()
  })

  it("US3-AC4 규칙에 맞는 새 비밀번호를 저장하면 비밀번호를 바꿨다는 안내가 있는 로그인 화면으로 간다", async () => {
    passwordReset.reset.mockResolvedValue(undefined)
    await verifyCode()
    await submitNewPassword()

    expect(passwordReset.reset).toHaveBeenCalledWith({ newPassword: "newpass789" })
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/sign-in?reset=done"))
  })

  it("US3-AC7 코드를 맞힌 뒤 시간이 지나 저장하면(A503) 처음부터 다시 하라는 안내와 이메일 단계가 보인다", async () => {
    passwordReset.reset.mockRejectedValue(new ApiError(401, "A503", { code: "A503", message: "A503" } as never))
    await verifyCode()
    await submitNewPassword()

    expect(await screen.findByText("재설정 시간이 지났어요. 처음부터 다시 해 주세요.")).toBeInTheDocument()
    expect(screen.getByRole("button", { name: "코드 받기" })).toBeInTheDocument()
    expect(screen.queryByText("아이디는 kim_user예요")).not.toBeInTheDocument()
    expect(router.replace).not.toHaveBeenCalled()
  })
})
