"use client"

import { useQuery } from "@tanstack/react-query"
import { useSearchParams } from "next/navigation"
import { useTranslations } from "next-intl"
import { api } from "@/api"
import { useSuspendedText } from "@/components/suspension/suspended-text"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import { currentNextPath } from "@/lib/next-path"

// moa: 소셜 로그인 실패 안내 (specs/010-social-login US3, contracts 콜백 표)
// moa 018: purgePending은 탈퇴하고 복구 기간이 지난 회원 (specs/018-member-withdrawal US2-AC9)
// moa 018: deletedByAdmin은 관리자가 지운 지 30일 안의 회원. 운영 이메일을 공개 API로 읽어 함께 보인다 (US5-AC11, FR-025)
// 콜백이 /sign-in?oauthError=<코드>로 보낸다. 쿼리가 없거나 모르는 값이면 아무것도 보이지 않는다 (취소는 쿼리 없음, US3-AC1)
// useSearchParams를 쓰므로 부르는 쪽이 <Suspense>로 감싼다 (Next 16 정적 렌더링)
const CODES = ["failed", "locked", "disabled", "emailUnverified", "emailInUse", "purgePending"] as const
type OAuthErrorCode = (typeof CODES)[number]
const DELETED_BY_ADMIN = "deletedByAdmin"
// moa 021: 연결된 회원이 접속 차단 정지 중. suspendedUntil이 없으면 영구 (specs/021-member-suspension P5, contracts 콜백 표)
const SUSPENDED = "suspended"
// moa 022: 네이버 이메일 제공에 동의하지 않았다. "다시 동의하기"로 재동의를 요청한다 (specs/022-naver-login US4-AC1·AC2)
//   provider는 콜백이 붙인 제공자 경로 값. 영문 소문자가 아니면 단추를 그리지 않는다
const EMAIL_CONSENT = "emailConsent"
const PROVIDER_PATTERN = /^[a-z]+$/

function isOAuthErrorCode(value: string | null): value is OAuthErrorCode {
  return value !== null && (CODES as readonly string[]).includes(value)
}

export function OAuthErrorAlert() {
  const code = useSearchParams().get("oauthError")
  const t = useTranslations("signIn.oauthError")
  if (code === DELETED_BY_ADMIN) return <DeletedByAdminAlert />
  if (code === SUSPENDED) return <SuspendedAlert />
  if (code === EMAIL_CONSENT) return <EmailConsentAlert />
  if (!isOAuthErrorCode(code)) return null
  return (
    <Alert variant="destructive">
      <AlertDescription>{t(code)}</AlertDescription>
    </Alert>
  )
}

function DeletedByAdminAlert() {
  const t = useTranslations("signIn")
  const contact = useQuery({ queryKey: ["auth", "supportContact"], queryFn: api.v1.auth.supportContact })
  const email = contact.data?.email
  return (
    <Alert variant="destructive">
      <AlertDescription className="[overflow-wrap:anywhere] break-keep">
        {email ? t("deletedByAdmin", { email }) : t("deletedByAdminNoContact")}
      </AlertDescription>
    </Alert>
  )
}

function EmailConsentAlert() {
  const provider = useSearchParams().get("provider")
  const t = useTranslations("signIn")
  const reconsent = () => {
    if (provider) window.location.assign(api.v1.oauth.authorizePath(provider, currentNextPath(), true))
  }
  return (
    <Alert variant="destructive">
      <AlertDescription className="flex flex-col items-start gap-2 break-keep">
        {t("oauthError.emailConsent")}
        {provider && PROVIDER_PATTERN.test(provider) && (
          <Button type="button" variant="outline" size="sm" onClick={reconsent}>
            {t("reconsent")}
          </Button>
        )}
      </AlertDescription>
    </Alert>
  )
}

function SuspendedAlert() {
  const until = useSearchParams().get("suspendedUntil")
  const suspendedText = useSuspendedText()
  const contact = useQuery({ queryKey: ["auth", "supportContact"], queryFn: api.v1.auth.supportContact })
  return (
    <Alert variant="destructive">
      <AlertDescription className="[overflow-wrap:anywhere] break-keep">
        {suspendedText(until, contact.data?.email)}
      </AlertDescription>
    </Alert>
  )
}
