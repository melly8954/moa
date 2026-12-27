"use client"

import { useMutation, useQueryClient } from "@tanstack/react-query"
import { useTranslations } from "next-intl"
import { useEffect, useMemo, useState } from "react"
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
import { Field, FieldDescription, FieldError, FieldLabel } from "@/components/ui/field"
import { Input } from "@/components/ui/input"
import { Progress } from "@/components/ui/progress"
import { Spinner } from "@/components/ui/spinner"
import { useErrorMessages } from "@/lib/error-messages"
import { SHORTFORM_ACCEPT, SHORTFORM_MAX_SECONDS, SHORTFORM_MIN_SECONDS, shortformFileProblem } from "@/lib/shortform"
import {
  checkShortformFields,
  type ShortformFieldErrors,
  ShortformFields,
  type ShortformFieldValues,
} from "./shortform-fields"

const EMPTY: ShortformFieldValues = { gameCode: "", positionCode: "", description: "" }

// 올리기 창 (specs/015-game-shortform 화면 "올리기 창", US1)
//   파일을 고르면 미리보기와 길이를 보이고, 받지 않을 파일은 그 자리에서 알린다. 고른 값은 지우지 않는다
//   올리는 동안 진행률, 끝나면 "처리 중이에요" 알림을 띄우고 닫는다
export function ShortformUploadDialog({
  open,
  onOpenChange,
  onUploaded,
}: {
  open: boolean
  onOpenChange: (open: boolean) => void
  onUploaded?: () => void
}) {
  const t = useTranslations("shortform.upload")
  const tf = useTranslations("shortform.form")
  const queryClient = useQueryClient()
  const { describeError } = useErrorMessages()
  const [file, setFile] = useState<File>()
  const [seconds, setSeconds] = useState<number>()
  const [values, setValues] = useState(EMPTY)
  const [errors, setErrors] = useState<ShortformFieldErrors>({})
  const [fileError, setFileError] = useState<string>()
  const [formError, setFormError] = useState<string>()
  const [progress, setProgress] = useState(0)
  const preview = useMemo(() => (file ? URL.createObjectURL(file) : undefined), [file])
  useEffect(() => () => (preview ? URL.revokeObjectURL(preview) : undefined), [preview])

  const upload = useMutation({
    mutationFn: (chosen: File) =>
      api.v1.shortform.upload(
        {
          file: chosen,
          gameCode: values.gameCode,
          positionCode: values.positionCode || null,
          description: values.description.trim(),
        },
        setProgress,
      ),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ["shortforms"] })
      toast.success(t("processing"))
      close()
      onUploaded?.()
    },
    onError: (error) => {
      const apiError = toApiError(error)
      const next: ShortformFieldErrors = {}
      for (const fieldError of apiError.fieldErrors)
        next[fieldError.field as keyof ShortformFieldErrors] = fieldError.message
      setErrors(next)
      if (["B701", "B702", "B703"].includes(apiError.code ?? "")) setFileError(describeError(apiError).message)
      else setFormError(describeError(apiError).message)
      setProgress(0)
    },
  })

  const close = () => {
    setFile(undefined)
    setSeconds(undefined)
    setValues(EMPTY)
    setErrors({})
    setFileError(undefined)
    setFormError(undefined)
    setProgress(0)
    onOpenChange(false)
  }

  const choose = (chosen: File | undefined) => {
    setFile(chosen)
    setSeconds(undefined)
    setFormError(undefined)
    const problem = chosen ? shortformFileProblem(chosen) : null
    setFileError(problem ? t(problem === "format" ? "badFormat" : "tooLarge") : undefined)
  }

  // 미리보기가 길이를 읽으면 3~60초인지 본다
  const readDuration = (duration: number) => {
    if (!Number.isFinite(duration)) return
    setSeconds(duration)
    if (duration < SHORTFORM_MIN_SECONDS - 0.1 || duration > SHORTFORM_MAX_SECONDS + 0.1) setFileError(t("badDuration"))
  }

  const submit = (event: React.FormEvent) => {
    event.preventDefault()
    setFormError(undefined)
    const next = checkShortformFields(values, tf)
    setErrors(next)
    if (!file) {
      setFileError(t("fileRequired"))
      return
    }
    if (fileError || Object.keys(next).length > 0) return
    upload.mutate(file)
  }

  return (
    <Dialog open={open} onOpenChange={(next) => (next ? onOpenChange(true) : !upload.isPending && close())}>
      <DialogContent className="max-h-[90svh] overflow-y-auto sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{t("title")}</DialogTitle>
          <DialogDescription>{t("description")}</DialogDescription>
        </DialogHeader>
        <form noValidate onSubmit={submit} className="flex flex-col gap-4">
          {formError && (
            <Alert variant="destructive">
              <AlertDescription>{formError}</AlertDescription>
            </Alert>
          )}
          <Field data-invalid={!!fileError}>
            <FieldLabel htmlFor="shortform-file">{t("file")}</FieldLabel>
            <Input
              id="shortform-file"
              type="file"
              accept={SHORTFORM_ACCEPT}
              disabled={upload.isPending}
              aria-invalid={!!fileError}
              onChange={(e) => choose(e.target.files?.[0])}
            />
            <FieldDescription>{t("fileHint")}</FieldDescription>
            {fileError && <FieldError>{fileError}</FieldError>}
          </Field>
          {preview && (
            <div className="flex items-center gap-4">
              <video
                src={preview}
                muted
                playsInline
                controls
                aria-label={t("preview")}
                className="aspect-9/16 h-48 rounded-xl bg-muted object-contain"
                onLoadedMetadata={(e) => readDuration(e.currentTarget.duration)}
              />
              {seconds !== undefined && (
                <p className="text-sm text-muted-foreground tabular-nums">
                  {t("duration", { seconds: Math.round(seconds) })}
                </p>
              )}
            </div>
          )}
          <ShortformFields idPrefix="shortform-upload" values={values} errors={errors} onChange={setValues} />
          {upload.isPending && (
            <Progress value={Math.round(progress * 100)} aria-label={t("progress")}>
              <span className="text-sm text-muted-foreground tabular-nums">
                {t("uploading", { percent: Math.round(progress * 100) })}
              </span>
            </Progress>
          )}
          <DialogFooter>
            <Button type="button" variant="outline" disabled={upload.isPending} onClick={close}>
              {t("cancel")}
            </Button>
            <Button type="submit" disabled={upload.isPending} aria-busy={upload.isPending}>
              {upload.isPending && <Spinner />}
              {t("submit")}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}
