import { ChevronRight } from "lucide-react"
import Link from "next/link"
import { useId } from "react"
import { cn } from "@/lib/utils"

// 설정 화면의 칸과 줄 (moa: specs/020-ui-foundation FR-026, design-system.md 6.8~6.10절, 2026-12-06 사용자 결정)
//   칸: 제목(h2)과 테두리 목록. 옵션 줄(SettingsRow): 왼쪽에 이름과 설명, 오른쪽에 스위치·단추 같은 조작
//   좁은 화면에서 오른쪽 조작이 들어가지 않으면 아래 줄로 넘어간다
//   tone="danger": 되돌리기 어려운 동작(탈퇴)의 칸. 제목·테두리를 위험 색으로, 바탕을 옅게 칠한다 (2026-12-06 사용자 결정)
export function SettingsSection({
  id,
  title,
  description,
  tone,
  children,
}: {
  id: string
  title: string
  description?: string
  tone?: "danger"
  children: React.ReactNode
}) {
  const danger = tone === "danger"
  return (
    <section aria-labelledby={id} className="flex flex-col gap-3">
      <div className="flex flex-col gap-1">
        <h2 id={id} className={cn("text-title-sm font-bold", danger && "text-destructive-strong")}>
          {title}
        </h2>
        {description && <p className="text-sm text-muted-foreground">{description}</p>}
      </div>
      <ul
        className={cn(
          "flex flex-col divide-y rounded-lg border in-data-[ui=moa]:overflow-hidden in-data-[ui=moa]:rounded-xl",
          !danger && "in-data-[ui=moa]:bg-card",
          danger && "divide-destructive/30 border-destructive/50 bg-destructive/5",
        )}
      >
        {children}
      </ul>
    </section>
  )
}

export function SettingsRow({
  title,
  titleId,
  description,
  descriptionId,
  control,
  className,
}: {
  title: React.ReactNode
  titleId?: string
  description?: React.ReactNode
  descriptionId?: string
  control?: React.ReactNode
  className?: string
}) {
  return (
    <li className={cn("flex min-h-16 flex-wrap items-center justify-between gap-x-6 gap-y-3 px-4 py-3", className)}>
      <div className="flex min-w-0 flex-1 basis-48 flex-col gap-0.5">
        <span id={titleId} className="text-sm font-medium">
          {title}
        </span>
        {description && (
          <span id={descriptionId} className="text-sm [overflow-wrap:anywhere] break-keep text-muted-foreground">
            {description}
          </span>
        )}
      </div>
      {control && <div className="flex shrink-0 items-center gap-2">{control}</div>}
    </li>
  )
}

// 옵션이 아닌 줄(다른 화면으로 가기, 한 번 하는 동작)은 오른쪽 단추 없이 줄 전체를 누른다 (2026-12-06 사용자 결정)
//   링크 줄은 오른쪽에 가는 곳 표시(꺾쇠)만 두고, 동작 줄(로그아웃, 탈퇴하기)은 아무것도 두지 않는다
const PRESSABLE =
  "flex min-h-16 w-full items-center justify-between gap-6 px-4 py-3 text-left outline-none hover:bg-muted focus-visible:bg-muted focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-inset"

//   줄을 누르는 요소의 이름은 제목만이고, 설명은 aria-describedby로 잇는다
function useRowIds(description?: string) {
  const id = useId()
  return {
    titleId: `${id}-title`,
    descriptionId: description ? `${id}-description` : undefined,
  }
}

function RowText({
  title,
  description,
  destructive,
  danger,
  titleId,
  descriptionId,
}: {
  title: string
  description?: string
  destructive?: boolean
  danger?: boolean
  titleId: string
  descriptionId?: string
}) {
  return (
    <span className="flex min-w-0 flex-1 flex-col gap-0.5">
      <span
        id={titleId}
        className={cn(
          "text-sm font-medium",
          danger && "text-destructive-strong",
          destructive && "font-bold text-destructive-strong",
        )}
      >
        {title}
      </span>
      {description && (
        <span id={descriptionId} className="text-sm break-keep text-muted-foreground">
          {description}
        </span>
      )}
    </span>
  )
}

export function SettingsLinkRow({ href, title, description }: { href: string; title: string; description?: string }) {
  const ids = useRowIds(description)
  return (
    <li>
      <Link href={href} className={PRESSABLE} aria-labelledby={ids.titleId} aria-describedby={ids.descriptionId}>
        <RowText title={title} description={description} {...ids} />
        <ChevronRight aria-hidden className="size-4 shrink-0 text-muted-foreground" />
      </Link>
    </li>
  )
}

//   icon: 왼쪽에 두는 아이콘(20px). destructive: 되돌리기 어려운 동작(탈퇴, 굵은 빨간 글자)
//   danger: 글자만 빨간색(로그아웃, 2026-12-06 사용자 결정)
export function SettingsButtonRow({
  title,
  description,
  destructive,
  danger,
  icon: Icon,
  onClick,
}: {
  title: string
  description?: string
  destructive?: boolean
  danger?: boolean
  icon?: React.ComponentType<{ className?: string; "aria-hidden"?: boolean }>
  onClick: () => void
}) {
  const ids = useRowIds(description)
  return (
    <li>
      <button
        type="button"
        className={cn(
          PRESSABLE,
          "justify-start gap-3",
          destructive && "hover:bg-destructive/10 focus-visible:bg-destructive/10",
        )}
        onClick={onClick}
        aria-labelledby={ids.titleId}
        aria-describedby={ids.descriptionId}
      >
        {Icon && (
          <Icon
            aria-hidden
            className={cn("size-5 shrink-0", destructive ? "text-destructive-strong" : "text-foreground")}
          />
        )}
        <RowText title={title} description={description} destructive={destructive} danger={danger} {...ids} />
      </button>
    </li>
  )
}
