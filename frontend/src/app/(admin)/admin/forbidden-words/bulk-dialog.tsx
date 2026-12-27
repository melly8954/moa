"use client"

import { useMutation } from "@tanstack/react-query"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { toast } from "sonner"
import { api } from "@/api"
import { toApiError } from "@/api/error"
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
import { Field, FieldDescription, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field"
import { Textarea } from "@/components/ui/textarea"
import { useErrorMessages } from "@/lib/error-messages"
import { isNumberOnlyKeyword } from "@/lib/forbidden-word"
import type { ForbiddenWordAction, ForbiddenWordType } from "@/types/forbidden-word"
import { actionFor, TypeActionFields } from "./forbidden-word-dialog"

// 금칙어 일괄 등록 창 (moa, specs/025-forbidden-words US6, contracts/screens.md "일괄 등록 창")
//   한 줄에 하나, 빈 줄은 세지 않는다. 500줄을 넘으면 보내지 않고 칸 아래 안내 (서버도 V001 칸 text)
//   끝나면 "N개 등록, M개 이미 있음" 알림과 목록 새로 읽기 (US6-AC1)
export const BULK_MAX_LINES = 500

export function countLines(text: string): number {
  return text.split(/\r?\n/).filter((line) => line.trim() !== "").length
}

export function BulkDialog({
  open,
  onOpenChange,
  onSaved,
}: {
  open: boolean
  onOpenChange: (open: boolean) => void
  onSaved: () => Promise<unknown>
}) {
  const t = useTranslations("forbiddenWord")
  const { describeError } = useErrorMessages()
  const [text, setText] = useState("")
  const [type, setType] = useState<ForbiddenWordType>("PROFANITY")
  const [action, setAction] = useState<ForbiddenWordAction>("BLOCK")
  const [textError, setTextError] = useState<string>()
  const [formError, setFormError] = useState<string>()
  const lines = countLines(text)
  const overLimit = lines > BULK_MAX_LINES
  const numberOnly = text.split(/\r?\n/).some(isNumberOnlyKeyword)

  const save = useMutation({
    mutationFn: () => api.v1.forbiddenWordAdmin.bulkCreate({ text, type, action: actionFor(type, action) }),
    onSuccess: async (result) => {
      await onSaved()
      toast.success(t("bulkResult", { created: result.createdCount, skipped: result.skippedCount }))
      onOpenChange(false)
    },
    onError: (error) => {
      const apiError = toApiError(error)
      const field = apiError.fieldErrors.find((e) => e.field === "text")
      if (field) setTextError(field.message)
      else setFormError(apiError.fieldErrors[0]?.message ?? describeError(apiError).message)
    },
  })

  const submit = (e: React.FormEvent) => {
    e.preventDefault()
    setFormError(undefined)
    if (lines === 0) return setTextError(t("admin.bulkRequired"))
    if (overLimit) return
    setTextError(undefined)
    save.mutate()
  }

  const error = overLimit ? t("bulkLimit") : textError
  const describedBy = [error ? "fw-bulk-error" : "fw-bulk-hint", numberOnly ? "fw-bulk-number" : ""]
    .filter(Boolean)
    .join(" ")

  return (
    <Dialog open={open} onOpenChange={(next) => !save.isPending && onOpenChange(next)}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{t("admin.bulkTitle")}</DialogTitle>
          <DialogDescription>{t("admin.bulkDescription")}</DialogDescription>
        </DialogHeader>
        <form id="forbidden-word-bulk-form" noValidate onSubmit={submit}>
          <FieldGroup>
            {formError && (
              <Alert variant="destructive">
                <AlertDescription>{formError}</AlertDescription>
              </Alert>
            )}
            <Field data-invalid={!!error}>
              <FieldLabel htmlFor="fw-bulk-text">{t("admin.bulkText")}</FieldLabel>
              <Textarea
                id="fw-bulk-text"
                rows={8}
                value={text}
                aria-invalid={!!error}
                aria-describedby={describedBy}
                onChange={(e) => {
                  setText(e.target.value)
                  setTextError(undefined)
                }}
              />
              {error ? (
                <FieldError id="fw-bulk-error" errors={[{ message: error }]} />
              ) : (
                <FieldDescription id="fw-bulk-hint">{t("admin.bulkHint", { count: lines })}</FieldDescription>
              )}
              {numberOnly && <FieldDescription id="fw-bulk-number">{t("numberOnlyHint")}</FieldDescription>}
            </Field>
            <TypeActionFields
              idPrefix="fw-bulk"
              type={type}
              action={action}
              onTypeChange={setType}
              onActionChange={setAction}
            />
          </FieldGroup>
        </form>
        <DialogFooter>
          <Button type="button" variant="outline" onClick={() => onOpenChange(false)} disabled={save.isPending}>
            {t("admin.cancel")}
          </Button>
          <Button type="submit" form="forbidden-word-bulk-form" disabled={save.isPending || overLimit}>
            {t("admin.register")}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
