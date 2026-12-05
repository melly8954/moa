"use client"

import { useQuery } from "@tanstack/react-query"
import { useSearchParams } from "next/navigation"
import { useTranslations } from "next-intl"
import { api } from "@/api"
import { Alert, AlertDescription } from "@/components/ui/alert"

// moa: 소셜 로그인 실패 안내 (specs/010-social-login US3, contracts 콜백 표)
// moa 018: purgePending은 탈퇴하고 복구 기간이 지난 회원 (specs/018-member-withdrawal US2-AC9)
// moa 018: deletedByAdmin은 관리자가 지운 지 30일 안의 회원. 운영 이메일을 공개 API로 읽어 함께 보인다 (US5-AC11, FR-025)
// 콜백이 /sign-in?oauthError=<코드>로 보낸다. 쿼리가 없거나 모르는 값이면 아무것도 보이지 않는다 (취소는 쿼리 없음, US3-AC1)
// useSearchParams를 쓰므로 부르는 쪽이 <Suspense>로 감싼다 (Next 16 정적 렌더링)
const CODES = ["failed", "locked", "disabled", "emailUnverified", "emailInUse", "purgePending"] as const
type OAuthErrorCode = (typeof CODES)[number]
const DELETED_BY_ADMIN = "deletedByAdmin"

function isOAuthErrorCode(value: string | null): value is OAuthErrorCode {
  return value !== null && (CODES as readonly string[]).includes(value)
}

export function OAuthErrorAlert() {
  const code = useSearchParams().get("oauthError")
  const t = useTranslations("signIn.oauthError")
  if (code === DELETED_BY_ADMIN) return <DeletedByAdminAlert />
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
