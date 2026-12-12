"use client"

import { zodResolver } from "@hookform/resolvers/zod"
import { useQueryClient } from "@tanstack/react-query"
import Link from "next/link"
import { useRouter } from "next/navigation"
import { useTranslations } from "next-intl"
import { useEffect, useState, useSyncExternalStore } from "react"
import { Controller, useForm, useWatch } from "react-hook-form"
import { toast } from "sonner"
import { api } from "@/api"
import { NETWORK_ERROR, toApiError } from "@/api/error"
import { useRedirectIfSignedIn } from "@/components/auth/use-redirect-if-signed-in"
import { fetchLandingPath } from "@/components/shell/landing"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import {
  Field,
  FieldContent,
  FieldDescription,
  FieldError,
  FieldGroup,
  FieldLabel,
  FieldLegend,
  FieldSet,
} from "@/components/ui/field"
import { Input } from "@/components/ui/input"
import { RadioGroup, RadioGroupItem } from "@/components/ui/radio-group"
import { useFieldErrorText } from "@/i18n/field-error"
import { useErrorMessages } from "@/lib/error-messages"
import { formatDateTime } from "@/lib/format"
import { currentNextPath } from "@/lib/next-path"
import {
  type EmailCredentialsInput,
  emailCredentialsSchema,
  NICKNAME_MODES,
  normalizeLoginId,
} from "@/lib/schemas/email-sign-up"
import { type CredentialTarget, signUpEmail } from "@/lib/sign-up-email"
import { useAuthStore } from "@/stores/auth"

// moa: 소셜 계정에 아이디·비밀번호 더하기 (specs/019-basic-signup FR-025, contracts/screens.md, US5-AC7~AC10)
// 1단계에서 소셜 회원의 이메일로 코드를 맞히면 온다. 새 회원을 만들지 않고 그 계정에 아이디·비밀번호와 회원 이메일을 더한다
// 약관 칸은 없다(그 계정이 이미 동의했다). 권한은 email_signup 쿠키다. A502면 처음부터
// 메뉴로 여는 화면이 아니라 프로그램으로 등록하지 않는다
// moa 2026-12-12: 닉네임은 "지금 닉네임 그대로"(기본)와 "새로 정하기" 중에 고른다 (US5-AC11·AC12)
//   새로 정하면 009 닉네임 바꾸기와 같은 규칙·태그·변경 간격이다. 서버가 아이디·비밀번호와 한 트랜잭션에서 바꾼다
//   변경 간격이 남은 계정(nicknameChangeableAt)은 "새로 정하기"를 끄고 언제부터 바꿀 수 있는지 보인다. 서버도 B202로 막는다
type TextField = "loginId" | "password" | "passwordConfirm" | "nickname"

const SERVER_FIELD_KEYS: Record<string, { field: TextField; key: string }> = {
  loginId: { field: "loginId", key: "emailAuth.signUp.loginIdInvalid" },
  password: { field: "password", key: "emailAuth.signUp.passwordRule" },
  nickname: { field: "nickname", key: "signUp.nicknameInvalid" },
}

// sessionStorage는 다른 탭의 바뀜을 알리지 않는다. 처음 읽은 값만 쓴다
const noSubscribe = () => () => {}
// 서버 렌더에서는 null(아직 모름), 브라우저에서는 저장값 또는 ""(없음). 객체는 매번 새로 만들지 않게 문자열로 읽는다
const readTargetRaw = () => {
  const target = signUpEmail.readTarget()
  return target ? JSON.stringify(target) : ""
}

