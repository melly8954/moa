import { screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { SignInForm as SignInPage } from "@/components/auth/sign-in-form"
import { renderWithIntl } from "../intl"

// moa: 비밀번호를 재설정한 뒤 로그인 화면의 안내 (specs/019-basic-signup US3-AC4, tasks T034)
// 찾기 화면이 /sign-in?reset=done으로 보낸다
vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: vi.fn() }),
  useSearchParams: () => new URLSearchParams("reset=done"),
}))

describe("로그인 화면 재설정 안내", () => {
  it("US3-AC4 비밀번호를 바꾸고 로그인 화면에 오면 비밀번호를 바꿨다는 안내가 보인다", () => {
    renderWithIntl(<SignInPage />)

    expect(screen.getByRole("status")).toHaveTextContent("비밀번호를 바꿨어요. 새 비밀번호로 로그인해 주세요.")
  })
})
