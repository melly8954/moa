"use client"

import { useQuery, useQueryClient } from "@tanstack/react-query"
import { Ban } from "lucide-react"
import { useTranslations } from "next-intl"
import { useEffect, useState } from "react"
import { api } from "@/api"
import { toApiError } from "@/api/error"
import { Button } from "@/components/ui/button"
import { formatDateTime } from "@/lib/format"
import { useMe } from "@/lib/me"
import { useAuthStore } from "@/stores/auth"

// moa 021: 읽기 전용 정지 띠 (specs/021-member-suspension FR-010, contracts/screens.md, P9)
//   사용자 셸 본문 맨 위 한 곳(UserShell). 문서 흐름 안이라 본문을 가리지 않는다
//   접속 차단 정지는 로그인할 수 없어 여기 오지 않는다. 관리자 계정은 정지되지 않아 부르지 않는다
//   어느 화면에서든 쓰기가 A406이면 띠를 다시 읽는다 (화면을 연 사이 정지된 경우)
export const SUSPENSION_QUERY_KEY = ["users", "me", "suspension"] as const
const READ_ONLY_CODE = "A406"

// 내 정지. 정지 중이 아니면 null. 설정 화면(탈퇴·소셜 연결)도 함께 쓴다
export function useSuspension() {
  const signedIn = useAuthStore((s) => s.status === "signedIn")
  const member = useMe().data?.role === "USER"
  return useQuery({
    queryKey: SUSPENSION_QUERY_KEY,
    queryFn: () => api.v1.suspension.mine(),
    enabled: signedIn && member,
  })
}

// A406을 받으면 띠를 다시 읽는다 (mutation으로 보낸 쓰기)
function useRefetchOnReadOnly() {
  const queryClient = useQueryClient()
  useEffect(
    () =>
      queryClient.getMutationCache().subscribe((event) => {
        if (event.type !== "updated" || event.action.type !== "error") return
        if (toApiError(event.action.error).code === READ_ONLY_CODE)
          void queryClient.invalidateQueries({ queryKey: SUSPENSION_QUERY_KEY })
      }),
    [queryClient],
  )
}

export function SuspensionBanner() {
  const t = useTranslations("suspension.banner")
  const suspension = useSuspension().data
  const [open, setOpen] = useState(false)
  useRefetchOnReadOnly()
  if (!suspension) return null
  return (
    <div
      role="status"
      className="mb-4 flex flex-col gap-2 rounded-lg border border-destructive/40 bg-destructive/10 px-4 py-3 text-sm"
    >
      <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
        <Ban aria-hidden className="size-4 shrink-0 text-destructive-strong" />
        <span className="min-w-0 flex-1 break-keep">
          {suspension.endsAt ? t("until", { time: formatDateTime(suspension.endsAt) }) : t("permanent")}
        </span>
        <Button
          size="sm"
          variant="ghost"
          aria-expanded={open}
          aria-controls="suspension-banner-details"
          onClick={() => setOpen((value) => !value)}
        >
          {open ? t("hideDetails") : t("details")}
        </Button>
      </div>
      {open && (
        <div id="suspension-banner-details" className="flex flex-col gap-1 [overflow-wrap:anywhere] break-keep">
          <p className="whitespace-pre-wrap">{t("reason", { reason: suspension.reason })}</p>
          {suspension.supportEmail && <p>{t("contact", { email: suspension.supportEmail })}</p>}
        </div>
      )}
    </div>
  )
}
