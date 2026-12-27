import { fireEvent, screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { toast } from "sonner"
import { beforeEach, describe, expect, it, vi } from "vitest"
import ForbiddenWordsPage from "@/app/(admin)/admin/forbidden-words/page"
import { ApiError } from "@/api/error"
import { formatDateTime } from "@/lib/format"
import type { ForbiddenWord } from "@/types/forbidden-word"
import { renderWithIntl } from "../intl"

// moa 025: 금칙어 관리 화면 (specs/025-forbidden-words US5·US6, contracts/screens.md)
//   저장·검사 규칙은 ForbiddenWordAcceptanceTest가 본다. 여기서는 보이는 글과 칸 안내만 본다
const navigation = vi.hoisted(() => ({ query: "", push: vi.fn(), replace: vi.fn() }))
const forbiddenWordAdmin = vi.hoisted(() => ({
  getPage: vi.fn(),
  create: vi.fn(),
  modify: vi.fn(),
  remove: vi.fn(),
  bulkCreate: vi.fn(),
  download: vi.fn(),
}))
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: navigation.push, replace: navigation.replace }),
  usePathname: () => "/admin/forbidden-words",
  useSearchParams: () => new URLSearchParams(navigation.query),
}))
vi.mock("sonner", () => ({ toast: { success: vi.fn(), error: vi.fn() } }))
vi.mock("@/api", () => ({ api: { v1: { forbiddenWordAdmin } } }))

const UPDATED_AT = "2026-12-27T10:00:00+09:00"

function word(id: number, patch: Partial<ForbiddenWord>): ForbiddenWord {
  return { id, keyword: "시발", type: "PROFANITY", action: "BLOCK", updatedAt: UPDATED_AT, ...patch }
}

function page(content: ForbiddenWord[]) {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages: 1 }
}

async function openCreate() {
  renderWithIntl(<ForbiddenWordsPage />)
  await userEvent.click(await screen.findByRole("button", { name: "추가" }))
  return screen.findByRole("dialog")
}

