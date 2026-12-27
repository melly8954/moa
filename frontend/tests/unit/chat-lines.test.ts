import { describe, expect, it } from "vitest"
import { type ChatItem, chatLayout } from "@/components/chat/chat-lines"

// 채팅 묶음 나누기 (specs/020-ui-foundation Session 2026-12-27 "채팅 모양")
//   같은 사람이 5분 안에 이어 보낸 메시지는 한 묶음, 안내·다른 사람·5분 넘는 쉼·날짜 바뀜은 새 묶음
let nextId = 1
const chat = (userId: number, sentAt: string): ChatItem => ({
  id: nextId++,
  type: "CHAT",
  sender: { userId, displayName: `회원${userId}` },
  content: "안녕",
  sentAt,
})
const system = (sentAt: string): ChatItem => ({ id: nextId++, type: "SYSTEM", sender: null, content: null, sentAt })

describe("chatLayout", () => {
  it("같은 사람이 5분 안에 이어 보내면 첫 메시지만 묶음 머리다", () => {
    const items = [chat(1, "2026-12-27T06:00:00Z"), chat(1, "2026-12-27T06:02:00Z"), chat(1, "2026-12-27T06:05:00Z")]
    const layout = chatLayout(items)
    expect(items.map((m) => layout.get(m.id)?.groupStart)).toEqual([true, false, false])
  })

  it("5분 넘게 쉬었거나 다른 사람이면 새 묶음이다", () => {
    const items = [chat(1, "2026-12-27T06:00:00Z"), chat(1, "2026-12-27T06:05:01Z"), chat(2, "2026-12-27T06:05:30Z")]
    const layout = chatLayout(items)
    expect(items.map((m) => layout.get(m.id)?.groupStart)).toEqual([true, true, true])
  })

  it("안내는 묶음을 끊는다", () => {
    const items = [chat(1, "2026-12-27T06:00:00Z"), system("2026-12-27T06:00:30Z"), chat(1, "2026-12-27T06:01:00Z")]
    const layout = chatLayout(items)
    expect(items.map((m) => layout.get(m.id)?.groupStart)).toEqual([true, true, true])
  })

  it("한국 시간으로 날짜가 바뀌면 날짜 선을 두고 새 묶음이다", () => {
    // 2026-12-27 23:59 KST(14:59Z)와 2026-12-28 00:01 KST(15:01Z)
    const items = [chat(1, "2026-12-27T14:59:00Z"), chat(1, "2026-12-27T15:01:00Z")]
    const layout = chatLayout(items)
    expect(items.map((m) => layout.get(m.id))).toEqual([
      { groupStart: true, dayStart: true },
      { groupStart: true, dayStart: true },
    ])
  })
})
