import { screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ApiError } from "@/api/error"
import SignUpAccountPage from "@/app/(public)/sign-up/account/page"
import { useAuthStore } from "@/stores/auth"
import { renderWithIntl } from "../intl"

// moa: 이메일 가입 2단계 계정 정보 (specs/019-basic-signup contracts/screens.md, tasks T027)
// 회원이 만들어지는지는 EmailSignupAcceptanceTest가 본다. 여기서는 화면의 칸 오류·이동만 본다
const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn() }))
const emailSignup = vi.hoisted(() => ({ signUp: vi.fn() }))
const landing = vi.hoisted(() => ({ fetchLandingPath: vi.fn() }))

vi.mock("next/navigation", () => ({ useRouter: () => router }))
vi.mock("@/components/shell/landing", () => landing)
vi.mock("@/api", () => ({
  api: {
    v1: {
      emailSignup,
      auth: { refresh: () => Promise.reject(new Error("no session")) },
      terms: {
        current: () =>
          Promise.resolve({
            terms: [
              { type: "SERVICE", version: "draft", required: true },
              { type: "PRIVACY", version: "draft", required: true },
            ],
          }),
      },
      legal: {
        version: () =>
          Promise.resolve({
            document: "terms",
            version: "draft",
            effectiveDate: "2026-11-01",
            title: "moa",
            sections: [{ id: "purpose", heading: "1", html: "<p>terms</p>" }],
            state: "CURRENT",
            currentVersion: "draft",
          }),
      },
    },
  },
}))

const EMAIL = "kim@example.com"

function apiError(status: number, code: string, errors: { field: string; message: string }[] = []) {
  return new ApiError(status, code, { code, message: code, errors } as never)
}

async function fill(values: { loginId?: string; password?: string; confirm?: string; agree?: boolean } = {}) {
  renderWithIntl(<SignUpAccountPage />)
  await userEvent.type(screen.getByLabelText("아이디"), values.loginId ?? "kim_user")
  await userEvent.type(screen.getByLabelText("비밀번호"), values.password ?? "moa12345")
  await userEvent.type(screen.getByLabelText("비밀번호 확인"), values.confirm ?? values.password ?? "moa12345")
  await userEvent.type(screen.getByLabelText("닉네임"), "모아킴")
  if (values.agree !== false) {
    await userEvent.click(await screen.findByRole("checkbox", { name: "(필수) 이용약관 동의" }))
    await userEvent.click(screen.getByRole("checkbox", { name: "(필수) 개인정보 수집·이용 동의" }))
  }
}

const submit = () => userEvent.click(screen.getByRole("button", { name: "가입하기" }))

describe("이메일 가입 2단계", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    useAuthStore.setState({ accessToken: null, status: "signedOut", signedOutByUser: false })
    sessionStorage.clear()
    sessionStorage.setItem("moa.signUp.email", EMAIL)
  })

  it("US1-AC3 인증한 이메일이 보이고 바꿀 수 없다", () => {
    renderWithIntl(<SignUpAccountPage />)

    const email = screen.getByLabelText("인증한 이메일")
    expect(email).toHaveValue(EMAIL)
    expect(email).toHaveAttribute("readonly")
  })

  it("US1-AC4 규칙에 맞게 넣고 약관 둘에 동의해 가입하면 로그인되고 첫 화면으로 간다", async () => {
    emailSignup.signUp.mockResolvedValue({ accessToken: "new-token" })
    landing.fetchLandingPath.mockResolvedValue("/home")
    await fill({ loginId: " Kim_User " })
    await submit()

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/home"))
    expect(emailSignup.signUp).toHaveBeenCalledWith({
      loginId: "kim_user",
      password: "moa12345",
      nickname: "모아킴",
      agreements: [
        { type: "SERVICE", version: "draft" },
        { type: "PRIVACY", version: "draft" },
      ],
    })
    expect(useAuthStore.getState().accessToken).toBe("new-token")
    expect(sessionStorage.getItem("moa.signUp.email")).toBeNull()
  })

  it("US1-AC7 이미 쓰는 아이디면 아이디 칸 아래에 안내가 보인다", async () => {
    emailSignup.signUp.mockRejectedValue(apiError(409, "B508"))
    await fill()
    await submit()

    expect(await screen.findByText("이미 쓰는 아이디예요.")).toBeInTheDocument()
    expect(screen.getByLabelText("아이디")).toHaveAttribute("aria-invalid", "true")
  })

  it("US1-AC8 아이디·비밀번호 규칙과 비밀번호 확인이 틀리면 칸마다 이유가 보이고 보내지 않는다", async () => {
    await fill({ loginId: "1moa", password: "onlyletters", confirm: "different1" })
    await submit()

    expect(
      await screen.findByText("영문 소문자로 시작하는 4~20자의 영문 소문자, 숫자, _만 쓸 수 있어요."),
    ).toBeInTheDocument()
    expect(screen.getByText("8~100자로, 영문과 숫자를 하나 이상씩 넣어 주세요.")).toBeInTheDocument()
    expect(screen.getByText("비밀번호가 서로 달라요.")).toBeInTheDocument()
    expect(emailSignup.signUp).not.toHaveBeenCalled()
  })

  it("US1-AC9 필수 약관 중 하나라도 동의하지 않으면 가입 단추가 꺼져 있다", async () => {
    await fill({ agree: false })
    await userEvent.click(await screen.findByRole("checkbox", { name: "(필수) 이용약관 동의" }))

    expect(screen.getByRole("button", { name: "가입하기" })).toBeDisabled()
  })

  it("US5-AC5 그사이 같은 이메일로 다른 방식의 가입이 생기면(B507) 안내와 로그인 링크가 보이고 찾기 링크는 없다", async () => {
    emailSignup.signUp.mockRejectedValue(apiError(409, "B507"))
    await fill()
    await submit()

    expect(
      await screen.findByText(/다른 방식으로 가입된 이메일이에요. 가입한 소셜 계정으로 로그인해 주세요./),
    ).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "로그인 화면으로" })).toHaveAttribute("href", "/sign-in")
    expect(screen.queryByRole("link", { name: "아이디·비밀번호 찾기" })).not.toBeInTheDocument()
    expect(useAuthStore.getState().status).not.toBe("signedIn")
  })

  it("US1-AC10 인증 시간이 지났으면(A502) 안내와 함께 이메일 인증으로 돌아가는 길이 보인다", async () => {
    emailSignup.signUp.mockRejectedValue(apiError(401, "A502"))
    await fill()
    await submit()

    expect(await screen.findByText(/인증 시간이 지났어요. 이메일 인증부터 다시 해 주세요./)).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "회원가입" })).toHaveAttribute("href", "/sign-up")
    expect(useAuthStore.getState().status).not.toBe("signedIn")
  })
})
