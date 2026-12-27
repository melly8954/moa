import { formatDate, formatDateTime } from "@/lib/format"
import { cn } from "@/lib/utils"

// 채팅 줄 (moa: specs/020-ui-foundation Session 2026-12-27 "채팅 모양"). 길드 채널과 파티 채팅이 함께 쓴다
//   슬랙·디스코드처럼 같은 사람이 5분 안에 이어 보낸 메시지는 한 묶음이다. 묶음 머리에만 아바타 자리·이름·시각을 두고,
//   이어진 줄은 글만 둔다(시각은 줄에 올리거나 포커스하면 보인다). 내 메시지도 같은 왼쪽 줄이다
//   날짜가 바뀌면 날짜 선을 둔다. 안내(SYSTEM)는 가운데 작은 글씨이고 묶음을 끊는다

export type ChatItem = {
  id: number
  type: "CHAT" | "SYSTEM"
  sender: { userId: number; displayName: string } | null
  content: string | null
  sentAt: string
}

export type ChatLineLayout = { groupStart: boolean; dayStart: boolean }

/** 묶음으로 보는 간격. 이보다 오래 쉬었다 보내면 새 묶음이다 */
export const GROUP_GAP_MS = 5 * 60 * 1000

/** 메시지마다 묶음 머리인지, 날짜가 바뀌는 첫 메시지인지. 오래된 것부터 놓인 목록을 받는다 */
export function chatLayout(items: readonly ChatItem[]): Map<number, ChatLineLayout> {
  const layout = new Map<number, ChatLineLayout>()
  let previous: ChatItem | undefined
  for (const item of items) {
    const dayStart = !previous || formatDate(previous.sentAt) !== formatDate(item.sentAt)
    const groupStart =
      item.type !== "CHAT" ||
      dayStart ||
      !previous ||
      previous.type !== "CHAT" ||
      previous.sender?.userId !== item.sender?.userId ||
      new Date(item.sentAt).getTime() - new Date(previous.sentAt).getTime() > GROUP_GAP_MS
    layout.set(item.id, { groupStart, dayStart })
    previous = item
  }
  return layout
}

/** 한 줄. systemText는 안내 문구(번역한 글자), senderLabel은 보낸 사람 이름(내 것이면 "나") */
export function ChatLine({
  message,
  layout,
  mine,
  senderLabel,
  systemText,
}: {
  message: ChatItem
  layout: ChatLineLayout
  mine: boolean
  senderLabel: string
  systemText: string
}) {
  const time = formatDateTime(message.sentAt).slice(11)
  return (
    <>
      {layout.dayStart && (
        <div className="flex items-center gap-3 py-2 text-xs text-muted-foreground">
          <span aria-hidden className="h-px flex-1 bg-border" />
          <time dateTime={message.sentAt} className="tabular-nums">
            {formatDate(message.sentAt)}
          </time>
          <span aria-hidden className="h-px flex-1 bg-border" />
        </div>
      )}
      {message.type === "SYSTEM" ? (
        <p className="py-1 text-center text-xs text-muted-foreground">
          {systemText}{" "}
          <time dateTime={message.sentAt} className="sr-only">
            {formatDateTime(message.sentAt)}
          </time>
        </p>
      ) : layout.groupStart ? (
        <div className={cn("-mx-2 flex gap-3 rounded-lg px-2 pt-1.5 pb-0.5 hover:bg-accent/50", "mt-2 first:mt-0")}>
          <span
            aria-hidden
            className={cn(
              "mt-0.5 flex size-9 shrink-0 items-center justify-center rounded-full text-sm font-semibold",
              mine ? "bg-primary-soft text-primary-soft-foreground" : "bg-muted text-muted-foreground",
            )}
          >
            {Array.from(message.sender?.displayName.trim() ?? "")[0] ?? ""}
          </span>
          <div className="flex min-w-0 flex-1 flex-col">
            <p className="flex items-baseline gap-2">
              <span className="truncate text-sm font-semibold">{senderLabel}</span>
              <time dateTime={message.sentAt} className="shrink-0 text-xs text-muted-foreground tabular-nums">
                {time}
              </time>
            </p>
            <p className="text-body wrap-anywhere whitespace-pre-wrap">{message.content}</p>
          </div>
        </div>
      ) : (
        <div className="group -mx-2 flex gap-3 rounded-lg px-2 py-0.5 hover:bg-accent/50">
          <time
            dateTime={message.sentAt}
            className="w-9 shrink-0 pt-0.5 text-right text-xs text-muted-foreground tabular-nums opacity-0 group-focus-within:opacity-100 group-hover:opacity-100"
          >
            {time}
          </time>
          <p className="min-w-0 flex-1 text-body wrap-anywhere whitespace-pre-wrap">
            <span className="sr-only">{senderLabel}: </span>
            {message.content}
          </p>
        </div>
      )}
    </>
  )
}
