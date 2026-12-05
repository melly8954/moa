"use client"

import { useTranslations } from "next-intl"
import { useEffect, useState } from "react"
import { type ApiError, NETWORK_ERROR, toApiError } from "@/api/error"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import { Field, FieldDescription, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field"
import { Input } from "@/components/ui/input"
import { InputOTP, InputOTPGroup, InputOTPSlot } from "@/components/ui/input-otp"
import { useFieldErrorText } from "@/i18n/field-error"
import { useErrorMessages } from "@/lib/error-messages"
import { CODE_PATTERN, emailSchema } from "@/lib/schemas/email-sign-up"
import type { EmailCodeRequested } from "@/types/email-auth"

// moa: 이메일 인증 단계 (specs/019-basic-signup contracts/screens.md, US1-AC2·AC3, US2). 가입(/sign-up)·찾기(/sign-in/find)가 함께 쓴다
//   이메일 → 코드 받기 → 6칸 코드. 남은 시간(10:00부터), 다시 받기(60초 동안 꺼짐, 남은 초), 늘 보이는 스팸함 안내
//   B501(남은 횟수)·B502(만료, 다시 받기)·B503(여러 번 틀림)·B504(간격)·B505(한도) 안내. 그 밖의 오류 뒤에 붙일 것은 errorExtra로 받는다
//   보내는 중·확인 중에는 단추를 끈다. 주소에는 이메일·코드를 넣지 않는다
type Props<T> = {
  requestCode: (email: string) => Promise<EmailCodeRequested>
  verifyCode: (email: string, code: string) => Promise<T>
  onVerified: (result: T, email: string) => void
  // 코드를 보낸 뒤 보일 안내 (가입: "{email}로 보냈어요", 찾기: "가입된 이메일이면 보냈어요")
  sentMessage: (email: string) => string
  errorExtra?: (code: string) => React.ReactNode
}

type Sent = { email: string; expiresAt: number; resendAt: number }

const SERVER_ERRORS = new Set(["S001", NETWORK_ERROR])

export function EmailCodeStep<T>({ requestCode, verifyCode, onVerified, sentMessage, errorExtra }: Props<T>) {
  const t = useTranslations("emailAuth")
  const fieldErrorText = useFieldErrorText()
  const { describeError } = useErrorMessages()
  const [email, setEmail] = useState("")
  const [emailError, setEmailError] = useState<string>()
  const [code, setCode] = useState("")
  const [sent, setSent] = useState<Sent>()
  // "이메일 바꾸기" 전에 보낸 것. 같은 이메일로 돌아와 B504를 받으면 그 코드 단계로 되돌린다
  const [previous, setPrevious] = useState<Sent>()
  const [now, setNow] = useState(() => Date.now())
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<{ message: string; code: string }>()

  // 코드를 보낸 뒤 1초마다 남은 시간·다시 받기 남은 초를 새로 그린다
  useEffect(() => {
    if (!sent) return
    const timer = setInterval(() => setNow(Date.now()), 1000)
    return () => clearInterval(timer)
  }, [sent])

  const remainingSeconds = sent ? Math.max(0, Math.ceil((sent.expiresAt - now) / 1000)) : 0
  const resendSeconds = sent ? Math.max(0, Math.ceil((sent.resendAt - now) / 1000)) : 0
  const expired = sent !== undefined && remainingSeconds === 0

  const messageOf = (apiError: ApiError): string => {
    const details = apiError.details
    switch (apiError.code) {
      case "B501":
        return t("codeMismatch", { remaining: Number(details.remainingAttempts ?? 0) })
      case "B502":
        return t("codeExpired")
      case "B503":
        return t("codeLocked")
      case "B504":
        return t("resendTooSoon", { seconds: Number(details.retryAfterSeconds ?? 0) })
      case "B505":
        return t("sendLimit")
      default:
        return SERVER_ERRORS.has(apiError.code) ? t("serverError") : describeError(apiError).message
    }
  }

  const send = async () => {
    const parsed = emailSchema.safeParse({ email: sent?.email ?? email })
    if (!parsed.success) {
      setEmailError(parsed.error.issues[0]?.message)
      return
    }
    const target = parsed.data.email
    setEmailError(undefined)
    setError(undefined)
    setBusy(true)
    try {
      const requested = await requestCode(target)
      const at = Date.now()
      setNow(at)
      setCode("")
      setSent({
        email: target,
        expiresAt: at + requested.expiresInSeconds * 1000,
        resendAt: at + requested.resendAfterSeconds * 1000,
      })
    } catch (caught) {
      const apiError = toApiError(caught)
      if (apiError.code === "V001") {
        setEmailError("emailAuth.emailInvalid")
        return
      }
      const base = sent ?? (previous?.email === target ? previous : undefined)
      if (apiError.code === "B504" && base) {
        // 서버가 알려 준 초까지 다시 받기 단추를 끈다 (US2-AC2, T031). 앞서 받은 코드는 아직 쓸 수 있다
        // 같은 시각을 써야 남은 초가 서버 값보다 1 크게 보이지 않는다
        const at = Date.now()
        setNow(at)
        setSent({ ...base, resendAt: at + Number(apiError.details.retryAfterSeconds ?? 0) * 1000 })
      }
      setError({ message: messageOf(apiError), code: apiError.code })
    } finally {
      setBusy(false)
    }
  }

  const verify = async () => {
    if (!sent || !CODE_PATTERN.test(code)) {
      setError({ message: t("codeInvalid"), code: "V001" })
      return
    }
    setError(undefined)
    setBusy(true)
    try {
      onVerified(await verifyCode(sent.email, code), sent.email)
    } catch (caught) {
      const apiError = toApiError(caught)
      setError({ message: messageOf(apiError), code: apiError.code })
      if (apiError.code !== "B501") setCode("")
      // 만료(B502)·여러 번 틀림(B503)이면 이 코드는 끝났다. 다시 받기 단추를 바로 켠다 (US2-AC1, T031)
      if (apiError.code === "B502" || apiError.code === "B503") {
        const at = Date.now()
        setNow(at)
        setSent({ ...sent, resendAt: at })
      }
    } finally {
      setBusy(false)
    }
  }

  const changeEmail = () => {
    setPrevious(sent)
    setSent(undefined)
    setCode("")
    setError(undefined)
  }

  const minutes = Math.floor(remainingSeconds / 60)
  const seconds = String(remainingSeconds % 60).padStart(2, "0")
  // 새 코드를 받아야 하는 상태: 만료(B502·시간 지남), 여러 번 틀림(B503)
  const needsNewCode = expired || error?.code === "B502" || error?.code === "B503"

  return (
    <form
      noValidate
      onSubmit={(event) => {
        event.preventDefault()
        void (sent ? verify() : send())
      }}
    >
      <FieldGroup>
        {error && (
          <Alert variant="destructive">
            <AlertDescription>
              {error.message}
              {errorExtra?.(error.code)}
            </AlertDescription>
          </Alert>
        )}
        <Field data-invalid={!!emailError}>
          <FieldLabel htmlFor="email">{t("email")}</FieldLabel>
          <Input
            id="email"
            type="email"
            autoComplete="email"
            inputMode="email"
            maxLength={254}
            value={sent?.email ?? email}
            onChange={(event) => setEmail(event.target.value)}
            readOnly={!!sent}
            aria-invalid={!!emailError}
            aria-describedby={emailError ? "email-error" : undefined}
          />
          {emailError && (
            <FieldError id="email-error" errors={fieldErrorText({ type: "validate", message: emailError })} />
          )}
        </Field>
        {!sent && (
          <Button type="submit" disabled={busy}>
            {t("requestCode")}
          </Button>
        )}
        {sent && (
          <>
            <p role="status" className="text-sm break-all text-muted-foreground">
              {sentMessage(sent.email)}
            </p>
            <Field data-invalid={error?.code === "B501" || error?.code === "V001"}>
              <FieldLabel htmlFor="code">{t("code")}</FieldLabel>
              <InputOTP
                id="code"
                maxLength={6}
                inputMode="numeric"
                pattern="^[0-9]*$"
                autoComplete="one-time-code"
                value={code}
                onChange={setCode}
                disabled={needsNewCode}
                aria-describedby="code-help"
              >
                <InputOTPGroup>
                  {Array.from({ length: 6 }, (_, index) => (
                    <InputOTPSlot key={index} index={index} />
                  ))}
                </InputOTPGroup>
              </InputOTP>
              <FieldDescription id="code-help">
                {t("codeHelp")} · <span aria-live="off">{t("remaining", { time: `${minutes}:${seconds}` })}</span>
              </FieldDescription>
            </Field>
            <Button type="submit" disabled={busy || needsNewCode || code.length !== 6}>
              {t("verify")}
            </Button>
            <div className="flex flex-wrap gap-2">
              <Button
                type="button"
                variant="outline"
                className="flex-1"
                disabled={busy || resendSeconds > 0}
                onClick={() => void send()}
              >
                {resendSeconds > 0 ? t("resendIn", { seconds: resendSeconds }) : t("resendCode")}
              </Button>
              <Button type="button" variant="ghost" className="flex-1" disabled={busy} onClick={changeEmail}>
                {t("changeEmail")}
              </Button>
            </div>
          </>
        )}
        <p className="text-sm text-muted-foreground">{t("spamHint")}</p>
      </FieldGroup>
    </form>
  )
}
