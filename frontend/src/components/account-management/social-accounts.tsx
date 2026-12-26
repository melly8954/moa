"use client"

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { usePathname, useRouter, useSearchParams } from "next/navigation"
import { useTranslations } from "next-intl"
import { Suspense, useEffect, useRef, useState } from "react"
import { toast } from "sonner"
import { api } from "@/api"
import { toApiError } from "@/api/error"
import { confirm } from "@/components/kit/confirm-dialog"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { SettingsRow } from "@/components/settings/settings-row"
import { useSuspension } from "@/components/suspension/suspension-banner"
import { Button } from "@/components/ui/button"
import type { SocialAccountProvider } from "@/types/social-accounts"

// moa 010 US5: 계정 관리 항목 "소셜 계정". 020(2026-12-06)부터 설정 계정 칸의 줄로 그린다(제공자마다 한 줄, 오른쪽 연결·해제)
//   원래: 계정 관리 탭의 첫 항목 (specs/010-social-login FR-006, contracts/users-me-and-screens.md, 결정 D1·D9·D14)
//   켜진 제공자마다 한 줄. 연결 안 됨 → "연결"(로그인한 POST로 시작해 받은 주소로 이동), 연결됨 → 이메일과 "해제"
//   비밀번호가 없고 연결이 하나뿐이면 해제 대신 "유일한 로그인 수단" 안내 (US5-AC6)
//   제공자에서 돌아오면 ?socialLink=confirm → 로그인한 POST complete로 마친다(시작한 회원과 같아야 연결, US5-AC11). 그 밖의 값은 안내
//   목록을 못 읽으면 항목을 그리지 않는다 (탈퇴 영역은 그대로)
const RESULTS = ["failed", "inUse", "emailInUse", "emailUnverified", "notAllowed"] as const
type Result = (typeof RESULTS)[number]
const QUERY_KEY = ["users", "me", "socialAccounts"]
// 계정 칸에 늘 보이는 제공자 차례 (로그인 화면 단추와 같은 차례, specs/020-ui-foundation FR-009).
//   서버에서 꺼진 제공자도 줄은 보이고 "지금은 연결할 수 없어요"라고 알린다 (2026-12-06 사용자 결정: 계정 칸에 소셜 계정이 늘 있어야 한다)
const PROVIDERS = ["google", "naver"] as const

function toProvider(pathValue: string): SocialAccountProvider {
  return pathValue.toUpperCase() as SocialAccountProvider
}

export function SocialAccountsItem() {
  return (
    <Suspense fallback={null}>
      <SocialAccountsSection />
    </Suspense>
  )
}

