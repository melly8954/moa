"use client"

import { Crown } from "lucide-react"
import Link from "next/link"
import { useTranslations } from "next-intl"
import { CodeName } from "@/components/code/code-select"
import { Seats, type SeatLabel } from "@/components/party/seats"
import { Badge } from "@/components/ui/badge"
import { useCodes } from "@/lib/codes"
import { cn } from "@/lib/utils"
import { modeGroupOf, positionGroupOf, tierGroupOf } from "@/lib/schemas/party"
import type { JoinPolicy, OpenPosition, PartySummary } from "@/types/party"

// 파티 표시 조각 (모집 카드, 내 파티, 초대 입장 화면이 함께 쓴다)

export function JoinPolicyBadge({ policy }: { policy: JoinPolicy }) {
  const t = useTranslations("party.policy")
  return (
    <Badge variant="secondary" className={cn(policy === "OPEN" && "bg-primary-soft text-primary-soft-foreground")}>
      {t(policy)}
    </Badge>
  )
}

// 게임 · 모드
export function GameModeText({ gameCode, modeCode }: { gameCode: string; modeCode: string | null }) {
  return (
    <>
      <CodeName groupCode="GAME" code={gameCode} />
      {modeCode && (
        <>
          {" · "}
          <CodeName groupCode={modeGroupOf(gameCode)} code={modeCode} />
        </>
      )}
    </>
  )
}

// 티어 조건: "골드 ~ 다이아몬드", "골드 이상", "다이아몬드 이하". 없으면 그리지 않는다
export function TierRangeText({
  gameCode,
  tierMinCode,
  tierMaxCode,
}: {
  gameCode: string
  tierMinCode: string | null
  tierMaxCode: string | null
}) {
  const t = useTranslations("party.card")
  const group = tierGroupOf(gameCode)
  if (!tierMinCode && !tierMaxCode) return null
  const min = tierMinCode ? <CodeName groupCode={group} code={tierMinCode} /> : null
  const max = tierMaxCode ? <CodeName groupCode={group} code={tierMaxCode} /> : null
  return (
    <span>
      {t("tier")}{" "}
      {min && max ? (
        <>
          {min} ~ {max}
        </>
      ) : min ? (
        t.rich("tierAtLeast", { tier: () => min })
      ) : (
        t.rich("tierAtMost", { tier: () => max })
      )}
    </span>
  )
}

// 빈 포지션: "미드 1 · 서포터 1"
export function OpenPositionsText({ gameCode, positions }: { gameCode: string; positions: OpenPosition[] }) {
  const t = useTranslations("party.card")
  const open = positions.filter((p) => p.remaining > 0)
  if (open.length === 0) return null
  return (
    <span>
      {t("openPositions")}{" "}
      {open.map((p, i) => (
        <span key={p.positionCode}>
          {i > 0 && " · "}
          <CodeName groupCode={positionGroupOf(gameCode)} code={p.positionCode} /> {p.remaining}
        </span>
      ))}
    </span>
  )
}

// 모집 페이지 목록 줄. 누르면 파티 화면이 열린다 (spec.md 화면 "모집 페이지". moa 020: 표처럼 칸을 맞춘 한 줄)
//   xl(1280px) 이상: 게임·모드 | 제목 | 조건(빈 포지션·티어) | 방식 | 인원 | 방장 칸을 PartyRowHeader와 같은 틀로 맞춘다
//   그보다 좁으면 네 줄(게임·방식 / 제목 / 자리 / 조건·방장). 긴 글은 말줄임으로 자른다
//   같은 요소를 xl에서 contents로 풀고 order로 칸 순서를 정한다(마크업 한 벌)
export const PARTY_ROW_GRID =
  "xl:grid xl:grid-cols-[9rem_minmax(0,1fr)_minmax(0,10rem)_3.5rem_13.5rem_6rem] xl:items-center xl:gap-4"

export function PartyRowHeader() {
  const t = useTranslations("party.recruit.columns")
  return (
    <div
      aria-hidden
      className={`hidden border-b px-4 py-2 text-xs font-medium text-muted-foreground ${PARTY_ROW_GRID}`}
    >
      <span>{t("game")}</span>
      <span>{t("title")}</span>
      <span>{t("condition")}</span>
      <span>{t("policy")}</span>
      <span>{t("members")}</span>
      <span>{t("host")}</span>
    </div>
  )
}

// 목록 응답에는 누가 어느 포지션인지가 없다. 찬 자리는 사람 아이콘, 빈 자리는 빈 포지션의 첫 글자로 그린다
//   포지션을 쓰지 않는 파티(또는 빈 포지션 합이 남은 자리보다 적을 때)의 나머지 빈 자리는 글자 없이 둔다
function PartySeats({ party, className }: { party: PartySummary; className?: string }) {
  const codes = useCodes(positionGroupOf(party.gameCode), { includeDisabled: true }).data
  const left = Math.max(party.capacity - party.memberCount, 0)
  const open: SeatLabel[] = party.openPositions
    .flatMap((p) => {
      const name = codes?.find((c) => c.code === p.positionCode)?.name
      return Array<SeatLabel>(p.remaining).fill(name ? ([...name][0] ?? null) : null)
    })
    .slice(0, left)
  while (open.length < left) open.push(null)
  return <Seats filled={Array<SeatLabel>(party.memberCount).fill(null)} open={open} className={className} />
}

export function PartyRow({ party }: { party: PartySummary }) {
  const t = useTranslations("party.card")
  const hasPositions = party.openPositions.some((p) => p.remaining > 0)
  const hasTier = Boolean(party.tierMinCode || party.tierMaxCode)
  return (
    <Link
      href={`/parties/${party.id}`}
      className={`flex flex-col gap-1.5 px-4 py-3.5 outline-none hover:bg-muted/50 focus-visible:ring-3 focus-visible:ring-ring/50 focus-visible:ring-inset ${PARTY_ROW_GRID}`}
    >
      <div className="flex min-w-0 items-center gap-2 xl:contents">
        <span className="min-w-0 flex-1 truncate text-xs text-muted-foreground xl:order-1 xl:text-sm">
          <GameModeText gameCode={party.gameCode} modeCode={party.modeCode} />
        </span>
        <span className="shrink-0 xl:order-4">
          <JoinPolicyBadge policy={party.joinPolicy} />
        </span>
      </div>
      <span className="truncate font-medium xl:order-2">{party.title}</span>
      <PartySeats party={party} className="xl:order-5" />
      <div className="flex min-w-0 items-center gap-3 text-xs text-muted-foreground xl:contents xl:text-sm">
        <span className="min-w-0 flex-1 truncate xl:order-3">
          {hasPositions && <OpenPositionsText gameCode={party.gameCode} positions={party.openPositions} />}
          {hasPositions && hasTier && " · "}
          <TierRangeText gameCode={party.gameCode} tierMinCode={party.tierMinCode} tierMaxCode={party.tierMaxCode} />
        </span>
        <span className="flex min-w-0 shrink-0 items-center gap-1 xl:order-6">
          <Crown className="size-4 shrink-0" aria-hidden />
          <span className="sr-only">{t("host")}</span>
          <span className="truncate">{party.host.displayName}</span>
        </span>
      </div>
    </Link>
  )
}
