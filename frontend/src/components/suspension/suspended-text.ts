"use client"

import { useTranslations } from "next-intl"
import { formatDateTime } from "@/lib/format"

// moa 021: 접속 차단 정지 안내 한 줄 (specs/021-member-suspension contracts/screens.md "접속 차단 안내", P5)
//   랜딩 로그인 폼(A405), 소셜 콜백(oauthError=suspended), 연동·복구 화면이 함께 쓴다
//   until이 없으면 영구, 운영 이메일이 없으면 문의 줄을 뺀다
export function useSuspendedText() {
  const t = useTranslations("suspension.blocked")
  return (until?: string | null, supportEmail?: string | null) => {
    const base = until ? t("until", { time: formatDateTime(until) }) : t("permanent")
    return supportEmail ? `${base} ${t("contact", { email: supportEmail })}` : base
  }
}

// 오류 응답 details(A405: until·supportEmail)에서 값을 꺼낸다
export function suspendedDetails(details: Record<string, unknown>) {
  const until = typeof details.until === "string" ? details.until : null
  const supportEmail = typeof details.supportEmail === "string" ? details.supportEmail : null
  return { until, supportEmail }
}
