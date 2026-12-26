"use client"

import { zodResolver } from "@hookform/resolvers/zod"
import { useMutation, useQueryClient } from "@tanstack/react-query"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { Controller, useForm, useWatch } from "react-hook-form"
import { toApiError } from "@/api/error"
import { CodeSelect } from "@/components/code/code-select"
import { ChoiceButtons } from "@/components/form/choice-buttons"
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
import { Textarea } from "@/components/ui/textarea"
import { useFieldErrorText } from "@/i18n/field-error"
import { useErrorMessages } from "@/lib/error-messages"
import {
  emptyGuildInput,
  GUILD_DESCRIPTION_MAX,
  GUILD_NAME_MAX,
  GUILD_POLICIES,
  type GuildInput,
  guildSchema,
  toGuildSaveRequest,
} from "@/lib/schemas/guild"
import type { GuildDetail, GuildSaveRequest } from "@/types/guild"

// 길드 만들기·고치기 창 (specs/024-guild 화면 "길드 만들기 창", US1, US6-AC1)
//   이름(남은 글자 수), 소개, 주 게임(선택), 참가 방식(방식마다 한 줄 설명)
//   잘못된 칸은 옆에 이유를 보이고 입력은 지우지 않는다. 서버 V001·B601도 그 칸에 표시한다
//   승인에서 다른 방식으로 바꾸면 대기 신청이 사라진다고 한 번 더 묻는 것은 부르는 쪽(onSubmit)이 한다
export function GuildFormDialog({
  open,
  onOpenChange,
  mode,
  initial = emptyGuildInput,
  onSubmit,
  onSaved,
}: {
  open: boolean
  onOpenChange: (open: boolean) => void
  mode: "create" | "edit"
  initial?: GuildInput
  onSubmit: (data: GuildSaveRequest) => Promise<GuildDetail | undefined>
  onSaved: (guild: GuildDetail) => void
}) {
  const t = useTranslations("guild.form")
  const tp = useTranslations("guild.policy")
  const queryClient = useQueryClient()
  const fieldErrorText = useFieldErrorText()
  const { describeError } = useErrorMessages()
  const [formError, setFormError] = useState<string>()
  const form = useForm<GuildInput>({ resolver: zodResolver(guildSchema), defaultValues: initial })
  const name = useWatch({ control: form.control, name: "name" })
  const policy = useWatch({ control: form.control, name: "joinPolicy" })

  const save = useMutation({
    mutationFn: (values: GuildInput) => onSubmit(toGuildSaveRequest(values)),
    onSuccess: async (guild) => {
      if (!guild) return
      await queryClient.invalidateQueries({ queryKey: ["guilds"] })
      onSaved(guild)
    },
    onError: (error) => {
      const apiError = toApiError(error)
      for (const fieldError of apiError.fieldErrors)
        form.setError(fieldError.field as keyof GuildInput, { message: "" })
      if (apiError.code === "B601") form.setError("name", { message: "" })
      setFormError(describeError(apiError).message)
    },
  })

  const changeOpen = (next: boolean) => {
    if (!next) {
      form.reset(initial)
      setFormError(undefined)
    }
    onOpenChange(next)
  }

  return (
    <Dialog open={open} onOpenChange={changeOpen}>
      <DialogContent className="max-h-[90svh] overflow-y-auto sm:max-w-xl">
        <DialogHeader>
          <DialogTitle>{t(mode === "create" ? "createTitle" : "editTitle")}</DialogTitle>
          <DialogDescription>{t(mode === "create" ? "createDescription" : "editDescription")}</DialogDescription>
        </DialogHeader>
        <form
          noValidate
          onSubmit={form.handleSubmit((values) => {
            setFormError(undefined)
            save.mutate(values)
          })}
          className="flex flex-col gap-4"
        >
          {formError && (
            <Alert variant="destructive">
              <AlertDescription>{formError}</AlertDescription>
            </Alert>
          )}
          <FieldGroup>
            <Controller
              name="name"
              control={form.control}
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="guild-name">{t("name")}</FieldLabel>
                  <Input
                    id="guild-name"
                    {...field}
                    maxLength={GUILD_NAME_MAX + 5}
                    autoComplete="off"
                    aria-invalid={fieldState.invalid}
                    aria-describedby="guild-name-count"
                  />
                  <FieldDescription id="guild-name-count" className="tabular-nums">
                    {t("remaining", { count: Math.max(0, GUILD_NAME_MAX - name.trim().length) })}
                  </FieldDescription>
                  {fieldState.invalid && <FieldError errors={fieldErrorText(fieldState.error)} />}
                </Field>
              )}
            />
            <Controller
              name="description"
              control={form.control}
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="guild-description">{t("description")}</FieldLabel>
                  <Textarea
                    id="guild-description"
                    {...field}
                    rows={4}
                    className="resize-none"
                    placeholder={t("descriptionPlaceholder")}
                    aria-invalid={fieldState.invalid}
                  />
                  <FieldDescription className="tabular-nums">
                    {t("descriptionCount", { count: field.value.length, max: GUILD_DESCRIPTION_MAX })}
                  </FieldDescription>
                  {fieldState.invalid && <FieldError errors={fieldErrorText(fieldState.error)} />}
                </Field>
              )}
            />
            <Controller
              name="gameCode"
              control={form.control}
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel id="guild-game-label" htmlFor="guild-game">
                    {t("game")}
                  </FieldLabel>
                  <CodeSelect
                    groupCode="GAME"
                    id="guild-game"
                    value={field.value}
                    onChange={field.onChange}
                    placeholder={t("noGame")}
                    aria-invalid={fieldState.invalid}
                  />
                </Field>
              )}
            />
            <Controller
              name="joinPolicy"
              control={form.control}
              render={({ field }) => (
                <Field>
                  <FieldLabel id="guild-policy-label" htmlFor="guild-policy">
                    {t("joinPolicy")}
                  </FieldLabel>
                  <ChoiceButtons
                    id="guild-policy"
                    items={GUILD_POLICIES.map((p) => ({ value: p, label: tp(p) }))}
                    value={field.value}
                    onChange={field.onChange}
                  />
                  <FieldDescription>{tp(`${policy}_HINT`)}</FieldDescription>
                </Field>
              )}
            />
          </FieldGroup>
          <DialogFooter>
            <Button type="button" variant="outline" onClick={() => changeOpen(false)}>
              {t("cancel")}
            </Button>
            <Button type="submit" disabled={save.isPending} aria-busy={save.isPending}>
              {t(mode === "create" ? "create" : "save")}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}
