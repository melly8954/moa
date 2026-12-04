"use client"

import { useSearchParams } from "next/navigation"
import { useTranslations } from "next-intl"
import { Alert, AlertDescription } from "@/components/ui/alert"

// moa: 비밀번호를 재설정한 뒤 로그인 화면의 안내 (specs/019-basic-signup US3-AC4, contracts/screens.md)
// 찾기 화면이 /sign-in?reset=done으로 보낸다. 쿼리가 없으면 아무것도 보이지 않는다
// useSearchParams를 쓰므로 부르는 쪽이 <Suspense>로 감싼다 (Next 16 정적 렌더링)
export function ResetDoneNotice() {
  const reset = useSearchParams().get("reset")
  const t = useTranslations("emailAuth.signInNotice")
  if (reset !== "done") return null
  return (
    <Alert role="status">
      <AlertDescription>{t("resetDone")}</AlertDescription>
    </Alert>
  )
}