function SocialAccountsSection() {
  const t = useTranslations("socialAccounts")
  const queryClient = useQueryClient()
  const accounts = useQuery({ queryKey: QUERY_KEY, queryFn: api.v1.socialAccounts.list, retry: false })
  const providers = useQuery({ queryKey: ["oauth", "providers"], queryFn: api.v1.oauth.providers, retry: false })
  const [notice, setNotice] = useState<string>()
  useConnectResult(setNotice)
  // moa 021: 정지 중이면 "연결"을 끄고 이유를 보인다. "해제"는 그대로 (specs/021-member-suspension P7, US5-AC3)
  const suspended = !!useSuspension().data

  const start = useMutation({
    mutationFn: (provider: string) => api.v1.socialAccounts.start(provider),
    onSuccess: ({ authorizeUrl }) => window.location.assign(authorizeUrl),
    onError: (error) => setNotice(errorText(t, toApiError(error).code)),
  })
  const disconnect = useMutation({
    mutationFn: (provider: string) => api.v1.socialAccounts.disconnect(provider),
    onSuccess: () => {
      toast.success(t("disconnected"))
      void queryClient.invalidateQueries({ queryKey: QUERY_KEY })
    },
    onError: (error) => setNotice(errorText(t, toApiError(error).code)),
  })

  if (!accounts.data || !providers.data) return null
  const linked = accounts.data.accounts
  const lastMethod = !accounts.data.hasPassword && linked.length <= 1

  const askDisconnect = async (pathValue: string, name: string) => {
    const ok = await confirm({
      title: t("disconnectTitle", { provider: name }),
      description: t("disconnectDescription"),
      confirmLabel: t("disconnect"),
      destructive: true,
    })
    if (ok) disconnect.mutate(pathValue)
  }

  return (
    <>
      {notice && (
        <li className="px-4 py-3">
          <Alert>
            <AlertDescription className="break-keep">{notice}</AlertDescription>
          </Alert>
        </li>
      )}
      {PROVIDERS.map((pathValue) => {
        const enabled = providers.data.providers.includes(pathValue)
        const provider = toProvider(pathValue)
        const name = t(`providers.${provider}`)
        const account = linked.find((item) => item.provider === provider)
        return (
          <SettingsRow
            key={pathValue}
            title={
              <span className="flex items-center gap-2">
                {/* 로그인 단추와 같은 공식 로고 파일 (design-system.md 6.5). 이름이 옆에 있어 꾸밈 */}
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img src={`/brands/${pathValue}.svg`} alt="" className="size-5 shrink-0" />
                {t("rowTitle", { provider: name })}
              </span>
            }
            description={
              <>
                {account && <i aria-hidden className="mr-1.5 inline-block size-2 rounded-full bg-success" />}
                {account
                  ? // moa 022: 이메일 제공에 동의하지 않은 네이버는 이메일 없이 연결된다 (specs/022-naver-login US5-AC5)
                    account.email
                    ? t("connectedAs", { email: account.email })
                    : t("connected")
                  : !enabled
                    ? t("unavailable")
                    : suspended
                      ? t("suspendedConnect")
                      : t("notConnected")}
                {account && lastMethod && <span className="block text-xs">{t("lastMethod")}</span>}
              </>
            }
            control={
              account ? (
                <Button
                  variant="outline"
                  disabled={lastMethod || disconnect.isPending}
                  aria-label={t("disconnectAria", { provider: name })}
                  onClick={() => void askDisconnect(pathValue, name)}
                >
                  {t("disconnect")}
                </Button>
              ) : enabled ? (
                <Button
                  disabled={start.isPending || suspended}
                  aria-label={t("connectAria", { provider: name })}
                  onClick={() => start.mutate(pathValue)}
                >
                  {t("connect")}
                </Button>
              ) : undefined
            }
          />
        )
      })}
    </>
  )
}

// 제공자에서 돌아온 결과(?socialLink=…&provider=…). confirm이면 로그인한 POST로 마치고, 주소의 쿼리를 지운다
function useConnectResult(setNotice: (notice: string | undefined) => void) {
  const t = useTranslations("socialAccounts")
  const params = useSearchParams()
  const router = useRouter()
  const pathname = usePathname()
  const queryClient = useQueryClient()
  const handled = useRef(false)
  const result = params.get("socialLink")
  const provider = params.get("provider")

  useEffect(() => {
    if (!result || handled.current) return
    handled.current = true
    router.replace(pathname)
    if (result === "confirm" && provider) {
      api.v1.socialAccounts
        .complete(provider)
        .then(async (accounts) => {
          // 먼저 떠 있던 목록 요청이 늦게 끝나 덮어쓰지 않게 멈추고, 마친 결과(최신 목록)를 넣는다
          await queryClient.cancelQueries({ queryKey: QUERY_KEY })
          queryClient.setQueryData(QUERY_KEY, accounts)
          toast.success(t("linked"))
        })
        .catch((error: unknown) => setNotice(errorText(t, toApiError(error).code)))
      return
    }
    if ((RESULTS as readonly string[]).includes(result)) setNotice(t(`results.${result as Result}`))
  }, [result, provider, router, pathname, queryClient, setNotice, t])
}

function errorText(t: ReturnType<typeof useTranslations<"socialAccounts">>, code: string) {
  // moa 021: 읽기 전용 정지 중이라 연결할 수 없다 (마침 POST, specs/021-member-suspension P7)
  if (code === "A406") return t("suspendedConnect")
  if (code === "A012") return t("results.inUse")
  if (code === "A015") return t("results.emailInUse")
  if (code === "A010") return t("results.notAllowed")
  if (code === "A013") return t("lastMethod")
  return t("results.failed")
}
