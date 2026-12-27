import { screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ChatPanel } from "@/app/(user)/parties/[id]/chat-panel"
import { EditPartyDialog } from "@/app/(user)/parties/[id]/edit-party-dialog"
import { ApiError } from "@/api/error"
import { FORBIDDEN_WORD_MESSAGE } from "@/lib/forbidden-word"
import type { PartyDetail } from "@/types/party"
import { renderWithIntl } from "../intl"

// moa 025 (specs/025-forbidden-words US1-AC2·AC3, contracts/screens.md): 파티 창·채팅의 금칙어 안내
//   걸리고 안 걸리는 규칙은 ForbiddenWordAcceptanceTest가 본다. 여기서는 칸 아래 안내와 입력이 남는지만 본다
const party = vi.hoisted(() => ({ modify: vi.fn(), messages: vi.fn(), sendMessage: vi.fn() }))
vi.mock("next/navigation", () => ({ useRouter: () => ({ push: vi.fn() }) }))
vi.mock("sonner", () => ({ toast: { success: vi.fn(), error: vi.fn() } }))
vi.mock("@/lib/me", () => ({ useMe: () => ({ data: { id: 10 } }) }))
vi.mock("@/providers/realtime-provider", () => ({ useRealtimeConnected: () => true }))
vi.mock("@/api", () => ({
  api: { v1: { party, code: { list: vi.fn().mockResolvedValue([{ code: "LOL", name: "리그 오브 레전드" }]) } } },
}))

const PARTY = {
  id: 7,
  gameCode: "LOL",
  modeCode: null,
  title: "같이 해요",
  description: "편하게",
  joinPolicy: "OPEN",
  capacity: 4,
  tierMinCode: null,
  tierMaxCode: null,
  positionEnabled: false,
  members: [],
  positions: [],
} as unknown as PartyDetail

function forbidden(...fields: string[]) {
  return new ApiError(400, "V001", {
    code: "V001",
    message: "x",
    errors: fields.map((field) => ({ field, message: FORBIDDEN_WORD_MESSAGE })),
  } as never)
}

describe("파티 금칙어 안내", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    party.messages.mockResolvedValue({ items: [], hasMore: false })
  })

  it("US1-AC2 파티 고치기에서 제목·설명이 금칙어에 걸리면 두 칸 아래 금칙어 안내가 보이고 입력은 남는다", async () => {
    party.modify.mockRejectedValue(forbidden("title", "description"))
    renderWithIntl(<EditPartyDialog party={PARTY} open onOpenChange={vi.fn()} />)

    await userEvent.click(await screen.findByRole("button", { name: "저장" }))

    await waitFor(() => expect(screen.getAllByText("사용할 수 없는 말이 있어요")).toHaveLength(2))
    expect(screen.getByLabelText("제목")).toHaveAttribute("aria-invalid", "true")
    expect(screen.getByLabelText("제목")).toHaveValue("같이 해요")
    expect(screen.getByLabelText(/^소개|^설명/)).toHaveValue("편하게")
  })

  it("US1-AC3 채팅이 금칙어에 걸리면 입력 아래 금칙어 안내가 보이고 입력은 지우지 않는다", async () => {
    party.sendMessage.mockRejectedValue(forbidden("content"))
    renderWithIntl(<ChatPanel partyId={7} />)

    await userEvent.type(await screen.findByLabelText("메시지"), "걸리는 말")
    await userEvent.click(screen.getByRole("button", { name: "보내기" }))

    expect(await screen.findByText("사용할 수 없는 말이 있어요")).toBeInTheDocument()
    expect(screen.queryByText("메시지는 1~500자로 보내 주세요.")).not.toBeInTheDocument()
    expect(screen.getByLabelText("메시지")).toHaveValue("걸리는 말")
  })
})
