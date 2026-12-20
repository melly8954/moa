"use client"

import { cn } from "@/lib/utils"

// 한 번 눌러 고르는 단추 묶음 (moa: specs/020-ui-foundation design-system.md 7장 "고르기", 2026-12-06 사용자 결정)
//   선택지가 정해진 고르기는 드롭다운(눌러 열고 한 번 더 고르기) 대신 이 단추를 쓴다. 선택지가 많으면 다음 줄로 넘어간다
//   이름은 칸 이름 요소의 id로 잇는다: <FieldLabel id={`${id}-label`}> + <ChoiceButtons id={id}>
//   고른 단추는 aria-pressed. 다시 눌러도 그대로다(비우려면 "선택 안 함" 같은 빈 값 선택지를 둔다)
//   오류는 aria-describedby로 오류 글을 잇고 테두리로 보인다(묶음(role=group)에는 aria-invalid를 쓸 수 없다)
export type Choice<V extends string = string> = { value: V; label: string; disabled?: boolean }

export function ChoiceButtons<V extends string>({
  id,
  items,
  value,
  onChange,
  onBlur,
  disabled,
  className,
  "aria-label": ariaLabel,
  "aria-labelledby": ariaLabelledBy,
  "aria-invalid": ariaInvalid,
  "aria-describedby": ariaDescribedBy,
}: {
  id?: string
  items: readonly Choice<V>[]
  value: V | undefined
  onChange: (value: V) => void
  onBlur?: () => void
  disabled?: boolean
  className?: string
  "aria-label"?: string
  "aria-labelledby"?: string
  "aria-invalid"?: boolean
  "aria-describedby"?: string
}) {
  return (
    <div
      id={id}
      role="group"
      aria-label={ariaLabel}
      aria-labelledby={ariaLabel ? undefined : (ariaLabelledBy ?? (id ? `${id}-label` : undefined))}
      aria-describedby={ariaDescribedBy}
      data-invalid={ariaInvalid || undefined}
      onBlur={onBlur}
      className={cn("flex flex-wrap gap-2", className)}
    >
      {items.map((item) => {
        const pressed = item.value === value
        return (
          <button
            key={item.value || "none"}
            type="button"
            aria-pressed={pressed}
            disabled={disabled || item.disabled}
            onClick={() => onChange(item.value)}
            className={cn(
              "h-9 rounded-full border border-input bg-card px-4 text-sm whitespace-nowrap text-muted-foreground transition-colors outline-none",
              "hover:bg-muted hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/50 disabled:pointer-events-none disabled:opacity-50",
              ariaInvalid && !pressed && "border-destructive",
              pressed &&
                "border-primary bg-primary font-medium text-primary-foreground hover:bg-primary hover:text-primary-foreground",
            )}
          >
            {item.label}
          </button>
        )
      })}
    </div>
  )
}
