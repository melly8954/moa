"use client"

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { useTranslations } from "next-intl"
import { toast } from "sonner"
import { api } from "@/api"
import { toApiError } from "@/api/error"
import { confirm } from "@/components/kit/confirm-dialog"
import { StatusText } from "@/components/kit/status-text"
import { Button } from "@/components/ui/button"
import { formatDateTime } from "@/lib/format"
import { useUserErrorText } from "./user-dialogs"

// moa 019 US7: 사용자 드로어 "계정 상태" 구역의 로그인 실패 잠금 (specs/019-basic-signup FR-026, contracts/screens.md "관리 화면")
//   잠겼을 때만 줄을 그린다. 시각은 관리 화면의 다른 시각처럼 formatDateTime(날짜 포함)
//   최고 관리자 계정은 줄만 보이고 단추가 없다(서버도 B001). 다룰 수 없는 계정은 다른 단추처럼 끈다
//   B509(이미 풀림)면 "이미 풀렸어요" 안내 뒤 다시 읽는다
export function UserLoginFailure({
  userId,
  loginId,
  superAdmin,
  disabled,
}: {
  userId: number
  loginId: string
  superAdmin: boolean
  disabled: boolean
}) {
  const t = useTranslations("userAdmin.loginFailure")
  const errorText = useUserErrorText()
  const queryClient = useQueryClient()
  const queryKey = ["admin", "users", userId, "login-failure"]
  const status = useQuery({ queryKey, queryFn: () => api.v1.userAdmin.loginFailure(userId) })
  const lockedUntil = status.data?.lockedUntil

  const release = useMutation({
    mutationFn: () => api.v1.userAdmin.releaseLoginFailure(userId),
    onSuccess: () => toast.success(t("released")),
    onError: (error) => {
      if (toApiError(error).code === "B509") toast.info(t("alreadyReleased"))
      else toast.error(errorText(error))
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey }),
  })

  if (!lockedUntil) return null

  const askRelease = async () => {
    const ok = await confirm({
      title: t("releaseTitle", { loginId }),
      description: t("releaseDescription"),
      confirmLabel: t("release"),
    })
    if (ok) release.mutate()
  }

  return (
    <div className="flex items-center justify-between gap-4">
      <div className="flex min-w-0 flex-col gap-0.5">
        <span className="text-sm">{t("label")}</span>
        <StatusText tone="negative">{t("lockedUntil", { time: formatDateTime(lockedUntil) })}</StatusText>
      </div>
      {!superAdmin && (
        <Button size="sm" variant="outline" disabled={disabled || release.isPending} onClick={askRelease}>
          {t("release")}
        </Button>
      )}
    </div>
  )
}
