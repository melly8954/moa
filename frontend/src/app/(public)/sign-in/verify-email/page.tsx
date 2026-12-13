"use client"

import { useQuery } from "@tanstack/react-query"
import Link from "next/link"
import { useRouter } from "next/navigation"
import { useTranslations } from "next-intl"
import { useCallback, useEffect, useRef, useState } from "react"
import { api } from "@/api"
import { type ApiError, NETWORK_ERROR, toApiError } from "@/api/error"
import { useRedirectIfSignedIn } from "@/components/auth/use-redirect-if-signed-in"
import { suspendedDetails, useSuspendedText } from "@/components/suspension/suspended-text"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import { Field, FieldDescription, FieldGroup, FieldLabel } from "@/components/ui/field"
import { InputOTP, InputOTPGroup, InputOTPSlot } from "@/components/ui/input-otp"
import { useErrorMessages } from "@/lib/error-messages"
import { currentNextPath } from "@/lib/next-path"
import { CODE_PATTERN } from "@/lib/schemas/email-sign-up"
import type { SocialEmailNext } from "@/types/oauth"

// moa 022: 네이버로 처음 로그인한 사람의 이메일 확인 (specs/022-naver-login contracts/screens.md "/sign-in/verify-email",
//   US1-AC2·AC5·AC6·AC7·AC8, US3-AC1·AC6·AC7)
// 콜백이 이메일 확인 대기 쿠키(oauth_email, 10분)를 심고 여기로 보낸다. 이메일은 쿠키가 정한다(화면에서 바꾸지 않는다)
//   열리면 값을 읽고, 같은 네이버 계정으로 코드를 이미 맞혔으면(next=SIGN_UP) 닉네임 화면으로, 아니면 코드를 한 번 보낸다
//   코드 칸·남은 시간·다시 받기·오류 안내는 019 이메일 인증 단계(email-code-step)와 같은 문구·규칙이다
//   맞으면 그 이메일의 주인으로 다음 화면이 정해진다: 없으면 닉네임 화면, 연동할 수 있는 회원이면 연동 화면
// 메뉴로 여는 화면이 아니라 프로그램이 아니다 (spec FR-014). 주소에는 이메일·코드를 넣지 않는다
const NEXT_PATHS: Record<SocialEmailNext, string> = { SIGN_UP: "/sign-up/nickname", LINK: "/sign-in/link" }
// 이 화면에서 더 할 것이 없는 오류: 쿠키 없음·만료(A009), 그 이메일의 회원에 연동할 수 없음(A015)·정지 중(A405·A406)
const RESTART_CODES = new Set(["A009", "A015", "A405", "A406"])
const SERVER_ERRORS = new Set(["S001", NETWORK_ERROR])
const NAVER = "naver"

type Sent = { expiresAt: number; resendAt: number }

function withNext(path: string): string {
  const next = currentNextPath()
  return next ? `${path}?next=${encodeURIComponent(next)}` : path
}

