import { screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import SignInPage from "@/app/(public)/sign-in/page"
import { renderWithIntl } from "../intl"

// moa: 로그인 화면의 회원가입·아이디·비밀번호 찾기 링크 (specs/019-basic-signup US1-AC1, tasks T028·T034)
vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: vi.fn() }),
  useSearchParams: () => new URLSearchParams(),
}))

describe("로그인 화면 링크", () => {
  it("US1-AC1 아이디·비밀번호 폼 아래에 회원가입과 아이디·비밀번호 찾기 링크가 보인다", () => {
    renderWithIntl(<SignInPage />)

    expect(screen.getByRole("link", { name: "회원가입" })).toHaveAttribute("href", "/sign-up")
    expect(screen.getByRole("link", { name: "아이디·비밀번호 찾기" })).toHaveAttribute("href", "/sign-in/find")
  })
})
