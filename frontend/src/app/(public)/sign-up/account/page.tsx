"use client"

import { zodResolver } from "@hookform/resolvers/zod"
import { useQueryClient } from "@tanstack/react-query"
import Link from "next/link"
import { useRouter } from "next/navigation"
import { useTranslations } from "next-intl"
import { useEffect, useState, useSyncExternalStore } from "react"
import { Controller, useForm, useWatch } from "react-hook-form"
import { api } from "@/api"
import { NETWORK_ERROR, toApiError } from "@/api/error"
import { SignUpTermsFields, TERMS_FIELDS, useSignUpTerms } from "@/components/auth/sign-up-terms"
import { useRedirectIfSignedIn } from "@/components/auth/use-redirect-if-signed-in"
import { LegalFooter } from "@/components/legal/legal-footer"
import { fetchLandingPath } from "@/components/shell/landing"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { Field, FieldDescription, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field"
import { Input } from "@/components/ui/input"
import { useFieldErrorText } from "@/i18n/field-error"
import { useErrorMessages } from "@/lib/error-messages"
import { currentNextPath } from "@/lib/next-path"
import { type EmailSignUpInput, emailSignUpSchema, normalizeLoginId } from "@/lib/schemas/email-sign-up"
import { signUpEmail } from "@/lib/sign-up-email"
import { useAuthStore } from "@/stores/auth"

// moa: 이메일 가입 2단계 계정 정보 (specs/019-basic-signup contracts/screens.md, US1-AC3~AC10)
// 인증한 이메일(읽기만), 아이디·비밀번호·확인·닉네임·약관. 칸 오류는 칸 아래에 보인다
// 가입 권한은 email_signup 쿠키다. A502(쿠키 없음·30분 지남·이미 씀)면 안내와 함께 /sign-up으로 돌아간다
// 성공하면 010 가입과 같이 로그인 처리하고 돌아갈 주소(?next=) 또는 첫 화면으로 간다
type TextField = "loginId" | "password" | "passwordConfirm" | "nickname"

const SERVER_FIELD_KEYS: Record<string, { field: TextField; key: string }> = {
  loginId: { field: "loginId", key: "emailAuth.signUp.loginIdInvalid" },
  password: { field: "password", key: "emailAuth.signUp.passwordRule" },
  nickname: { field: "nickname", key: "signUp.nicknameInvalid" },
}

// sessionStorage는 다른 탭의 바뀜을 알리지 않는다. 처음 읽은 값만 쓴다
const noSubscribe = () => () => {}

export default function SignUpAccountPage() {
  const router = useRouter()
  const queryClient = useQueryClient()
  const t = useTranslations("emailAuth.signUp")
  const tSignUp = useTranslations("signUp")
  const tAuth = useTranslations("emailAuth")
  const tLinks = useTranslations("emailAuth.signInLinks")
  const fieldErrorText = useFieldErrorText()
  const { describeError } = useErrorMessages()
  const [formError, setFormError] = useState<string>()
  const [mustRestart, setMustRestart] = useState(false)
  // 그사이 이메일을 다른 회원이 씀(B506·B507, US5-AC5): 찾기·로그인 길을 함께 보인다 (T041)
  const [takenCode, setTakenCode] = useState<"B506" | "B507">()
  const [done, setDone] = useState(false)
  const signedIn = useRedirectIfSignedIn(!done)
  const terms = useSignUpTerms()
  const form = useForm<EmailSignUpInput>({
    resolver: zodResolver(emailSignUpSchema),
    defaultValues: {
      loginId: "",
      password: "",
      passwordConfirm: "",
      nickname: "",
      agreeService: false,
      agreePrivacy: false,
    },
  })
  const [agreeService, agreePrivacy] = useWatch({ control: form.control, name: ["agreeService", "agreePrivacy"] })

  // 1단계에서 인증한 이메일. 없으면(새 탭, 저장소를 지움) 1단계부터
  //   서버 렌더에서는 null(아직 모름), 브라우저에서는 저장값 또는 ""(없음)
  const email = useSyncExternalStore(
    noSubscribe,
    () => signUpEmail.read() ?? "",
    () => null,
  )
  useEffect(() => {
    if (email === "" && !done) router.replace("/sign-up")
  }, [email, done, router])

  const onSubmit = async (values: EmailSignUpInput) => {
    setFormError(undefined)
    setTakenCode(undefined)
    setMustRestart(false)
    try {
      const token = await api.v1.emailSignup.signUp({
        loginId: normalizeLoginId(values.loginId),
        password: values.password,
        nickname: values.nickname,
        agreements: TERMS_FIELDS.map(({ type }) => ({ type, version: terms.versionOf(type) ?? "" })),
      })
      setDone(true)
      signUpEmail.clear()
      queryClient.clear()
      useAuthStore.getState().signIn(token.accessToken)
      // 로그인이 필요한 화면에서 왔으면 그 화면으로, 아니면 첫 화면 규칙 (US1-AC4, 001-admin-menus FR-006)
      router.replace(currentNextPath() ?? (await fetchLandingPath(queryClient)))
    } catch (error) {
      const apiError = toApiError(error)
      switch (apiError.code) {
        case "V001": {
          // 서버 문구는 화면에 쓰지 않는다. 화면 규칙을 통과했으니 남은 것은 예약어 등 서버만 아는 규칙이다
          let marked = false
          for (const fieldError of apiError.fieldErrors) {
            const mapped = SERVER_FIELD_KEYS[fieldError.field]
            if (!mapped) continue
            form.setError(mapped.field, { message: mapped.key })
            marked = true
          }
          if (!marked) setFormError(describeError(apiError).message)
          return
        }
        case "B508":
          form.setError("loginId", { message: "emailAuth.signUp.loginIdTaken" })
          return
        case "B201":
          form.setError("nickname", { message: "signUp.nicknameTagsExhausted" })
          return
        case "A017":
          // 화면을 연 사이 약관 버전이 바뀌었다. 새 문안으로 다시 동의받는다
          form.setValue("agreeService", false)
          form.setValue("agreePrivacy", false)
          await terms.refetch()
          setFormError(describeError(apiError).message)
          return
        case "A502":
          // 안내를 읽고 링크로 돌아가게 둔다 (저장한 이메일은 다음 인증 때 덮어쓴다)
          setMustRestart(true)
          setFormError(t("expired"))
          return
        case "B506":
          setTakenCode("B506")
          setFormError(t("emailAlreadyRegistered"))
          return
        case "B507":
          setTakenCode("B507")
          setFormError(t("emailUsedBySocial"))
          return
        default:
          setFormError(
            apiError.code === "S001" || apiError.code === NETWORK_ERROR
              ? tAuth("serverError")
              : describeError(apiError).message,
          )
      }
    }
  }

  if (signedIn && !done) return null

  const textField = (
    name: TextField,
    label: string,
    options: { type?: string; autoComplete: string; maxLength: number; help?: string },
  ) => (
    <Controller
      name={name}
      control={form.control}
      render={({ field, fieldState }) => (
        <Field data-invalid={fieldState.invalid}>
          <FieldLabel htmlFor={name}>{label}</FieldLabel>
          <Input
            {...field}
            id={name}
            type={options.type ?? "text"}
            autoComplete={options.autoComplete}
            maxLength={options.maxLength}
            aria-invalid={fieldState.invalid}
            aria-describedby={[options.help && `${name}-help`, fieldState.invalid && `${name}-error`]
              .filter(Boolean)
              .join(" ")}
          />
          {options.help && <FieldDescription id={`${name}-help`}>{options.help}</FieldDescription>}
          {fieldState.invalid && <FieldError id={`${name}-error`} errors={fieldErrorText(fieldState.error)} />}
        </Field>
      )}
    />
  )

  return (
    <>
      <Card className="w-full max-w-md">
        <CardHeader>
          <CardTitle>
            <h1>{t("accountTitle")}</h1>
          </CardTitle>
        </CardHeader>
        <CardContent>
          <form noValidate onSubmit={form.handleSubmit(onSubmit)}>
            <FieldGroup>
              {formError && (
                <Alert variant="destructive">
                  <AlertDescription>
                    {formError}
                    {mustRestart && (
                      <Link href="/sign-up" className="ml-1 underline">
                        {t("title")}
                      </Link>
                    )}
                    {takenCode && (
                      <span className="mt-1 flex flex-wrap gap-x-3">
                        {takenCode === "B506" && (
                          <Link href="/sign-in/find" className="underline">
                            {tLinks("find")}
                          </Link>
                        )}
                        <Link href="/sign-in" className="underline">
                          {tSignUp("backToSignIn")}
                        </Link>
                      </span>
                    )}
                  </AlertDescription>
                </Alert>
              )}
              {terms.failed && (
                <Alert variant="destructive">
                  <AlertDescription>{tSignUp("termsLoadFailed")}</AlertDescription>
                </Alert>
              )}
              <Field>
                <FieldLabel htmlFor="verifiedEmail">{t("verifiedEmail")}</FieldLabel>
                <Input id="verifiedEmail" value={email ?? ""} readOnly disabled className="break-all" />
              </Field>
              {textField("loginId", t("loginId"), { autoComplete: "username", maxLength: 50, help: t("loginIdHelp") })}
              {textField("password", t("password"), {
                type: "password",
                autoComplete: "new-password",
                maxLength: 100,
                help: t("passwordHelp"),
              })}
              {textField("passwordConfirm", t("passwordConfirm"), {
                type: "password",
                autoComplete: "new-password",
                maxLength: 100,
              })}
              {textField("nickname", tSignUp("nickname"), {
                autoComplete: "nickname",
                maxLength: 12,
                help: tSignUp("nicknameHelp"),
              })}
              <SignUpTermsFields control={form.control} terms={terms} />
              <Button
                type="submit"
                disabled={!email || !terms.ready || !agreeService || !agreePrivacy || form.formState.isSubmitting}
              >
                {t("submit")}
              </Button>
            </FieldGroup>
          </form>
        </CardContent>
      </Card>
      {/* 맨 아래 푸터 줄. 쓰던 내용을 잃지 않게 새 탭에서 연다 (012 US2-AC4) */}
      <LegalFooter newTab className="mt-4" />
    </>
  )
}