export default function AddCredentialsPage() {
  const router = useRouter()
  const queryClient = useQueryClient()
  const t = useTranslations("emailAuth.addCredentials")
  const tSignUp = useTranslations("emailAuth.signUp")
  const tAuth = useTranslations("emailAuth")
  const tNickname = useTranslations("signUp")
  const fieldErrorText = useFieldErrorText()
  const { describeError } = useErrorMessages()
  const [formError, setFormError] = useState<string>()
  const [mustRestart, setMustRestart] = useState(false)
  const [done, setDone] = useState(false)
  const signedIn = useRedirectIfSignedIn(!done)
  const form = useForm<EmailCredentialsInput>({
    resolver: zodResolver(emailCredentialsSchema),
    defaultValues: { loginId: "", password: "", passwordConfirm: "", nicknameMode: "KEEP", nickname: "" },
  })
  const nicknameMode = useWatch({ control: form.control, name: "nicknameMode" })

  const email = useSyncExternalStore(
    noSubscribe,
    () => signUpEmail.read() ?? "",
    () => null,
  )
  const targetRaw = useSyncExternalStore(noSubscribe, readTargetRaw, () => null)
  const target: CredentialTarget | undefined = targetRaw ? (JSON.parse(targetRaw) as CredentialTarget) : undefined
  // 저장한 값이 없으면(새 탭, 저장소를 지움) 1단계부터
  useEffect(() => {
    if ((email === "" || targetRaw === "") && !done) router.replace("/sign-up")
  }, [email, targetRaw, done, router])

  const providers = (target?.providers ?? []).map((provider) => t(`providers.${provider}`)).join("·")
  const nickname = target ? (target.nicknameTag ? `${target.nickname}#${target.nicknameTag}` : target.nickname) : ""
  const nicknameChangeableAt = target?.nicknameChangeableAt ?? undefined

  const onSubmit = async (values: EmailCredentialsInput) => {
    setFormError(undefined)
    setMustRestart(false)
    try {
      const token = await api.v1.emailSignup.addCredentials({
        loginId: normalizeLoginId(values.loginId),
        password: values.password,
        // "그대로"면 닉네임을 보내지 않는다
        ...(values.nicknameMode === "NEW" ? { nickname: values.nickname.normalize("NFC").trim() } : {}),
      })
      setDone(true)
      signUpEmail.clear()
      queryClient.clear()
      useAuthStore.getState().signIn(token.accessToken)
      // 연동됐다는 것을 첫 화면에서 알린다 (2026-12-05 사용자 확인: 연동이 됐는지 보이지 않았다)
      toast.success(t("linked", { providers }))
      router.replace(currentNextPath() ?? (await fetchLandingPath(queryClient)))
    } catch (error) {
      const apiError = toApiError(error)
      switch (apiError.code) {
        case "V001": {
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
        case "B202":
          // 화면을 연 뒤 다른 곳(마이페이지)에서 닉네임을 바꿨다. 서버가 막았으므로 아무것도 바뀌지 않았다
          form.setError("nickname", { message: "emailAuth.addCredentials.nicknameTooSoon" })
          return
        case "A502":
          // 30분이 지났거나, 그사이 그 계정에 비밀번호가 생겼거나 탈퇴·잠김이 되었다 (US5-AC10)
          setMustRestart(true)
          setFormError(t("expired"))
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

  // "내 계정이 아니에요": 아무것도 바꾸지 않고 가입 인증 쿠키와 저장한 값만 지운 뒤 로그인 화면으로 간다
  const discard = () => {
    signUpEmail.clear()
    void api.v1.emailSignup.discardTicket().catch(() => undefined)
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
            <h1 className="break-keep">{t("title", { providers })}</h1>
          </CardTitle>
          <CardDescription>{t("descriptionNickname")}</CardDescription>
        </CardHeader>
        <CardContent>
          {target && (
            <Alert className="mb-4">
              <AlertDescription className="[overflow-wrap:anywhere] break-keep">
                {t("notice", { providers, account: nickname })}
              </AlertDescription>
            </Alert>
          )}
          <form noValidate onSubmit={form.handleSubmit(onSubmit)}>
            <FieldGroup>
              {formError && (
                <Alert variant="destructive">
                  <AlertDescription>
                    {formError}
                    {mustRestart && (
                      <Link href="/sign-up" className="ml-1 underline">
                        {tSignUp("title")}
                      </Link>
                    )}
                  </AlertDescription>
                </Alert>
              )}
              <Field>
                <FieldLabel htmlFor="accountNickname">{t("account")}</FieldLabel>
                <Input id="accountNickname" value={nickname} readOnly disabled className="break-all" />
              </Field>
              <Field>
                <FieldLabel htmlFor="verifiedEmail">{tSignUp("verifiedEmail")}</FieldLabel>
                <Input id="verifiedEmail" value={email ?? ""} readOnly disabled className="break-all" />
              </Field>
              <Controller
                name="nicknameMode"
                control={form.control}
                render={({ field }) => (
                  <FieldSet>
                    <FieldLegend variant="label">{t("nicknameChoice")}</FieldLegend>
                    <RadioGroup
                      value={field.value}
                      onValueChange={(value) => field.onChange(value as (typeof NICKNAME_MODES)[number])}
                    >
                      {NICKNAME_MODES.map((mode) => {
                        const disabled = mode === "NEW" && !!nicknameChangeableAt
                        return (
                          <FieldLabel key={mode} htmlFor={`nickname-mode-${mode}`}>
                            <Field orientation="horizontal" data-disabled={disabled}>
                              <RadioGroupItem id={`nickname-mode-${mode}`} value={mode} disabled={disabled} />
                              <FieldContent>
                                <span>{t(`nicknameMode.${mode}`)}</span>
                              </FieldContent>
                            </Field>
                          </FieldLabel>
                        )
                      })}
                    </RadioGroup>
                    {nicknameChangeableAt && (
                      <FieldDescription>
                        {t("nicknameChangeableAt", { date: formatDateTime(nicknameChangeableAt) })}
                      </FieldDescription>
                    )}
                  </FieldSet>
                )}
              />
              {nicknameMode === "NEW" &&
                textField("nickname", t("newNickname"), {
                  autoComplete: "nickname",
                  maxLength: 12,
                  help: tNickname("nicknameHelp"),
                })}
              {textField("loginId", tSignUp("loginId"), {
                autoComplete: "username",
                maxLength: 50,
                help: tSignUp("loginIdHelp"),
              })}
              {textField("password", tSignUp("password"), {
                type: "password",
                autoComplete: "new-password",
                maxLength: 100,
                help: tSignUp("passwordHelp"),
              })}
              {textField("passwordConfirm", tSignUp("passwordConfirm"), {
                type: "password",
                autoComplete: "new-password",
                maxLength: 100,
              })}
              <Button type="submit" disabled={!email || !target || form.formState.isSubmitting}>
                {t("submit")}
              </Button>
            </FieldGroup>
          </form>
          <p className="mt-4 text-center text-sm">
            <Link href="/sign-in" onClick={discard} className="underline underline-offset-4">
              {t("notMine")}
            </Link>
          </p>
        </CardContent>
      </Card>
    </>
  )
}
