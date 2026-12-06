"use client"

import { useTranslations } from "next-intl"
import { QueryState } from "@/components/kit/query-state"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { useMe } from "@/lib/me"

// moa: 마이페이지의 머리·권한 확인 (specs/018-member-withdrawal research R10, specs/009-mypage FR-016)
//   020(2026-12-06): "계정 관리" 탭은 설정 화면으로 옮겨 탭이 없다. 화면 폭은 셸의 넓은 폭을 그대로 쓴다 (FR-005, FR-026)
//   관리자 계정(mypageAllowed 거짓)은 권한 없음 안내만 보이고 children을 그리지 않는다 (children 안의 API도 부르지 않는다)
export function MypageFrame({ children }: { children: React.ReactNode }) {
  const t = useTranslations("profile")
  const me = useMe()

  return (
    <Card className="w-full">
      <CardHeader>
        <CardTitle>
          <h1>{t("title")}</h1>
        </CardTitle>
      </CardHeader>
      <CardContent>
        <QueryState query={me}>
          {(m) =>
            m.mypageAllowed ? (
              children
            ) : (
              <Alert variant="destructive" role="alert">
                <AlertDescription>{t("noAccess")}</AlertDescription>
              </Alert>
            )
          }
        </QueryState>
      </CardContent>
    </Card>
  )
}
