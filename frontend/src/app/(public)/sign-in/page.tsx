"use client"

import { zodResolver } from "@hookform/resolvers/zod"
import { useQuery, useQueryClient } from "@tanstack/react-query"
import Link from "next/link"
import { useRouter } from "next/navigation"
import { useTranslations } from "next-intl"
import { Suspense, useState } from "react"
import { Controller, useForm } from "react-hook-form"
import { api } from "@/api"
import { toApiError } from "@/api/error"
import { OAuthErrorAlert } from "@/components/auth/oauth-error-alert"
import { ResetDoneNotice } from "@/components/auth/reset-done-notice"
import { LegalFooter } from "@/components/legal/legal-footer"
import { WithdrawalNotice } from "@/components/auth/withdrawal-notice"
import { fetchLandingPath, replaceAcrossArea } from "@/components/shell/landing"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { Field, FieldError, FieldGroup, FieldLabel, FieldSeparator } from "@/components/ui/field"
import { Input } from "@/components/ui/input"
import { useFieldErrorText } from "@/i18n/field-error"
import { useErrorMessages } from "@/lib/error-messages"
import { formatDateTime } from "@/lib/format"
import { currentNextPath, recoverPath } from "@/lib/next-path"
import { type SignInInput, signInSchema } from "@/lib/schemas/sign-in"
import { SITE } from "@/lib/site"
import { useAuthStore } from "@/stores/auth"

// moa: 화면에 단추를 둘 소셜 로그인 제공자 (specs/010-social-login FR-001). 디스코드는 나중에 더한다
const SOCIAL_PROVIDERS = ["google"] as const
// moa: 탈퇴한 계정 (specs/018-member-withdrawal research R5)
const ACCOUNT_WITHDRAWN = "A401"
// moa: 로그인 실패 임시 잠금 (specs/019-basic-signup US4-AC2·AC3)
const LOGIN_TEMPORARILY_LOCKED = "A501"
// moa: 관리자가 지운 계정 (비밀번호를 맞혔을 때만 온다, specs/018-member-withdrawal FR-027)
const ACCOUNT_DELETED_BY_ADMIN = "A404"

