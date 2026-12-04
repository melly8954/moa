"use client"

import { zodResolver } from "@hookform/resolvers/zod"
import { useQuery } from "@tanstack/react-query"
import Link from "next/link"
import { useRouter } from "next/navigation"
import { useTranslations } from "next-intl"
import { useMemo, useState } from "react"
import { Controller, useForm } from "react-hook-form"
import { api } from "@/api"
import { NETWORK_ERROR, toApiError } from "@/api/error"
import { EmailCodeStep } from "@/components/auth/email-code-step"
import { useRedirectIfSignedIn } from "@/components/auth/use-redirect-if-signed-in"
import { LegalFooter } from "@/components/legal/legal-footer"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import { Field, FieldDescription, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field"
import { Input } from "@/components/ui/input"
import { useFieldErrorText } from "@/i18n/field-error"
import { useErrorMessages } from "@/lib/error-messages"
import { type PasswordResetInput, passwordResetSchema } from "@/lib/schemas/email-sign-up"

// moa: 아이디·비밀번호 찾기 (specs/019-basic-signup contracts/screens.md, US3, FR-012~FR-014·FR-018)
// 1단계 이메일 → 코드(가입과 같은 부품). 계정이 있든 없든 같은 안내다("가입된 이메일이면 코드를 보냈어요")
// 2단계 "아이디는 {loginId}예요" + 새 비밀번호·확인. 저장하면 /sign-in?reset=done
// 재설정 권한은 서버의 password_reset 쿠키다. A503(쿠키 없음·30분 지남·이미 씀)이면 안내와 함께 처음부터
// 아이디는 이 화면 상태에만 둔다 (주소·저장소에 남기지 않는다)
export default function FindAccountPage() {
  const router = useRouter()
  const t = useTranslations("emailAuth")
  const tSignUp = useTranslations("signUp")
  const signedIn = useRedirectIfSignedIn()
  const [loginId, setLoginId] = useState<string>()
  const [restartNotice, setRestartNotice] = useState<string>()
  // 처음부터 다시 할 때 코드 단계를 새로 그린다
  const [round, setRound] = useState(0)
  const availability = useQuery({
    queryKey: ["emailSignup", "availability"],
    queryFn: api.v1.emailSignup.availability,
  })

  if (signedIn) return null

  const restart = (notice: string) => {
    setLoginId(undefined)
    setRestartNotice(notice)
    setRound((value) => value + 1)
  }

  return (
    <>
      <Card className="w-full max-w-sm">
        <CardHeader>
          <CardTitle>
            <h1>{t("find.title")}</h1>
          </CardTitle>
          {!loginId && <CardDescription>{t("find.description")}</CardDescription>}
        </CardHeader>
        <CardContent>
          <FieldGroup>
            {restartNotice && !loginId && (
              <Alert variant="destructive">
                <AlertDescription>{restartNotice}</AlertDescription>
              </Alert>
            )}
            {availability.data?.emailSignupEnabled === false ? (
              <Alert>
                <AlertDescription>{t("unavailable")}</AlertDescription>
              </Alert>
            ) : loginId ? (
              <NewPasswordStep
                loginId={loginId}
                onDone={() => router.replace("/sign-in?reset=done")}
                onExpired={() => restart(t("find.expired"))}
              />
            ) : (
              <EmailCodeStep
                key={round}
                requestCode={(email) => api.v1.passwordReset.requestCode({ email })}
                verifyCode={(email, code) => api.v1.passwordReset.verifyCode({ email, code })}
                onVerified={(verified) => {
                  setRestartNotice(undefined)
                  setLoginId(verified.loginId)
                }}
                sentMessage={() => t("find.codeSent")}
              />
            )}
            <p className="text-sm text-muted-foreground">{t("find.socialHint")}</p>
          </FieldGroup>
          <p className="mt-4 text-center text-sm">
            <Link href="/sign-in" className="underline underline-offset-4">
              {tSignUp("backToSignIn")}
            </Link>
          </p>
        </CardContent>
      </Card>
      <LegalFooter className="mt-4" />
    </>
  )
}

function NewPasswordStep({
  loginId,
  onDone,
  onExpired,
}: {
  loginId: string
  onDone: () => void
  onExpired: () => void
}) {
  const t = useTranslations("emailAuth")
  const fieldErrorText = useFieldErrorText()
  const { describeError } = useErrorMessages()
  const [formError, setFormError] = useState<string>()
  const schema = useMemo(() => passwordResetSchema(loginId), [loginId])
  const form = useForm<PasswordResetInput>({
    resolver: zodResolver(schema),
    defaultValues: { newPassword: "", newPasswordConfirm: "" },
  })

  const onSubmit = async (values: PasswordResetInput) => {
    setFormError(undefined)
    try {
      await api.v1.passwordReset.reset({ newPassword: values.newPassword })
      onDone()
    } catch (error) {
      const apiError = toApiError(error)
      if (apiError.code === "A503") {
        onExpired()
        return
      }
      if (apiError.code === "V001" && apiError.fieldErrors.some((e) => e.field === "newPassword")) {
        form.setError("newPassword", { message: "emailAuth.signUp.passwordRule" })
        return
      }
      setFormError(
        apiError.code === "S001" || apiError.code === NETWORK_ERROR
          ? t("serverError")
          : describeError(apiError).message,
      )
    }
  }

  const passwordField = (name: keyof PasswordResetInput, label: string, help?: string) => (
    <Controller
      name={name}
      control={form.control}
      render={({ field, fieldState }) => (
        <Field data-invalid={fieldState.invalid}>
          <FieldLabel htmlFor={name}>{label}</FieldLabel>
          <Input
            {...field}
            id={name}
            type="password"
            autoComplete="new-password"
            maxLength={100}
            aria-invalid={fieldState.invalid}
            aria-describedby={[help && `${name}-help`, fieldState.invalid && `${name}-error`].filter(Boolean).join(" ")}
          />
          {help && <FieldDescription id={`${name}-help`}>{help}</FieldDescription>}
          {fieldState.invalid && <FieldError id={`${name}-error`} errors={fieldErrorText(fieldState.error)} />}
        </Field>
      )}
    />
  )

  return (
    <form noValidate onSubmit={form.handleSubmit(onSubmit)}>
      <FieldGroup>
        {formError && (
          <Alert variant="destructive">
            <AlertDescription>{formError}</AlertDescription>
          </Alert>
        )}
        {/* 아이디 찾기의 결과. 다음 로그인에 쓰도록 크게 보인다 (US3-AC3) */}
        <p role="status" className="text-base font-medium break-all">
          {t("find.yourLoginId", { loginId })}
        </p>
        {/* 비밀번호 관리자가 이 아이디에 새 비밀번호를 저장하도록 숨은 아이디 칸을 둔다 */}
        <input type="text" name="username" autoComplete="username" value={loginId} readOnly hidden />
        {passwordField("newPassword", t("find.newPassword"), t("signUp.passwordHelp"))}
        {passwordField("newPasswordConfirm", t("find.newPasswordConfirm"))}
        <Button type="submit" disabled={form.formState.isSubmitting}>
          {t("find.submit")}
        </Button>
      </FieldGroup>
    </form>
  )
}
