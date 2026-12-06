import { screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ApiError } from "@/api/error"
import { SignInForm as SignInPage } from "@/components/auth/sign-in-form"
import { formatDateTime } from "@/lib/format"
import { renderWithIntl } from "../intl"

// moa: 로그인 실패 임시 잠금 안내 (specs/019-basic-signup US4-AC2·AC3, tasks T038)
// 잠금 규칙(다섯째, 잠금 중 맞는 비밀번호)은 LoginLockAcceptanceTest가 본다. 여기서는 A501을 받았을 때의 안내만 본다
const auth = vi.hoisted(() => ({ login: vi.fn() }))

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: vi.fn() }),
  useSearchParams: () => new URLSearchParams(),
}))
vi.mock("@/api", () => ({
  api: { v1: { auth, oauth: { providers: () => Promise.resolve({ providers: [] }) } } },
}))

const LOCKED_UNTIL = "2026-12-05T10:15:00+09:00"

function locked() {
  return new ApiError(401, "A501", { code: "A501", message: "A501", details: { lockedUntil: LOCKED_UNTIL } } as never)
}

async function submit(password: string) {
  renderWithIntl(<SignInPage />)
  await userEvent.type(screen.getByLabelText("아이디"), "kim_user")
  await userEvent.type(screen.getByLabelText("비밀번호"), password)
  await userEvent.click(screen.getByRole("button", { name: "로그인" }))
}

const notice = `로그인을 5번 실패해 ${formatDateTime(LOCKED_UNTIL)}까지 로그인할 수 없어요. 비밀번호를 잊었다면 찾기를 이용해 주세요.`

describe("로그인 화면 임시 잠금 안내", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    auth.login.mockRejectedValue(locked())
  })

  it("US4-AC2 다섯째로 틀려 잠기면 폼 위에 풀리는 시각과 찾기 안내가 보인다", async () => {
    await submit("wrong1234")

    expect(await screen.findByText(notice)).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "아이디·비밀번호 찾기" })).toHaveAttribute("href", "/sign-in/find")
  })

  it("US4-AC3 잠금 중에는 맞는 비밀번호로도 로그인되지 않고 같은 안내가 보인다", async () => {
    await submit("moa12345")

    expect(await screen.findByText(notice)).toBeInTheDocument()
    expect(auth.login).toHaveBeenCalledWith({ loginId: "kim_user", password: "moa12345" })
  })
})