// 폼 만드는 모양의 예시이기도 하다: Zod 스키마 → react-hook-form → shadcn Field → api 호출 → 오류 표시
export default function SignInPage() {
  const router = useRouter()
  const queryClient = useQueryClient()
  const t = useTranslations("signIn")
  // moa: 회원가입·아이디·비밀번호 찾기 링크 (specs/019-basic-signup US1-AC1)
  const tLinks = useTranslations("emailAuth.signInLinks")
  // moa: 임시 잠금 안내 (specs/019-basic-signup US4-AC2·AC3)
  const tNotice = useTranslations("emailAuth.signInNotice")
  const fieldErrorText = useFieldErrorText()
  const { describeError } = useErrorMessages()
  const [formError, setFormError] = useState<string>()
  const form = useForm<SignInInput>({
    resolver: zodResolver(signInSchema),
    defaultValues: { loginId: "", password: "" },
  })
  // moa: 설정된 제공자만 단추를 보인다 (US3-AC3). 목록을 못 받으면 단추 없이 기존 폼만
  const providers = useQuery({ queryKey: ["oauth", "providers"], queryFn: api.v1.oauth.providers })
  const social = SOCIAL_PROVIDERS.filter((provider) => providers.data?.providers.includes(provider))

  const onSubmit = async (values: SignInInput) => {
    setFormError(undefined)
    try {
      const token = await api.v1.auth.login(values)
      queryClient.clear()
      useAuthStore.getState().signIn(token.accessToken)
      // 로그인이 필요한 화면에서 왔으면 그 화면으로 돌아간다 (?next=, 같은 사이트 경로만)
      // 아니면 관리자 계정은 관리 셸, 회원은 사용자 셸 첫 화면 (moa: specs/001-admin-menus FR-006, 2026-11-21)
      const next = currentNextPath()
      // moa 020: 관리 셸로 가면 문서 이동이다 (화면 모드 공급자가 다르다, research R2)
      replaceAcrossArea(router, next ?? (await fetchLandingPath(queryClient)))
    } catch (error) {
      const apiError = toApiError(error)
      // moa: 비밀번호가 맞은 탈퇴 회원(A401). 서버가 복구 쿠키를 심었다. 복구 화면으로 (specs/018-member-withdrawal US2-AC2)
      if (apiError.code === ACCOUNT_WITHDRAWN) {
        router.replace(recoverPath(currentNextPath()))
        return
      }
      // moa 019: 5번 실패해 잠겼다. 풀리는 시각과 찾기 안내를 폼 위에 보인다 (US4-AC2·AC3)
      const lockedUntil = apiError.details.lockedUntil
      if (apiError.code === LOGIN_TEMPORARILY_LOCKED && typeof lockedUntil === "string") {
        setFormError(tNotice("locked", { time: formatDateTime(lockedUntil) }))
        return
      }
      // moa 018: 관리자가 지운 계정. 운영 이메일이 있으면 함께 보인다 (US5-AC10)
      if (apiError.code === ACCOUNT_DELETED_BY_ADMIN) {
        const supportEmail = apiError.details.supportEmail
        setFormError(
          typeof supportEmail === "string"
            ? t("deletedByAdmin", { email: supportEmail })
            : t("deletedByAdminNoContact"),
        )
        return
      }
      // 서버 V001: 해당 칸만 오류로 표시하고 공통 문구를 보인다
      for (const fieldError of apiError.fieldErrors) {
        if (fieldError.field in values) form.setError(fieldError.field as keyof SignInInput, { message: "" })
      }
      setFormError(describeError(apiError).message)
    }
  }

  // 맨 아래 푸터 줄 (specs/012-terms-privacy FR-004, US2-AC1)
  return (
    <>
      <Card className="w-full max-w-sm">
        <CardHeader>
          <CardTitle>
            <h1>{t("title", { name: SITE.name })}</h1>
          </CardTitle>
        </CardHeader>
        <CardContent>
          <form noValidate onSubmit={form.handleSubmit(onSubmit)}>
            <FieldGroup>
              {/* moa: 탈퇴한 뒤의 복구 기한 안내 (?withdrawnUntil=, specs/018-member-withdrawal US1-AC5) */}
              <Suspense fallback={null}>
                <WithdrawalNotice />
              </Suspense>
              {/* moa: 비밀번호 재설정 뒤 안내 (?reset=done, specs/019-basic-signup US3-AC4) */}
              <Suspense fallback={null}>
                <ResetDoneNotice />
              </Suspense>
              {/* moa: 소셜 로그인 실패 안내 (?oauthError=, specs/010-social-login US3) */}
              <Suspense fallback={null}>
                <OAuthErrorAlert />
              </Suspense>
              {formError && (
                <Alert variant="destructive">
                  <AlertDescription>{formError}</AlertDescription>
                </Alert>
              )}
              <Controller
                name="loginId"
                control={form.control}
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor="loginId">{t("loginId")}</FieldLabel>
                    <Input
                      {...field}
                      id="loginId"
                      autoComplete="username"
                      aria-invalid={fieldState.invalid}
                      aria-describedby={fieldState.invalid ? "loginId-error" : undefined}
                    />
                    {fieldState.invalid && <FieldError id="loginId-error" errors={fieldErrorText(fieldState.error)} />}
                  </Field>
                )}
              />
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
                      aria-invalid={fieldState.invalid}
                      aria-describedby={fieldState.invalid ? "password-error" : undefined}
                    />
                    {fieldState.invalid && <FieldError id="password-error" errors={fieldErrorText(fieldState.error)} />}
                  </Field>
                )}
              />
              <Button type="submit" disabled={form.formState.isSubmitting}>
                {t("submit")}
              </Button>
              {social.length > 0 && <FieldSeparator>{t("or")}</FieldSeparator>}
              {social.map((provider) => (
                <Button
                  key={provider}
                  type="button"
                  variant="outline"
                  onClick={() => window.location.assign(api.v1.oauth.authorizePath(provider, currentNextPath()))}
                >
                  {t(`continueWith.${provider}`)}
                </Button>
              ))}
            </FieldGroup>
          </form>
          <p className="mt-4 flex flex-wrap justify-center gap-x-4 gap-y-1 text-sm">
            <Link href="/sign-up" className="underline underline-offset-4">
              {tLinks("signUp")}
            </Link>
            <Link href="/sign-in/find" className="underline underline-offset-4">
              {tLinks("find")}
            </Link>
          </p>
        </CardContent>
      </Card>
      <LegalFooter className="mt-4" />
    </>
  )
}
