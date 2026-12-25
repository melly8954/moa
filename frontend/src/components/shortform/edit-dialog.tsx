"use client"

import { useMutation, useQueryClient } from "@tanstack/react-query"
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
import { useErrorMessages } from "@/lib/error-messages"
import type { Shortform } from "@/types/shortform"
import { checkShortformFields, type ShortformFieldErrors, ShortformFields } from "./shortform-fields"

// 숏폼 고치기 창 (specs/015-game-shortform US5-AC2). 설명·게임·포지션만 고친다. 영상은 바꿀 수 없다
export function ShortformEditDialog({ item, onClose }: { item: Shortform; onClose: () => void }) {
  const t = useTranslations("shortform.edit")
  const tf = useTranslations("shortform.form")
  const queryClient = useQueryClient()
  const { describeError } = useErrorMessages()
  const [values, setValues] = useState({
    gameCode: item.gameCode,
    positionCode: item.positionCode ?? "",
    description: item.description,
  })
  const [errors, setErrors] = useState<ShortformFieldErrors>({})
  const [formError, setFormError] = useState<string>()

  const save = useMutation({
    mutationFn: () =>
      api.v1.shortform.modify(item.id, {
        gameCode: values.gameCode,
        positionCode: values.positionCode || null,
        description: values.description.trim(),
      }),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ["shortforms"] })
      toast.success(t("saved"))
      onClose()
    },
    onError: (error) => {
      const apiError = toApiError(error)
      const next: ShortformFieldErrors = {}
      for (const fieldError of apiError.fieldErrors)
        next[fieldError.field as keyof ShortformFieldErrors] = fieldError.message
      setErrors(next)
      setFormError(describeError(apiError).message)
    },
  })

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[90svh] overflow-y-auto sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{t("title")}</DialogTitle>
          <DialogDescription>{t("description")}</DialogDescription>
        </DialogHeader>
        <form
          noValidate
          className="flex flex-col gap-4"
          onSubmit={(e) => {
            e.preventDefault()
            setFormError(undefined)
            const next = checkShortformFields(values, tf)
            setErrors(next)
            if (Object.keys(next).length === 0) save.mutate()
          }}
        >
          {formError && (
            <Alert variant="destructive">
              <AlertDescription>{formError}</AlertDescription>
            </Alert>
          )}
          <ShortformFields idPrefix="shortform-edit" values={values} errors={errors} onChange={setValues} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              {t("cancel")}
            </Button>
            <Button type="submit" disabled={save.isPending} aria-busy={save.isPending}>
              {t("save")}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}
