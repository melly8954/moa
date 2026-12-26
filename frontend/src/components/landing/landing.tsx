import { useTranslations } from "next-intl"
import { SignInForm } from "@/components/auth/sign-in-form"
import { LegalFooter } from "@/components/legal/legal-footer"
import { LinkButton } from "@/components/kit/link-button"
import { Seats } from "@/components/party/seats"
import { SITE } from "@/lib/site"

// 랜딩: 로그인하지 않은 사람이 보는 유일한 사용자 화면 (moa: specs/020-ui-foundation FR-025, design-system.md 6.6절, 2026-12-06)
//   1024px 이상: 로그인 판과 소개 판을 같은 바탕에 선 없이 나란히 둔다. 화면은 한 화면 높이로 고정하고 소개 판만 따로 스크롤한다 (2026-12-06)
//     소개가 길어져도 로그인 판은 움직이지 않는다
//     두 판의 경계(사이 간격의 가운데)는 화면 폭의 45%. 로그인 판은 왼쪽 칸의 오른쪽 끝, 소개 글은 오른쪽 칸의 왼쪽 끝에 붙고 사이는 3rem(48px)
//     푸터 줄은 로그인 판 맨 아래 가운데, 선 없음
//   1023px 이하: 로그인 판 → 소개 → 푸터 줄이 한 열이고 창이 스크롤한다
//   소개는 큰 제목, 파티 견본 카드 하나(자리 표시), 기능 줄, 세 단계로 그린다. 번호는 순서가 있는 세 단계에만 붙인다 (2026-12-10)
//     견본 카드는 문구 파일의 값이고 실제 파티가 아니다. 그림·그라디언트·움직임·실제 게시물 미리보기 없음 (design-system.md 13장)
const FEATURES = ["party", "crew", "feed", "message"] as const
const STEPS = ["account", "find", "play"] as const

export function Landing() {
  const t = useTranslations("landing")
  return (
    <div className="flex min-h-svh flex-col lg:h-svh lg:overflow-hidden">
      <div className="flex-1 lg:grid lg:min-h-0 lg:grid-cols-[minmax(0,45fr)_minmax(0,55fr)] lg:gap-x-12 lg:pl-(--page-padding)">
        <section
          aria-label={t("title")}
          className="flex w-full flex-col px-(--page-padding) lg:h-svh lg:max-w-(--landing-panel) lg:justify-self-end lg:overflow-y-auto lg:px-0"
        >
          <div className="flex flex-1 flex-col justify-center gap-8 py-10">
            <div className="flex flex-col gap-3">
              <p aria-hidden className="text-display font-extrabold tracking-tight">
                {SITE.name}
              </p>
              <h1 className="text-xl font-bold tracking-tight break-keep lg:text-display">{t("title")}</h1>
            </div>
            <SignInForm />
            <div className="flex flex-col gap-3">
              <h2 className="text-title-sm font-bold">{t("newHere")}</h2>
              <LinkButton href="/sign-up" variant="soft" className="h-10 w-full rounded-full">
                {t("signUp")}
              </LinkButton>
            </div>
          </div>
          <LegalFooter className="hidden lg:block" />
        </section>

        {/* 1024px 이상에서 이 칸만 스크롤한다. 안에 포커스 갈 요소가 없어 키보드로도 스크롤하게 칸에 포커스를 준다 */}
        <section
          aria-labelledby="landing-intro"
          tabIndex={0}
          className="w-full outline-none focus-visible:ring-2 focus-visible:ring-ring lg:h-svh lg:overflow-y-auto lg:pr-(--page-padding)"
        >
          <div className="flex w-full flex-col gap-12 px-(--page-padding) py-16 lg:max-w-2xl lg:px-0 lg:py-24">
            <div className="flex flex-col gap-4">
              <h2
                id="landing-intro"
                className="max-w-lg text-display font-extrabold tracking-tight break-keep lg:text-hero"
              >
                {t("headline")}
              </h2>
              <p className="text-base break-keep text-muted-foreground">{t("tagline")}</p>
            </div>
            <SampleParty />
            <ul className="flex flex-col gap-8">
              {FEATURES.map((feature) => (
                <li key={feature} className="flex flex-col gap-1">
                  <h3 className="text-title-sm font-bold">{t(`features.${feature}.title`)}</h3>
                  <p className="text-base break-keep text-muted-foreground">{t(`features.${feature}.body`)}</p>
                </li>
              ))}
            </ul>
            <div className="flex flex-col gap-6">
              <h2 className="text-display font-bold tracking-tight">{t("startTitle")}</h2>
              <ol className="flex flex-col gap-6">
                {STEPS.map((step, i) => (
                  <li key={step} className="flex gap-4">
                    <span aria-hidden className="w-4 shrink-0 text-title-sm font-semibold text-primary tabular-nums">
                      {i + 1}
                    </span>
                    <div className="flex flex-col gap-1">
                      <h3 className="text-title-sm font-bold">{t(`steps.${step}.title`)}</h3>
                      <p className="text-base break-keep text-muted-foreground">{t(`steps.${step}.body`)}</p>
                    </div>
                  </li>
                ))}
              </ol>
            </div>
          </div>
        </section>
      </div>
      <LegalFooter className="lg:hidden" />
    </div>
  )
}

// 파티 견본 카드. 누를 수 없고(링크·단추가 아니다) 화면 읽기 도구에는 "파티 견본"으로 알린다
function SampleParty() {
  const t = useTranslations("landing.sample")
  return (
    <figure aria-label={t("label")} className="flex flex-col gap-4 rounded-xl border bg-card p-5">
      <p className="text-title-sm font-bold break-keep">{t("title")}</p>
      <div className="flex flex-wrap gap-1.5">
        {(["game", "mode", "tier"] as const).map((key) => (
          <span key={key} className="rounded-full bg-wood px-2.5 py-0.5 text-xs font-medium text-wood-foreground">
            {t(key)}
          </span>
        ))}
      </div>
      <Seats
        filled={[t("seats.top"), t("seats.jungle"), t("seats.mid")]}
        open={[t("seats.bottom"), t("seats.support")]}
      />
    </figure>
  )
}
