"use client"

import { useTranslations } from "next-intl"
import { StatusText } from "@/components/kit/status-text"
import type { SuspensionRef } from "@/types/suspension"

// moa 021: 사용자 관리 목록 상태 칸의 정지 표시 (specs/021-member-suspension contracts/screens.md "목록"). 지금 정지일 때만
export function SuspensionStatus({ suspension }: { suspension?: SuspensionRef | null }) {
  const t = useTranslations("userAdmin.suspension")
  if (!suspension) return null
  return <StatusText tone="negative">{t(`status.${suspension.type}`)}</StatusText>
}

// 영구 정지인가 (삭제를 막는다, spec D4)
export function isPermanentlySuspended(suspension?: SuspensionRef | null) {
  return !!suspension && !suspension.endsAt
}
