"use client"

import { useQuery } from "@tanstack/react-query"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { api } from "@/api"
import { Button } from "@/components/ui/button"
import { Spinner } from "@/components/ui/spinner"
import { currentNextPath } from "@/lib/next-path"
import { cn } from "@/lib/utils"

// 소셜 로그인 단추 (moa: specs/020-ui-foundation FR-009, design-system.md 6.4절 "소셜 단추 규칙", specs/010-social-login FR-001)
//   순서는 Google, 네이버(moa 022). Discord 로그인은 없앴다(010 Session 2026-12-10). 서버가 설정됐다고 알려 준 제공자만 그린다(빈자리 없음). 목록을 못 받으면 아무것도 그리지 않는다
//   로고는 제공자 공식 파일(public/brands/<제공자>.svg, 사람이 넣는다, research R14). 파일이 없으면 로고 자리를 숨기고 글자만 보인다
//   누르면 진행 중 표시를 하고 다시 눌리지 않게 막은 뒤 인가 주소로 문서 이동한다
const ORDER = ["google", "naver"] as const
type Provider = (typeof ORDER)[number]

const STYLE: Record<Provider, string> = {
  // Google 브랜드 지침의 Light·Dark 테마. 글자는 Google Sans Medium 14/20 (font-google, 이 단추에만)
  google: "font-google border border-google-border bg-google text-google-foreground hover:bg-google/90",
  // moa 022: 네이버 로그인 버튼 가이드 "화이트 배경" (specs/022-naver-login plan Q6)
  naver: "border border-naver-border bg-naver text-naver-foreground hover:bg-naver/90",
}

// after: 단추가 하나라도 있을 때만 단추 아래에 그린다 (로그인 폼의 "또는" 구분선)
export function SocialButtons({ className, after }: { className?: string; after?: React.ReactNode }) {
  const t = useTranslations("signIn.continueWith")
  const providers = useQuery({ queryKey: ["oauth", "providers"], queryFn: api.v1.oauth.providers })
  const [pending, setPending] = useState<Provider>()
  const [missingLogo, setMissingLogo] = useState<Partial<Record<Provider, boolean>>>({})
  const shown = ORDER.filter((provider) => providers.data?.providers.includes(provider))
  if (shown.length === 0) return null

  const start = (provider: Provider) => {
    if (pending) return
    setPending(provider)
    window.location.assign(api.v1.oauth.authorizePath(provider, currentNextPath()))
  }

  return (
    <>
      <div className={cn("flex flex-col gap-3", className)}>
        {shown.map((provider) => (
          <Button
            key={provider}
            type="button"
            disabled={pending !== undefined}
            aria-busy={pending === provider || undefined}
            onClick={() => start(provider)}
            className={cn("relative h-10 w-full gap-2.5 rounded-full px-3 text-sm font-medium", STYLE[provider])}
          >
            <span aria-hidden className="absolute left-3 flex size-5 items-center justify-center">
              {pending === provider ? (
                <Spinner className="size-5" />
              ) : (
                !missingLogo[provider] && (
                  // 공식 로고 파일을 그대로 쓴다(색을 바꾸지 않는다). 글자가 이름을 말하므로 꾸밈
                  // eslint-disable-next-line @next/next/no-img-element
                  <img
                    src={`/brands/${provider}.svg`}
                    alt=""
                    className="size-5"
                    onError={() => setMissingLogo((prev) => ({ ...prev, [provider]: true }))}
                  />
                )
              )}
            </span>
            {t(provider)}
          </Button>
        ))}
      </div>
      {after}
    </>
  )
}
