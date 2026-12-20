import { UserRound } from "lucide-react"
import { useTranslations } from "next-intl"
import { cn } from "@/lib/utils"

// 자리 표시 (moa: specs/020-ui-foundation design-system.md 7장 "자리 표시", 2026-12-10)
//   파티 인원을 수가 아니라 자리로 보인다: 찬 자리는 채운 원, 빈 자리는 초록 점선 원, 그리고 "N자리 남음"
//   filled·open: 자리마다 안에 둘 글자(포지션 첫 글자). 모르면 null이고, 찬 자리는 사람 아이콘을 둔다
//   자리가 8개를 넘으면 앞 7개와 "+N". 화면 읽기 도구에는 "5자리 중 2자리 남음" 한 줄로만 읽힌다
//   모집 목록 줄(party-card)과 랜딩 견본 카드(landing)가 쓴다. 서버·브라우저 어디서든 그린다
export type SeatLabel = string | null

const MAX_SEATS = 8

export function Seats({
  filled,
  open,
  className,
}: {
  filled: readonly SeatLabel[]
  open: readonly SeatLabel[]
  className?: string
}) {
  const t = useTranslations("party.seats")
  const seats = [...filled.map((label) => ({ label, taken: true })), ...open.map((label) => ({ label, taken: false }))]
  const shown = seats.length > MAX_SEATS ? seats.slice(0, MAX_SEATS - 1) : seats
  const hidden = seats.length - shown.length
  const left = open.length
  return (
    <span className={cn("flex flex-wrap items-center gap-x-3 gap-y-1", className)}>
      <span className="sr-only">
        {left > 0 ? t("summary", { total: seats.length, left }) : t("summaryFull", { total: seats.length })}
      </span>
      <span aria-hidden className="flex items-center gap-1">
        {shown.map((seat, i) => (
          <span
            key={i}
            className={cn(
              "flex size-6 shrink-0 items-center justify-center rounded-full text-xs font-medium",
              seat.taken
                ? "bg-muted text-muted-foreground"
                : "border-[1.5px] border-dashed border-primary bg-primary-soft text-primary-soft-foreground",
            )}
          >
            {seat.label ?? (seat.taken && <UserRound className="size-3.5" />)}
          </span>
        ))}
        {hidden > 0 && <span className="text-meta text-muted-foreground tabular-nums">+{hidden}</span>}
      </span>
      <span
        aria-hidden
        className={cn("text-sm whitespace-nowrap", left > 0 ? "font-semibold text-primary" : "text-muted-foreground")}
      >
        {left > 0 ? t("left", { left }) : t("full")}
      </span>
    </span>
  )
}
