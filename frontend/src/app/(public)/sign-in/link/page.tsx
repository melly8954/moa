"use client"

import { zodResolver } from "@hookform/resolvers/zod"
import { useQuery, useQueryClient } from "@tanstack/react-query"
import Link from "next/link"
import { useRouter } from "next/navigation"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { Controller, useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { api } from "@/api"
import { type ApiError, NETWORK_ERROR, toApiError } from "@/api/error"
import { useRedirectIfSignedIn } from "@/components/auth/use-redirect-if-signed-in"
import { fetchLandingPath } from "@/components/shell/landing"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import { Field, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field"
import { Input } from "@/components/ui/input"
import { useFieldErrorText } from "@/i18n/field-error"
import { suspendedDetails, useSuspendedText } from "@/components/suspension/suspended-text"
import { useErrorMessages } from "@/lib/error-messages"
import { formatDateTime } from "@/lib/format"
import { currentNextPath } from "@/lib/next-path"
import { useAuthStore } from "@/stores/auth"
import type { TokenResponse } from "@/types/api"

// moa: 로그인 연동 화면 (specs/010-social-login FR-016, US6, contracts/users-me-and-screens.md "/sign-in/link")
// 기본 회원의 회원 이메일과 같은 소셜 계정으로 처음 로그인하면 콜백이 oauth_link 쿠키(10분)를 심고 여기로 보낸다
// 그 계정의 비밀번호를 한 번 맞히면 소셜 계정을 잇고 로그인한다. 대상은 쿠키가 정하고, 화면은 아이디와 제공자만 보인다(이메일 없음)
// 틀린 비밀번호는 아이디·비밀번호 로그인과 합쳐 센다(019 임시 잠금). 메뉴로 여는 화면이 아니라 프로그램이 아니다
// moa 022: 네이버 이메일 코드를 맞힌 뒤의 연동(method CODE)은 비밀번호 칸 대신 대상 닉네임#태그와 "연동하고 로그인"·"내 계정이 아니에요"
//   (specs/022-naver-login contracts/screens.md "/sign-in/link (CODE 갈래)", US3-AC2·AC3·AC5·AC8)
const schema = z.object({ password: z.string().min(1, "socialLink.passwordRequired") })
type LinkInput = z.infer<typeof schema>

// 처음부터 다시 해야 하는 오류: 쿠키 없음·만료(A009), 그사이 다른 회원에 연결(A012), 그사이 연동할 수 없게 됨(A015)
const RESTART_CODES = new Set(["A009", "A012", "A015"])
const LOGIN_TEMPORARILY_LOCKED = "A501"
// moa 021: 비밀번호를 맞힌 뒤 정지면 연결·로그인하지 않는다. 접속 차단 A405, 읽기 전용 A406 (specs/021-member-suspension P6)
const ACCOUNT_SUSPENDED = "A405"
const ACCOUNT_READ_ONLY = "A406"

export default function SocialLinkPage() {
  const router = useRouter()
  const queryClient = useQueryClient()
  const t = useTranslations("socialLink")
  const tNotice = useTranslations("emailAuth.signInNotice")
  const tAuth = useTranslations("emailAuth")
  const fieldErrorText = useFieldErrorText()
  const { describeError } = useErrorMessages()
  const tSuspension = useTranslations("suspension")
  const suspendedText = useSuspendedText()
  const [formError, setFormError] = useState<string>()
  const [mustRestart, setMustRestart] = useState(false)
  const [done, setDone] = useState(false)
  // moa 022: 코드 연동의 진행 중, "내 계정이 아니에요"를 누름
  const [linking, setLinking] = useState(false)
  const [notMine, setNotMine] = useState(false)
  const signedIn = useRedirectIfSignedIn(!done)
  const pending = useQuery({ queryKey: ["oauth", "linkPending"], queryFn: api.v1.oauth.linkPending, retry: false })
  const form = useForm<LinkInput>({ resolver: zodResolver(schema), defaultValues: { password: "" } })

  const provider = pending.data ? t(`providers.${pending.data.provider}`) : ""
  const codeLink = pending.data?.method === "CODE"

  const messageOf = (apiError: ApiError) => {
    if (RESTART_CODES.has(apiError.code)) return t("restart")
    const lockedUntil = apiError.details.lockedUntil
    if (apiError.code === LOGIN_TEMPORARILY_LOCKED && typeof lockedUntil === "string") {
      return tNotice("locked", { time: formatDateTime(lockedUntil) })
    }
    if (apiError.code === ACCOUNT_SUSPENDED) {
      const { until, supportEmail } = suspendedDetails(apiError.details)
      return suspendedText(until, supportEmail)
    }
    if (apiError.code === ACCOUNT_READ_ONLY) return tSuspension("linkReadOnly")
    if (apiError.code === "S001" || apiError.code === NETWORK_ERROR) return tAuth("serverError")
    return describeError(apiError).message
  }

  const onSubmit = async (values: LinkInput) => {
    setFormError(undefined)
    setMustRestart(false)
    try {
      await finish(await api.v1.oauth.link({ password: values.password }))
    } catch (error) {
      const apiError = toApiError(error)
      setMustRestart(RESTART_CODES.has(apiError.code))
      setFormError(messageOf(apiError))
      form.resetField("password")
    }
  }

  const finish = async (token: TokenResponse) => {
    setDone(true)
    queryClient.clear()
    useAuthStore.getState().signIn(token.accessToken)
    // 연동됐다는 것을 첫 화면에서 알린다 (2026-12-05 사용자 확인: 연동이 됐는지 보이지 않았다)
    toast.success(t("linked", { provider }))
    // 로그인이 필요한 화면에서 왔으면 그 화면으로, 아니면 첫 화면 규칙 (001-admin-menus FR-006)
    router.replace(currentNextPath() ?? (await fetchLandingPath(queryClient)))
  }

  // moa 022: 코드로 확인한 연동. 비밀번호를 보지 않는다 (US3-AC3)
  const linkByCode = async () => {
    setFormError(undefined)
    setMustRestart(false)
    setLinking(true)
    try {
      await finish(await api.v1.oauth.linkVerified())
    } catch (error) {
      const apiError = toApiError(error)
      setMustRestart(RESTART_CODES.has(apiError.code))
      setFormError(messageOf(apiError))
    } finally {
      setLinking(false)
    }
  }

  // moa 022: "내 계정이 아니에요". 연동 대기를 버리고 같은 자리에 안내한다. 연결·회원·점유는 바뀌지 않는다 (US3-AC5)
  const rejectCodeLink = () => {
    discard()
    setNotMine(true)
  }

  // 취소: 연결도 회원도 만들지 않고 연동 대기 쿠키만 지운다 (US6-AC7)
  const discard = () => {
    void api.v1.oauth.discardLink().catch(() => undefined)
  }

  if (signedIn && !done) return null

  const pendingError = pending.error ? toApiError(pending.error) : undefined
  const restart = mustRestart || (pendingError !== undefined && RESTART_CODES.has(pendingError.code))
  const shownError = formError ?? (pendingError ? messageOf(pendingError) : undefined)

  return (
    <>
      <Card className="w-full max-w-sm">
        <CardHeader>
          <CardTitle>
            <h1 className="break-keep">{t("title")}</h1>
          </CardTitle>
          {pending.data && (
            <CardDescription className="break-keep">
              {codeLink ? t("code.description") : t("description", { provider })}
            </CardDescription>
          )}
        </CardHeader>
        <CardContent>
          {pending.data && !codeLink && (
            <Alert className="mb-4">
              <AlertDescription className="[overflow-wrap:anywhere] break-keep">
                {t("notice", { loginId: pending.data.loginId ?? "", provider })}
              </AlertDescription>
            </Alert>
          )}
          {pending.data && codeLink && notMine && (
            <Alert className="mb-4">
              <AlertDescription className="[overflow-wrap:anywhere] break-keep">
                {t("code.notMineNotice")}
                <Link href="/sign-in" className="ml-1 underline">
                  {t("backToSignIn")}
                </Link>
              </AlertDescription>
            </Alert>
          )}
          {pending.data && codeLink && !notMine && (
            <div className="flex flex-col gap-4">
              {shownError && (
                <Alert variant="destructive">
                  <AlertDescription>
                    {shownError}
                    {restart && (
                      <Link href="/sign-in" className="ml-1 underline">
                        {t("backToSignIn")}
                      </Link>
                    )}
                  </AlertDescription>
                </Alert>
              )}
              <section aria-labelledby="code-link-notice" className="rounded-xl border bg-card p-5 text-sm">
                <p id="code-link-notice" className="[overflow-wrap:anywhere] break-keep">
                  {pending.data.tag
                    ? t("code.notice", { nickname: pending.data.nickname ?? "", tag: pending.data.tag, provider })
                    : t("code.noticeNoTag", { nickname: pending.data.nickname ?? "", provider })}
                </p>
              </section>
              <Button type="button" disabled={restart || linking} onClick={() => void linkByCode()}>
                {t("code.submit")}
              </Button>
              <Button type="button" variant="outline" disabled={linking} onClick={rejectCodeLink}>
                {t("code.notMine")}
              </Button>
            </div>
          )}
          {!codeLink && (
            <form noValidate onSubmit={form.handleSubmit(onSubmit)}>
              <FieldGroup>
                {shownError && (
                  <Alert variant="destructive">
                    <AlertDescription>
                      {shownError}
                      {restart && (
                        <Link href="/sign-in" className="ml-1 underline">
                          {t("backToSignIn")}
                        </Link>
                      )}
                    </AlertDescription>
                  </Alert>
                )}
                {pending.data && (
                  <>
                    <Field>
                      <FieldLabel htmlFor="linkLoginId">{t("loginId")}</FieldLabel>
                      <Input
                        id="linkLoginId"
                        value={pending.data.loginId ?? ""}
                        readOnly
                        disabled
                        className="break-all"
                      />
                    </Field>
                    <Controller
                      name="password"
                      control={form.control}
                      render={({ field, fieldState }) => (
                        <Field data-invalid={fieldState.invalid}>
                          <FieldLabel htmlFor="password">{t("password")}</FieldLabel>
                          <Input
                            {...field}
                            id="password"
                            type="password"
                            autoComplete="current-password"
                            maxLength={100}
                            aria-invalid={fieldState.invalid}
                            aria-describedby={fieldState.invalid ? "password-error" : undefined}
                          />
                          {fieldState.invalid && (
                            <FieldError id="password-error" errors={fieldErrorText(fieldState.error)} />
                          )}
                        </Field>
                      )}
                    />
                    <Button type="submit" disabled={restart || form.formState.isSubmitting}>
                      {t("submit")}
                    </Button>
                  </>
                )}
              </FieldGroup>
            </form>
          )}
          <p className="mt-4 flex flex-wrap justify-center gap-x-4 gap-y-1 text-sm">
            {!codeLink && (
              <Link href="/sign-in/find" className="underline underline-offset-4">
                {t("forgotPassword")}
              </Link>
            )}
            <Link href="/sign-in" onClick={discard} className="underline underline-offset-4">
              {t("cancel")}
            </Link>
          </p>
        </CardContent>
      </Card>
    </>
  )
}
