import { screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { Landing } from "@/components/landing/landing"
import { renderWithIntl } from "../intl"

// moa: 로그인 폼 둘레의 회원가입·아이디·비밀번호 찾기 링크 (specs/019-basic-signup US1-AC1, tasks T028·T034)
// moa 020: 로그인 화면을 랜딩으로 합쳐 회원가입은 랜딩의 "계정 만들기"다 (specs/020-ui-foundation FR-025, 2026-12-06)
vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: vi.fn() }),
  useSearchParams: () => new URLSearchParams(),
}))

describe("랜딩의 로그인 링크", () => {
  it("US1-AC1 로그인 폼 아래에 아이디·비밀번호 찾기, 그 아래에 계정 만들기 링크가 보인다", () => {
    renderWithIntl(<Landing />)

    expect(screen.getByRole("link", { name: "아이디·비밀번호 찾기" })).toHaveAttribute("href", "/sign-in/find")
    expect(screen.getByRole("link", { name: "계정 만들기" })).toHaveAttribute("href", "/sign-up")
  })
})
