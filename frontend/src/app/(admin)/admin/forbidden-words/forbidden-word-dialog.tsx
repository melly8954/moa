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
import { Input } from "@/components/ui/input"
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select"
import { useErrorMessages } from "@/lib/error-messages"
import { isNumberOnlyKeyword } from "@/lib/forbidden-word"
import type { ForbiddenWord, ForbiddenWordAction, ForbiddenWordType } from "@/types/forbidden-word"

// 금칙어 추가·수정 창 (moa, specs/025-forbidden-words contracts/screens.md "추가·수정 창")
//   예약어를 고르면 처리 방식은 막기로 고정·꺼짐, 예외 단어면 처리 방식 칸이 숨는다 (US5-AC6)
//   409 B901이면 키워드 칸 아래 "이미 있는 키워드예요" (US5-AC5). 숫자만 있으면 안내만 하고 막지 않는다 (US5-AC8)
export const TYPES: ForbiddenWordType[] = ["PROFANITY", "RESERVED", "EXCEPTION"]
export const ACTIONS: ForbiddenWordAction[] = ["BLOCK", "MASK"]
export const KEYWORD_MAX = 30

// 종류에 맞춘 처리 방식: 예약어는 막기, 예외 단어는 없음
export function actionFor(type: ForbiddenWordType, action: ForbiddenWordAction): ForbiddenWordAction | null {
  if (type === "RESERVED") return "BLOCK"
  if (type === "EXCEPTION") return null
  return action
}

// 종류·처리 방식 고르기 (추가·수정 창과 일괄 등록 창이 함께 쓴다)
export function TypeActionFields({
  idPrefix,
  type,
  action,
  onTypeChange,
  onActionChange,
}: {
  idPrefix: string
  type: ForbiddenWordType
  action: ForbiddenWordAction
  onTypeChange: (type: ForbiddenWordType) => void
  onActionChange: (action: ForbiddenWordAction) => void
}) {
  const t = useTranslations("forbiddenWord")
  return (
    <>
      <Field>
        <FieldLabel htmlFor={`${idPrefix}-type`}>{t("admin.type")}</FieldLabel>
        <NativeSelect
          id={`${idPrefix}-type`}
          value={type}
          onChange={(e) => onTypeChange(e.target.value as ForbiddenWordType)}
        >
          {TYPES.map((value) => (
            <NativeSelectOption key={value} value={value}>
              {t(`types.${value}`)}
            </NativeSelectOption>
          ))}
        </NativeSelect>
      </Field>
      {type !== "EXCEPTION" && (
        <Field>
          <FieldLabel htmlFor={`${idPrefix}-action`}>{t("admin.action")}</FieldLabel>
          <NativeSelect
            id={`${idPrefix}-action`}
            value={type === "RESERVED" ? "BLOCK" : action}
            disabled={type === "RESERVED"}
            aria-describedby={type === "RESERVED" ? `${idPrefix}-action-hint` : undefined}
            onChange={(e) => onActionChange(e.target.value as ForbiddenWordAction)}
          >
            {ACTIONS.map((value) => (
              <NativeSelectOption key={value} value={value}>
                {t(`actions.${value}`)}
              </NativeSelectOption>
            ))}
          </NativeSelect>
          {type === "RESERVED" && (
            <FieldDescription id={`${idPrefix}-action-hint`}>{t("admin.reservedActionHint")}</FieldDescription>
          )}
        </Field>
      )}
    </>
  )
}

export function ForbiddenWordDialog({
  word,
  open,
  onOpenChange,
  onSaved,
}: {
  word?: ForbiddenWord
  open: boolean
  onOpenChange: (open: boolean) => void
  onSaved: () => Promise<unknown>
}) {
  const t = useTranslations("forbiddenWord")
  const { describeError } = useErrorMessages()
  const editing = !!word
  const [keyword, setKeyword] = useState(word?.keyword ?? "")
  const [type, setType] = useState<ForbiddenWordType>(word?.type ?? "PROFANITY")
  const [action, setAction] = useState<ForbiddenWordAction>(word?.action ?? "BLOCK")
  const [keywordError, setKeywordError] = useState<string>()
  const [formError, setFormError] = useState<string>()

  const save = useMutation({
    mutationFn: () => {
      const data = { keyword: keyword.trim(), type, action: actionFor(type, action) }
      return editing ? api.v1.forbiddenWordAdmin.modify(word.id, data) : api.v1.forbiddenWordAdmin.create(data)
    },
    onSuccess: async () => {
      await onSaved()
      toast.success(t(editing ? "admin.modified" : "admin.created"))
      onOpenChange(false)
    },
    onError: (error) => {
      const apiError = toApiError(error)
      if (apiError.code === "B901") {
        setKeywordError(t("duplicate"))
        return
      }
      const field = apiError.fieldErrors.find((e) => e.field === "keyword")
      if (field) {
        setKeywordError(field.message)
        return
      }
      setFormError(apiError.fieldErrors[0]?.message ?? describeError(apiError).message)
    },
  })

  const submit = (e: React.FormEvent) => {
    e.preventDefault()
    setFormError(undefined)
    const trimmed = keyword.trim()
    if (trimmed === "") return setKeywordError(t("admin.keywordRequired"))
    if ([...trimmed].length > KEYWORD_MAX) return setKeywordError(t("admin.keywordMax"))
    setKeywordError(undefined)
    save.mutate()
  }

  const numberOnly = isNumberOnlyKeyword(keyword)
  const describedBy = [keywordError ? "fw-keyword-error" : "fw-keyword-hint", numberOnly ? "fw-keyword-number" : ""]
    .filter(Boolean)
    .join(" ")

  return (
    <Dialog open={open} onOpenChange={(next) => !save.isPending && onOpenChange(next)}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{t(editing ? "admin.editTitle" : "admin.createTitle")}</DialogTitle>
          <DialogDescription>{t("admin.dialogDescription")}</DialogDescription>
        </DialogHeader>
        <form id="forbidden-word-form" noValidate onSubmit={submit}>
          <FieldGroup>
            {formError && (
              <Alert variant="destructive">
                <AlertDescription>{formError}</AlertDescription>
              </Alert>
            )}
            <Field data-invalid={!!keywordError}>
              <FieldLabel htmlFor="fw-keyword">{t("admin.keyword")}</FieldLabel>
              <Input
                id="fw-keyword"
                value={keyword}
                maxLength={KEYWORD_MAX * 2}
                aria-invalid={!!keywordError}
                aria-describedby={describedBy}
                onChange={(e) => {
                  setKeyword(e.target.value)
                  setKeywordError(undefined)
                }}
              />
              {keywordError ? (
                <FieldError id="fw-keyword-error" errors={[{ message: keywordError }]} />
              ) : (
                <FieldDescription id="fw-keyword-hint">{t("admin.keywordHint")}</FieldDescription>
              )}
              {numberOnly && <FieldDescription id="fw-keyword-number">{t("numberOnlyHint")}</FieldDescription>}
            </Field>
            <TypeActionFields
              idPrefix="fw"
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
          <Button type="submit" form="forbidden-word-form" disabled={save.isPending}>
            {t(editing ? "admin.save" : "admin.register")}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
