import { act, screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { useMutation } from "@tanstack/react-query"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ApiError } from "@/api/error"
import { SuspensionBanner } from "@/components/suspension/suspension-banner"
import { formatDateTime } from "@/lib/format"
import { useErrorMessages } from "@/lib/error-messages"
import { renderWithIntl } from "../intl"

// moa 021: 읽기 전용 정지 띠 (specs/021-member-suspension US2-AC1·AC4 화면, FR-010, contracts/screens.md)
//   막히는 쓰기는 서버가 A406으로 막고(ReadOnlySuspensionAcceptanceTest), 화면은 정지 안내 문구를 보이고 띠를 다시 읽는다
const mocks = vi.hoisted(() => ({ mine: vi.fn() }))
const ENDS_AT = "2026-12-19T10:00:00+09:00"

vi.mock("@/lib/me", () => ({ useMe: () => ({ data: { role: "USER" } }) }))
vi.mock("@/stores/auth", () => ({
  useAuthStore: (select: (state: { status: string }) => unknown) => select({ status: "signedIn" }),
}))
vi.mock("@/api", () => ({ api: { v1: { suspension: { mine: mocks.mine } } } }))

// 막히는 쓰기 단추가 있는 화면 (예: 파티 만들기)
function WriteButton() {
  const { describeError } = useErrorMessages()
  const write = useMutation({
    mutationFn: () => Promise.reject(new ApiError(403, "A406", { code: "A406", message: "A406" } as never)),
  })
  return (
    <>
      <button type="button" onClick={() => write.mutate()}>
        파티 만들기
      </button>
      {write.error && <p>{describeError(write.error).message}</p>}
    </>
  )
}

describe("읽기 전용 정지 띠", () => {
  beforeEach(() => vi.clearAllMocks())

  it("US2-AC1 읽기 전용 정지 회원에게 끝 시각이 든 띠가 보이고, 자세히를 누르면 사유와 운영 이메일이 보인다", async () => {
    mocks.mine.mockResolvedValue({
      type: "READ_ONLY",
      endsAt: ENDS_AT,
      reason: "욕설 반복",
      supportEmail: "help@moa.example",
    })
    renderWithIntl(<SuspensionBanner />)

    const banner = await screen.findByRole("status")
    expect(banner).toHaveTextContent(`읽기 전용으로 이용이 정지됐어요 (${formatDateTime(ENDS_AT)}까지)`)
    expect(screen.queryByText("사유: 욕설 반복")).not.toBeInTheDocument()

    await userEvent.click(screen.getByRole("button", { name: "자세히" }))
    expect(screen.getByText("사유: 욕설 반복")).toBeInTheDocument()
    expect(screen.getByText("문의: help@moa.example")).toBeInTheDocument()
  })

  it("US2-AC1 영구 정지는 해제될 때까지라고 하고, 정지 중이 아니면 띠가 없다", async () => {
    mocks.mine.mockResolvedValueOnce({ type: "READ_ONLY", endsAt: null, reason: "사유", supportEmail: null })
    const { unmount } = renderWithIntl(<SuspensionBanner />)
    expect(await screen.findByText("읽기 전용으로 이용이 정지됐어요 (해제될 때까지)")).toBeInTheDocument()
    unmount()

    mocks.mine.mockResolvedValueOnce(null)
    renderWithIntl(<SuspensionBanner />)
    await waitFor(() => expect(mocks.mine).toHaveBeenCalledTimes(2))
    expect(screen.queryByRole("status")).not.toBeInTheDocument()
  })

  it("US2-AC4 막히는 쓰기 단추를 누르면 서버 A406 정지 안내가 보이고 띠를 다시 읽는다", async () => {
    mocks.mine.mockResolvedValueOnce(null)
    mocks.mine.mockResolvedValue({ type: "READ_ONLY", endsAt: ENDS_AT, reason: "사유", supportEmail: null })
    renderWithIntl(
      <>
        <SuspensionBanner />
        <WriteButton />
      </>,
    )
    await waitFor(() => expect(mocks.mine).toHaveBeenCalledTimes(1))

    await act(() => userEvent.click(screen.getByRole("button", { name: "파티 만들기" })))

    expect(await screen.findByText("읽기 전용 정지 중이라 할 수 없어요.")).toBeInTheDocument()
    expect(await screen.findByRole("status")).toHaveTextContent("읽기 전용으로 이용이 정지됐어요")
  })
})