describe("금칙어 관리 화면", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    navigation.query = ""
    forbiddenWordAdmin.getPage.mockResolvedValue(page([]))
  })

  it("US5-AC1 목록은 키워드·종류·처리 방식·바꾼 시각 칸과 줄마다 수정·삭제를 보이고, 예외 단어의 처리 방식은 '-'다", async () => {
    forbiddenWordAdmin.getPage.mockResolvedValue(
      page([
        word(1, {}),
        word(2, { keyword: "존나", action: "MASK" }),
        word(3, { keyword: "시발점", type: "EXCEPTION", action: null }),
      ]),
    )
    renderWithIntl(<ForbiddenWordsPage />)

    await screen.findByText("시발점")
    const table = screen.getByRole("table")
    for (const header of ["키워드", "종류", "처리 방식", "바꾼 시각"])
      expect(within(table).getByRole("columnheader", { name: header })).toBeInTheDocument()
    expect(within(within(table).getByText("존나").closest("tr")!).getByText("가리기")).toBeInTheDocument()
    const exception = within(table).getByText("시발점").closest("tr")!
    expect(within(exception).getByText("예외 단어")).toBeInTheDocument()
    expect(within(exception).getByText("-")).toBeInTheDocument()
    expect(within(table).getAllByText(formatDateTime(UPDATED_AT))).toHaveLength(3)
    expect(within(table).getAllByRole("button", { name: "수정" })).toHaveLength(3)
    expect(within(table).getAllByRole("button", { name: "삭제" })).toHaveLength(3)
    for (const name of ["추가", "일괄 등록", "내려받기"])
      expect(screen.getByRole("button", { name })).toBeInTheDocument()
  })

  it("US5-AC5 이미 있는 키워드(B901)면 키워드 칸 아래 '이미 있는 키워드예요'가 보이고 창은 닫히지 않는다", async () => {
    forbiddenWordAdmin.create.mockRejectedValue(
      new ApiError(409, "B901", { code: "B901", message: "이미 있는 키워드입니다." } as never),
    )
    const dialog = await openCreate()

    await userEvent.type(within(dialog).getByLabelText("키워드"), "시 발")
    await userEvent.click(within(dialog).getByRole("button", { name: "등록" }))

    expect(await within(dialog).findByText("이미 있는 키워드예요")).toBeInTheDocument()
    expect(within(dialog).getByLabelText("키워드")).toHaveAttribute("aria-invalid", "true")
    expect(forbiddenWordAdmin.create).toHaveBeenCalledWith({ keyword: "시 발", type: "PROFANITY", action: "BLOCK" })
  })

  it("US5-AC6 예약어를 고르면 처리 방식은 막기로 고정·꺼짐이고, 예외 단어면 처리 방식 칸이 없어 null로 보낸다", async () => {
    forbiddenWordAdmin.create.mockResolvedValue(word(9, {}))
    const dialog = await openCreate()

    await userEvent.selectOptions(within(dialog).getByLabelText("처리 방식"), "MASK")
    await userEvent.selectOptions(within(dialog).getByLabelText("종류"), "RESERVED")
    expect(within(dialog).getByLabelText("처리 방식")).toBeDisabled()
    expect(within(dialog).getByLabelText("처리 방식")).toHaveValue("BLOCK")

    await userEvent.selectOptions(within(dialog).getByLabelText("종류"), "EXCEPTION")
    expect(within(dialog).queryByLabelText("처리 방식")).not.toBeInTheDocument()
    await userEvent.type(within(dialog).getByLabelText("키워드"), "시발역사")
    await userEvent.click(within(dialog).getByRole("button", { name: "등록" }))

    await waitFor(() =>
      expect(forbiddenWordAdmin.create).toHaveBeenCalledWith({ keyword: "시발역사", type: "EXCEPTION", action: null }),
    )
  })

  it("US5-AC8 숫자만 있는 키워드는 숫자 안내를 보이되 등록은 막지 않고, 숫자가 섞인 키워드는 안내가 없다", async () => {
    forbiddenWordAdmin.create.mockResolvedValue(word(9, { keyword: "18" }))
    const dialog = await openCreate()
    const keyword = within(dialog).getByLabelText("키워드")

    await userEvent.type(keyword, "ㅅ1ㅂ")
    expect(within(dialog).queryByText("평범한 숫자 표현(나이·날짜·시간)도 걸릴 수 있어요")).not.toBeInTheDocument()

    await userEvent.clear(keyword)
    await userEvent.type(keyword, "1 8")
    expect(within(dialog).getByText("평범한 숫자 표현(나이·날짜·시간)도 걸릴 수 있어요")).toBeInTheDocument()
    await userEvent.click(within(dialog).getByRole("button", { name: "등록" }))

    await waitFor(() => expect(forbiddenWordAdmin.create).toHaveBeenCalledTimes(1))
  })

  it("US6-AC1 일괄 등록이 끝나면 'N개 등록, M개 이미 있음' 알림을 보이고 목록을 다시 읽는다", async () => {
    forbiddenWordAdmin.bulkCreate.mockResolvedValue({ createdCount: 2, skippedCount: 2 })
    renderWithIntl(<ForbiddenWordsPage />)
    await userEvent.click(await screen.findByRole("button", { name: "일괄 등록" }))
    const dialog = await screen.findByRole("dialog")

    fireEvent.change(within(dialog).getByLabelText("키워드"), { target: { value: "시발\n존나\n\n존 나\n미친" } })
    expect(within(dialog).getByText("한 줄에 하나, 500줄까지 (4줄)")).toBeInTheDocument()
    await userEvent.selectOptions(within(dialog).getByLabelText("처리 방식"), "MASK")
    await userEvent.click(within(dialog).getByRole("button", { name: "등록" }))

    await waitFor(() => expect(toast.success).toHaveBeenCalledWith("2개 등록, 2개 이미 있음"))
    expect(forbiddenWordAdmin.bulkCreate).toHaveBeenCalledWith({
      text: "시발\n존나\n\n존 나\n미친",
      type: "PROFANITY",
      action: "MASK",
    })
    await waitFor(() => expect(forbiddenWordAdmin.getPage).toHaveBeenCalledTimes(2))
  })

  it("US6-AC2 500줄을 넘으면 칸 아래 줄 수 안내가 보이고 보내지 않는다", async () => {
    renderWithIntl(<ForbiddenWordsPage />)
    await userEvent.click(await screen.findByRole("button", { name: "일괄 등록" }))
    const dialog = await screen.findByRole("dialog")
    const lines = Array.from({ length: 501 }, (_, i) => `새말${i}가`).join("\n")

    fireEvent.change(within(dialog).getByLabelText("키워드"), { target: { value: lines } })

    expect(within(dialog).getByText("한 번에 500줄까지 등록할 수 있어요")).toBeInTheDocument()
    expect(within(dialog).getByRole("button", { name: "등록" })).toBeDisabled()
    expect(forbiddenWordAdmin.bulkCreate).not.toHaveBeenCalled()
  })
})
