"use client"

import { useTranslations } from "next-intl"
import { ChoiceFilter, SelectFilter } from "@/components/kit/search-panel"
import { ChoiceButtons } from "@/components/form/choice-buttons"
import { useCodes } from "@/lib/codes"

// 공통코드 고르기 (폼). 사용하는 코드만 고를 수 있다
//   <FieldLabel id="status-label">…</FieldLabel><CodeSelect groupCode="ORDER_STATUS" value={field.value} onChange={field.onChange} id="status" />
// moa 020: 드롭다운이 아니라 한 번 눌러 고르는 단추 묶음이다 (ChoiceButtons, 2026-12-06 사용자 결정)
//   placeholder를 주면 맨 앞에 빈 값 단추(예: "조건 없음", "모든 게임")를 둔다. 주지 않으면 빈 값 단추가 없다(꼭 골라야 하는 칸)
// 지금 값이 사용 안 함 코드면 그 코드도 목록에 남겨 둔다 (모르는 사이 값이 바뀌지 않게)
export function CodeSelect({
  groupCode,
  value,
  onChange,
  placeholder,
  ...props
}: {
  groupCode: string
  value: string
  onChange: (value: string) => void
  placeholder?: string
} & Omit<React.ComponentProps<typeof ChoiceButtons>, "value" | "onChange" | "items">) {
  const t = useTranslations("code")
  const all = useCodes(groupCode, { includeDisabled: true }).data ?? []
  const options = all.filter((c) => c.enabled || c.code === value)
  const items = [
    ...(placeholder === undefined ? [] : [{ value: "", label: placeholder }]),
    ...options.map((c) => ({ value: c.code, label: c.enabled ? c.name : t("disabledName", { name: c.name }) })),
  ]
  return <ChoiceButtons {...props} items={items} value={value} onChange={onChange} />
}

// 검색 영역 조건 (SearchPanel 안 SearchField에 둔다). 코드가 4개 이하면 누름 단추, 5개 이상이면 선택 상자
//   <SearchField label={t("status")}><CodeFilter name="status" groupCode="ORDER_STATUS" /></SearchField>
export function CodeFilter({ name, groupCode }: { name: string; groupCode: string }) {
  const codes = useCodes(groupCode).data ?? []
  const options = codes.map((c) => ({ value: c.code, label: c.name }))
  return options.length <= 4 ? (
    <ChoiceFilter name={name} options={options} />
  ) : (
    <SelectFilter name={name} options={options} />
  )
}

// 코드 → 이름 (표·상세). 사용 안 함 코드도 이름을 보인다. 모르는 코드면 코드 그대로
//   <CodeName groupCode="ORDER_STATUS" code={order.status} />
export function CodeName({ groupCode, code }: { groupCode: string; code: string | null | undefined }) {
  const codes = useCodes(groupCode, { includeDisabled: true }).data
  if (!code) return null
  return <>{codes?.find((c) => c.code === code)?.name ?? code}</>
}