export default function VerifyEmailPage() {
  const router = useRouter()
  const t = useTranslations("verifyEmail")
  const tAuth = useTranslations("emailAuth")
  const tSuspension = useTranslations("suspension")
  const suspendedText = useSuspendedText()
  const { describeError } = useErrorMessages()
  const [done, setDone] = useState(false)
  const signedIn = useRedirectIfSignedIn(!done)
  const pending = useQuery({ queryKey: ["oauth", "emailPending"], queryFn: api.v1.oauth.emailPending, retry: false })
  const [sent, setSent] = useState<Sent>()
  const [now, setNow] = useState(() => Date.now())
  const [code, setCode] = useState("")
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<{ message: string; code: string }>()
  // 화면이 열릴 때 한 번만 보낸다 (React 개발 모드의 두 번 실행에도)
  const requested = useRef(false)

  const messageOf = useCallback(
    (apiError: ApiError): string => {
      const details = apiError.details
      switch (apiError.code) {
        case "A009":
          return t("restart")
        case "A015":
          return t("emailInUse")
        case "A504":
          return t("mailDisabled")
        case "A405": {
          const { until, supportEmail } = suspendedDetails(details)
          return suspendedText(until, supportEmail)
        }
        case "A406":
          return tSuspension("linkReadOnly")
        case "B501":
          return tAuth("codeMismatch", { remaining: Number(details.remainingAttempts ?? 0) })
        case "B502":
          return tAuth("codeExpired")
        case "B503":
          return tAuth("codeLocked")
        case "B504":
          return tAuth("resendTooSoon", { seconds: Number(details.retryAfterSeconds ?? 0) })
        case "B505":
          return tAuth("sendLimit")
        default:
          return SERVER_ERRORS.has(apiError.code) ? tAuth("serverError") : describeError(apiError).message
      }
    },
    [t, tAuth, tSuspension, suspendedText, describeError],
  )

  const send = useCallback(async () => {
    setError(undefined)
    setBusy(true)
    try {
      const result = await api.v1.oauth.requestEmailCode()
      const at = Date.now()
      setNow(at)
      setCode("")
      setSent({ expiresAt: at + result.expiresInSeconds * 1000, resendAt: at + result.resendAfterSeconds * 1000 })
    } catch (caught) {
      const apiError = toApiError(caught)
      if (apiError.code === "B504") {
        // 서버가 알려 준 초까지 다시 받기 단추를 끈다. 앞서 받은 코드는 아직 쓸 수 있다
        const at = Date.now()
        setNow(at)
        setSent((prev) => ({
          expiresAt: prev?.expiresAt ?? at + 10 * 60 * 1000,
          resendAt: at + Number(apiError.details.retryAfterSeconds ?? 0) * 1000,
        }))
      }
      setError({ message: messageOf(apiError), code: apiError.code })
    } finally {
      setBusy(false)
    }
  }, [messageOf])

  useEffect(() => {
    if (!pending.data || requested.current) return
    if (pending.data.next === "SIGN_UP") {
      // 코드를 이미 맞혔다. 30분 안이면 코드 없이 닉네임 화면으로 (US1-AC8)
      requested.current = true
      router.replace(withNext(NEXT_PATHS.SIGN_UP))
      return
    }
    // 화면이 그려진 뒤 보낸다. 개발 모드에서 효과가 두 번 돌아도 앞의 예약은 정리돼 한 번만 보낸다
    const timer = setTimeout(() => {
      requested.current = true
      void send()
    }, 0)
    return () => clearTimeout(timer)
  }, [pending.data, router, send])

  // 코드를 보낸 뒤 1초마다 남은 시간·다시 받기 남은 초를 새로 그린다
  useEffect(() => {
    if (!sent) return
    const timer = setInterval(() => setNow(Date.now()), 1000)
    return () => clearInterval(timer)
  }, [sent])

  const verify = async () => {
    if (!CODE_PATTERN.test(code)) {
      setError({ message: tAuth("codeInvalid"), code: "V001" })
      return
    }
    setError(undefined)
    setBusy(true)
    try {
      const result = await api.v1.oauth.verifyEmailCode(code)
      setDone(true)
      router.replace(withNext(NEXT_PATHS[result.next]))
    } catch (caught) {
      const apiError = toApiError(caught)
      setError({ message: messageOf(apiError), code: apiError.code })
      if (apiError.code !== "B501") setCode("")
      // 만료(B502)·여러 번 틀림(B503)이면 이 코드는 끝났다. 다시 받기 단추를 바로 켠다
      if ((apiError.code === "B502" || apiError.code === "B503") && sent) {
        const at = Date.now()
        setNow(at)
        setSent({ ...sent, resendAt: at })
      }
    } finally {
      setBusy(false)
    }
  }

  if (signedIn && !done) return null

  const remainingSeconds = sent ? Math.max(0, Math.ceil((sent.expiresAt - now) / 1000)) : 0
  const resendSeconds = sent ? Math.max(0, Math.ceil((sent.resendAt - now) / 1000)) : 0
  const minutes = Math.floor(remainingSeconds / 60)
  const seconds = String(remainingSeconds % 60).padStart(2, "0")
  const needsNewCode =
    (sent !== undefined && remainingSeconds === 0) || error?.code === "B502" || error?.code === "B503"
  const pendingError = pending.error ? toApiError(pending.error) : undefined
  const shownError = error ?? (pendingError ? { message: messageOf(pendingError), code: pendingError.code } : undefined)
  const restart = shownError !== undefined && RESTART_CODES.has(shownError.code)
  const email = pending.data?.email

  return (
    <Card className="w-full max-w-sm">
      <CardHeader>
        <CardTitle>
          <h1 className="break-keep">{t("title")}</h1>
        </CardTitle>
        <CardDescription className="break-keep">{t("description")}</CardDescription>
      </CardHeader>
      <CardContent>
        <form
          noValidate
          onSubmit={(event) => {
            event.preventDefault()
            void verify()
          }}
        >
          <FieldGroup>
            {shownError && (
              <Alert variant="destructive">
                <AlertDescription className="[overflow-wrap:anywhere] break-keep">
                  {shownError.message}
                  {restart && (
                    <Link href="/sign-in" className="ml-1 underline">
                      {t("backToSignIn")}
                    </Link>
                  )}
                </AlertDescription>
              </Alert>
            )}
            {email && !restart && (
              <>
                <p role="status" className="text-sm break-all text-muted-foreground">
                  {sent ? t("sent", { email }) : <strong className="text-foreground">{email}</strong>}
                </p>
                <Field data-invalid={error?.code === "B501" || error?.code === "V001"}>
                  <FieldLabel htmlFor="code">{tAuth("code")}</FieldLabel>
                  <InputOTP
                    id="code"
                    maxLength={6}
                    inputMode="numeric"
                    pattern="^[0-9]*$"
                    autoComplete="one-time-code"
                    value={code}
                    onChange={setCode}
                    disabled={!sent || needsNewCode}
                    aria-describedby="code-help"
                  >
                    <InputOTPGroup>
                      {Array.from({ length: 6 }, (_, index) => (
                        <InputOTPSlot key={index} index={index} />
                      ))}
                    </InputOTPGroup>
                  </InputOTP>
                  <FieldDescription id="code-help">
                    {tAuth("codeHelp")}
                    {sent && (
                      <>
                        {" · "}
                        <span aria-live="off">{tAuth("remaining", { time: `${minutes}:${seconds}` })}</span>
                      </>
                    )}
                  </FieldDescription>
                </Field>
                <Button type="submit" disabled={busy || !sent || needsNewCode || code.length !== 6}>
                  {tAuth("verify")}
                </Button>
                <Button
                  type="button"
                  variant="outline"
                  disabled={busy || resendSeconds > 0}
                  onClick={() => void send()}
                >
                  {resendSeconds > 0 ? tAuth("resendIn", { seconds: resendSeconds }) : tAuth("resendCode")}
                </Button>
                <p className="text-sm text-muted-foreground">{tAuth("spamHint")}</p>
                <details className="text-sm">
                  <summary className="cursor-pointer underline-offset-4 hover:underline">{t("cantReceive")}</summary>
                  <p className="mt-2 break-keep text-muted-foreground">{t("cantReceiveHelp")}</p>
                  <p className="mt-2 flex flex-wrap gap-x-4 gap-y-1">
                    <button
                      type="button"
                      className="underline"
                      onClick={() => window.location.assign(api.v1.oauth.authorizePath(NAVER, currentNextPath()))}
                    >
                      {t("restartNaver")}
                    </button>
                    <Link href="/sign-up" className="underline">
                      {t("otherSignUp")}
                    </Link>
                  </p>
                </details>
              </>
            )}
          </FieldGroup>
        </form>
        <p className="mt-4 text-center text-sm">
          <Link href="/sign-in" className="underline underline-offset-4">
            {t("cancel")}
          </Link>
        </p>
      </CardContent>
    </Card>
  )
}
