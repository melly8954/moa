"use client"

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { toast } from "sonner"
import { api } from "@/api"
import { confirm } from "@/components/kit/confirm-dialog"
import { Button } from "@/components/ui/button"
import { useErrorMessages } from "@/lib/error-messages"
import { formatDateTime } from "@/lib/format"
import type { SuspensionRef } from "@/types/suspension"
import { SuspendDialog } from "./suspend-dialog"
import { SuspensionHistory } from "./suspension-history"

// moa 021: 사용자 드로어 "계정 상태" 구역의 정지 (specs/021-member-suspension contracts/screens.md "드로어", US1)
//   회원(USER)에게만 그린다(부르는 쪽이 고른다). 정지 중이 아니면 "정지", 정지 중이면 종류·끝·사유와 "정지 바꾸기"·"정지 해제"
export function SuspensionSection({
  userId,
  loginId,
  suspension,
}: {
  userId: number
  loginId: string
  suspension?: SuspensionRef | null
}) {
  const t = useTranslations("userAdmin.suspension")
  const { describeError } = useErrorMessages()
  const queryClient = useQueryClient()
  const [dialogKey, setDialogKey] = useState(0)
  const [dialogOpen, setDialogOpen] = useState(false)
  const current = useQuery({
    queryKey: ["admin", "users", userId, "suspension"],
    queryFn: () => api.v1.adminSuspension.current(userId),
    enabled: !!suspension,
  })
  const detail = suspension ? current.data : undefined

  const release = useMutation({
    mutationFn: () => api.v1.adminSuspension.release(userId),
    onSuccess: () => {
      toast.success(t("released"))
      void queryClient.invalidateQueries({ queryKey: ["admin", "users"] })
    },
    onError: (error) => toast.error(describeError(error).message),
  })

  const openDialog = () => {
    setDialogKey((key) => key + 1)
    setDialogOpen(true)
  }

  const askRelease = async () => {
    const ok = await confirm({
      title: t("releaseTitle", { loginId }),
      description: t("releaseDescription"),
      confirmLabel: t("release"),
    })
    if (ok) release.mutate()
  }

  return (
    <div className="flex flex-col gap-2">
      <div className="flex items-center justify-between gap-4">
        <div className="flex min-w-0 flex-col gap-0.5">
          <span className="text-sm">{t("section")}</span>
          {!suspension && <span className="text-xs text-muted-foreground">{t("hint")}</span>}
        </div>
        {!suspension && (
          <Button size="sm" variant="outline" onClick={openDialog}>
            {t("suspend")}
          </Button>
        )}
      </div>
      {suspension && (
        <>
          <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 text-xs">
            <dt className="text-muted-foreground">{t("type")}</dt>
            <dd>{t(`types.${suspension.type}`)}</dd>
            <dt className="text-muted-foreground">{t("endsAt")}</dt>
            <dd>{suspension.endsAt ? formatDateTime(suspension.endsAt) : t("permanent")}</dd>
            {detail && (
              <>
                <dt className="text-muted-foreground">{t("reason")}</dt>
                <dd className="[overflow-wrap:anywhere] break-keep whitespace-pre-wrap">{detail.reason}</dd>
              </>
            )}
          </dl>
          <div className="flex flex-wrap justify-end gap-2">
            <Button size="sm" variant="outline" onClick={openDialog}>
              {t("change")}
            </Button>
            <Button size="sm" variant="outline" disabled={release.isPending} onClick={() => void askRelease()}>
              {t("release")}
            </Button>
          </div>
        </>
      )}
      <SuspensionHistory userId={userId} />
      <SuspendDialog
        key={dialogKey}
        open={dialogOpen}
        userId={userId}
        loginId={loginId}
        replacing={!!suspension}
        onClose={() => setDialogOpen(false)}
      />
    </div>
  )
}
