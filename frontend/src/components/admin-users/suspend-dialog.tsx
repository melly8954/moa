"use client"

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { toast } from "sonner"
import { api } from "@/api"
import { SegmentedButtons } from "@/components/kit/segmented-buttons"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { Field, FieldDescription, FieldError, FieldLabel } from "@/components/ui/field"
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select"
import { Textarea } from "@/components/ui/textarea"
import { useErrorMessages } from "@/lib/error-messages"
import { SUSPENSION_PERIODS, SUSPENSION_TYPES, type SuspensionPeriod, type SuspensionType } from "@/types/suspension"

// moa 021: 정지 창 (specs/021-member-suspension contracts/screens.md "정지 창"). 정지 중이면 바꾸기
//   종류(나눔 단추, 한 줄 설명), 기간(1·3·7·30일·영구), 사유(2~200자). 세 값이 맞기 전에는 "정지"가 꺼진다
//   보낼 주소 미리 보기는 하나 조회의 noticeChannel (주소 원문은 없다). 접속 차단이면 바로 로그아웃 안내
//   열 때마다 부르는 쪽이 key로 새로 그려 입력을 비운다
const REASON_MIN = 2
const REASON_MAX = 200

export function SuspendDialog({
  open,
  userId,
  loginId,
  replacing,
  onClose,
}: {
  open: boolean
  userId: number
  loginId: string
  replacing: boolean
  onClose: () => void
}) {
  const t = useTranslations("userAdmin.suspension")
  const tUser = useTranslations("userAdmin")
  const { describeError } = useErrorMessages()
  const queryClient = useQueryClient()
  const [type, setType] = useState<SuspensionType>()
  const [period, setPeriod] = useState<SuspensionPeriod | "">("")
  const [reason, setReason] = useState("")
  const [touched, setTouched] = useState(false)
  const [formError, setFormError] = useState<string>()
  const length = reason.trim().length
  const reasonValid = length >= REASON_MIN && length <= REASON_MAX
  const showReasonError = touched && !reasonValid
  const detail = useQuery({
    queryKey: ["admin", "users", userId],
    queryFn: () => api.v1.userAdmin.get(userId),
    enabled: open,
  })
  const channel = detail.data?.noticeChannel

  const suspend = useMutation({
    mutationFn: () => {
      if (!type || !period) throw new Error("invalid")
      return api.v1.adminSuspension.suspend(userId, { type, period, reason: reason.trim() })
    },
    onSuccess: () => {
      toast.success(replacing ? t("changed") : t("suspended"))
      void queryClient.invalidateQueries({ queryKey: ["admin", "users"] })
      onClose()
    },
    onError: (error) => setFormError(describeError(error).message),
  })

  return (
    <Dialog open={open} onOpenChange={(next) => !next && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle className="[overflow-wrap:anywhere] break-keep">
            {t(replacing ? "changeTitle" : "dialogTitle", { loginId })}
          </DialogTitle>
          {replacing && <DialogDescription className="break-keep">{t("changeDescription")}</DialogDescription>}
        </DialogHeader>
        {formError && (
          <Alert variant="destructive">
            <AlertDescription className="break-keep">{formError}</AlertDescription>
          </Alert>
        )}
        <Field>
          <FieldLabel id="suspend-type-label">{t("type")}</FieldLabel>
          <SegmentedButtons
            aria-labelledby="suspend-type-label"
            items={SUSPENSION_TYPES.map((value) => ({ value, label: t(`types.${value}`) }))}
            value={type}
            onChange={setType}
          />
          {type && <FieldDescription className="break-keep">{t(`typeHints.${type}`)}</FieldDescription>}
        </Field>
        <Field>
          <FieldLabel htmlFor="suspend-period">{t("period")}</FieldLabel>
          <NativeSelect
            id="suspend-period"
            value={period}
            onChange={(event) => setPeriod(event.target.value as SuspensionPeriod | "")}
          >
            <NativeSelectOption value="" disabled>
              {t("period")}
            </NativeSelectOption>
            {SUSPENSION_PERIODS.map((value) => (
              <NativeSelectOption key={value} value={value}>
                {t(`periods.${value}`)}
              </NativeSelectOption>
            ))}
          </NativeSelect>
        </Field>
        <Field data-invalid={showReasonError}>
          <FieldLabel htmlFor="suspend-reason">{t("reason")}</FieldLabel>
          <Textarea
            id="suspend-reason"
            value={reason}
            maxLength={REASON_MAX}
            rows={3}
            aria-invalid={showReasonError}
            aria-describedby={showReasonError ? "suspend-reason-help suspend-reason-error" : "suspend-reason-help"}
            onChange={(event) => setReason(event.target.value)}
            onBlur={() => setTouched(true)}
          />
          <FieldDescription id="suspend-reason-help">{t("reasonHelp", { count: length })}</FieldDescription>
          {showReasonError && <FieldError id="suspend-reason-error">{t("reasonRule")}</FieldError>}
        </Field>
        {(channel || type === "ACCESS_BLOCKED") && (
          <Alert>
            <AlertDescription className="flex flex-col gap-1 break-keep">
              {channel && <span>{channel === "NONE" ? t("noticeNone") : t("noticeMail")}</span>}
              {type === "ACCESS_BLOCKED" && <span>{t("logoutNotice")}</span>}
            </AlertDescription>
          </Alert>
        )}
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>
            {tUser("cancel")}
          </Button>
          <Button
            variant="destructive"
            disabled={!type || !period || !reasonValid || suspend.isPending}
            onClick={() => {
              setFormError(undefined)
              suspend.mutate()
            }}
          >
            {t("suspend")}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
