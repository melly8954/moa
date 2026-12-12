"use client"

import { useTranslations } from "next-intl"
import { useState } from "react"
import { api } from "@/api"
import { toApiError } from "@/api/error"
import { Alert, AlertDescription } from "@/components/ui/alert"
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog"
import { Field, FieldDescription, FieldError, FieldLabel } from "@/components/ui/field"
import { Input } from "@/components/ui/input"
import { useErrorMessages } from "@/lib/error-messages"
import { withdrawnSignInPath } from "@/lib/next-path"
import { clearSessionHint } from "@/lib/session-hint"
import { unsubscribeBrowserOnly } from "@/lib/web-push"

// moa: 탈퇴 확인 창 (specs/018-member-withdrawal contracts/screens.md "탈퇴 확인 창", US1-AC2·AC3·AC9)
//   안내 세 가지, 지금 비밀번호(비밀번호가 있는 계정만), 확인 문구 "탈퇴하겠습니다". 둘 다 채워야 "탈퇴하기"가 켜진다
//   moa 020(2026-12-06 사용자 결정): 닉네임 입력 대신 지금 비밀번호와 확인 문구를 받는다. 비밀번호가 맞는지는 서버가 본다(V001, 칸 password)
//   취소·닫기는 탈퇴하지 않고 입력을 비운다
//   성공하면 서버가 리프레시 쿠키와 이 회원의 푸시 구독을 모두 지웠으므로, 브라우저 구독만 해제하고 로그인 화면으로 새로 연다.
//   새로 열면 메모리의 액세스 토큰과 캐시도 사라진다 (서버 API를 더 부르지 않는다. 부르면 A002로 막힌다)
//   확인 문구는 문구 파일 accountManagement.withdraw.phrase이고, 서버의 MemberWithdrawalService.CONFIRMATION과 같아야 한다

export function WithdrawDialog({
  open,
  onOpenChange,
  hasPassword,
}: {
  open: boolean
  onOpenChange: (open: boolean) => void
  hasPassword: boolean
}) {
  const t = useTranslations("accountManagement.withdraw")
  const { describeError } = useErrorMessages()
  const tSuspension = useTranslations("suspension")
  const phrase = t("phrase")
  const [password, setPassword] = useState("")
  const [confirmation, setConfirmation] = useState("")
  const [passwordError, setPasswordError] = useState(false)
  const [confirmationError, setConfirmationError] = useState(false)
  const [formError, setFormError] = useState<string>()
  const [submitting, setSubmitting] = useState(false)
  const confirmed = confirmation.trim() === phrase
  const ready = confirmed && (!hasPassword || password !== "")

  const changeOpen = (next: boolean) => {
    if (submitting) return
    if (!next) {
      setPassword("")
      setConfirmation("")
      setPasswordError(false)
      setConfirmationError(false)
      setFormError(undefined)
    }
    onOpenChange(next)
  }

  const submit = async () => {
    setSubmitting(true)
    setPasswordError(false)
    setConfirmationError(false)
    setFormError(undefined)
    try {
      const { purgeAt } = await api.v1.withdrawal.withdraw({
        password: hasPassword ? password : undefined,
        confirmation: confirmation.trim(),
      })
      await unsubscribeBrowserOnly()
      // 세션 표시도 지워 `/`가 홈이 아니라 랜딩(탈퇴 안내)을 그리게 한다 (020 research R3)
      clearSessionHint()
      window.location.replace(withdrawnSignInPath(purgeAt))
    } catch (error) {
      const apiError = toApiError(error)
      const fields = apiError.fieldErrors.map((fieldError) => fieldError.field)
      // moa 021: 창을 연 사이 영구 정지됐다 (specs/021-member-suspension P11)
      if (apiError.code === "A407") setFormError(tSuspension("withdrawBlocked"))
      else if (fields.includes("password") || fields.includes("confirmation")) {
        setPasswordError(fields.includes("password"))
        setConfirmationError(fields.includes("confirmation"))
      } else setFormError(describeError(apiError).message)
      setSubmitting(false)
    }
  }

  return (
    <AlertDialog open={open} onOpenChange={changeOpen}>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{t("title")}</AlertDialogTitle>
          <AlertDialogDescription render={<div />}>
            <ul className="list-disc space-y-1 pl-5 text-left">
              <li>{t("noticeRecover")}</li>
              <li>{t("noticePurge")}</li>
              <li>{t("noticeContent")}</li>
            </ul>
          </AlertDialogDescription>
        </AlertDialogHeader>
        {formError && (
          <Alert variant="destructive">
            <AlertDescription>{formError}</AlertDescription>
          </Alert>
        )}
        {hasPassword && (
          <Field data-invalid={passwordError}>
            <FieldLabel htmlFor="withdraw-password">{t("passwordLabel")}</FieldLabel>
            <Input
              id="withdraw-password"
              type="password"
              value={password}
              autoComplete="current-password"
              onChange={(event) => {
                setPassword(event.target.value)
                setPasswordError(false)
              }}
              aria-invalid={passwordError}
              aria-describedby={passwordError ? "withdraw-password-error" : undefined}
            />
            {passwordError && <FieldError id="withdraw-password-error" errors={[{ message: t("passwordMismatch") }]} />}
          </Field>
        )}
        <Field data-invalid={confirmationError}>
          <FieldLabel htmlFor="withdraw-confirmation">{t("confirmationLabel")}</FieldLabel>
          <Input
            id="withdraw-confirmation"
            value={confirmation}
            autoComplete="off"
            placeholder={phrase}
            onChange={(event) => {
              setConfirmation(event.target.value)
              setConfirmationError(false)
            }}
            aria-invalid={confirmationError}
            aria-describedby={confirmationError ? "withdraw-confirmation-error" : "withdraw-confirmation-help"}
          />
          <FieldDescription id="withdraw-confirmation-help">{t("confirmationHelp", { phrase })}</FieldDescription>
          {confirmationError && (
            <FieldError id="withdraw-confirmation-error" errors={[{ message: t("confirmationMismatch") }]} />
          )}
        </Field>
        <AlertDialogFooter>
          <AlertDialogCancel disabled={submitting}>{t("cancel")}</AlertDialogCancel>
          <AlertDialogAction variant="destructive" disabled={!ready || submitting} onClick={submit}>
            {t("confirm")}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
