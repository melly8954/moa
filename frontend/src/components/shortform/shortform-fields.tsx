"use client"

import { useTranslations } from "next-intl"
import { CodeSelect } from "@/components/code/code-select"
import { Field, FieldDescription, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field"
import { Textarea } from "@/components/ui/textarea"
import { useCodes } from "@/lib/codes"
import { SHORTFORM_DESCRIPTION_MAX } from "@/lib/shortform"

export type ShortformFieldValues = { gameCode: string; positionCode: string; description: string }
export type ShortformFieldErrors = Partial<Record<keyof ShortformFieldValues, string>>

// 숏폼 칸: 게임(필수) → 포지션(그 게임에 있으면), 설명(남은 글자 수) (specs/015-game-shortform 화면 "올리기 창")
//   올리기 창과 고치기 창이 같이 쓴다. 게임을 바꾸면 포지션은 비운다
export function ShortformFields({
  idPrefix,
  values,
  errors,
  onChange,
}: {
  idPrefix: string
  values: ShortformFieldValues
  errors: ShortformFieldErrors
  onChange: (values: ShortformFieldValues) => void
}) {
  const t = useTranslations("shortform.form")
  const positions = useCodes(`${values.gameCode}_POSITION`).data ?? []
  const hasPositions = !!values.gameCode && positions.length > 0
  const length = [...values.description].length
  return (
    <FieldGroup>
      <Field data-invalid={!!errors.gameCode}>
        <FieldLabel id={`${idPrefix}-game-label`} htmlFor={`${idPrefix}-game`}>
          {t("game")}
        </FieldLabel>
        <CodeSelect
          groupCode="GAME"
          id={`${idPrefix}-game`}
          value={values.gameCode}
          onChange={(gameCode) => onChange({ ...values, gameCode, positionCode: "" })}
          aria-invalid={!!errors.gameCode}
        />
        {errors.gameCode && <FieldError>{errors.gameCode}</FieldError>}
      </Field>
      {hasPositions && (
        <Field data-invalid={!!errors.positionCode}>
          <FieldLabel id={`${idPrefix}-position-label`} htmlFor={`${idPrefix}-position`}>
            {t("position")}
          </FieldLabel>
          <CodeSelect
            groupCode={`${values.gameCode}_POSITION`}
            id={`${idPrefix}-position`}
            value={values.positionCode}
            onChange={(positionCode) => onChange({ ...values, positionCode })}
            placeholder={t("noPosition")}
          />
          {errors.positionCode && <FieldError>{errors.positionCode}</FieldError>}
        </Field>
      )}
      <Field data-invalid={!!errors.description}>
        <FieldLabel htmlFor={`${idPrefix}-description`}>{t("description")}</FieldLabel>
        <Textarea
          id={`${idPrefix}-description`}
          value={values.description}
          rows={3}
          className="resize-none"
          placeholder={t("descriptionPlaceholder")}
          aria-invalid={!!errors.description}
          onChange={(e) => onChange({ ...values, description: e.target.value })}
        />
        <FieldDescription className="tabular-nums">
          {t("remaining", { count: Math.max(0, SHORTFORM_DESCRIPTION_MAX - length) })}
        </FieldDescription>
        {errors.description && <FieldError>{errors.description}</FieldError>}
      </Field>
    </FieldGroup>
  )
}

// 화면에서 먼저 보는 칸 규칙 (서버도 같은 규칙으로 본다)
export function checkShortformFields(
  values: ShortformFieldValues,
  t: (key: "gameRequired" | "descriptionTooLong") => string,
): ShortformFieldErrors {
  const errors: ShortformFieldErrors = {}
  if (!values.gameCode) errors.gameCode = t("gameRequired")
  if ([...values.description.trim()].length > SHORTFORM_DESCRIPTION_MAX) errors.description = t("descriptionTooLong")
  return errors
}
