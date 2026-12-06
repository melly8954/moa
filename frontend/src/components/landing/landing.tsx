import { useTranslations } from "next-intl"
import { SignInForm } from "@/components/auth/sign-in-form"
import { LegalFooter } from "@/components/legal/legal-footer"
import { LinkButton } from "@/components/kit/link-button"
import { SITE } from "@/lib/site"

// 랜딩: 로그인하지 않은 사람이 보는 유일한 사용자 화면 (moa: specs/020-ui-foundation FR-025, design-system.md 6.6절, 2026-12-06)
//   1024px 이상: 로그인 판과 소개 판을 같은 바탕에 선 없이 나란히 둔다. 화면은 한 화면 높이로 고정하고 소개 판만 따로 스크롤한다 (2026-12-06)
//     소개가 길어져도 로그인 판은 움직이지 않는다
//     두 판의 경계(사이 간격의 가운데)는 화면 폭의 45%. 로그인 판은 왼쪽 칸의 오른쪽 끝, 소개 글은 오른쪽 칸의 왼쪽 끝에 붙고 사이는 3rem(48px)
//     푸터 줄은 로그인 판 맨 아래 가운데, 선 없음
//   1023px 이하: 로그인 판 → 소개 → 푸터 줄이 한 열이고 창이 스크롤한다
//   소개는 글·번호·선으로만 그린다. 그림·그라디언트·움직임·실제 게시물 미리보기 없음 (design-system.md 13장)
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
              <p aria-hidden className="font-display text-display font-bold">
                {SITE.name}
              </p>
              <h1 className="text-xl font-bold lg:text-display">{t("title")}</h1>
            </div>
            <SignInForm />
            <div className="flex flex-col gap-3">
              <h2 className="text-title-sm font-bold">{t("newHere")}</h2>
              <LinkButton href="/sign-up" variant="signal" className="h-10 w-full">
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
              <h2 id="landing-intro" className="sr-only">
                {t("intro")}
              </h2>
              <p aria-hidden className="font-display text-hero font-bold">
                {SITE.name}
              </p>
              <p className="text-xl">{t("tagline")}</p>
            </div>
            <ol className="flex flex-col divide-y border-y">
              {FEATURES.map((feature, i) => (
                <li key={feature} className="flex gap-6 py-8">
                  <span aria-hidden className="w-8 shrink-0 pt-1 font-mono text-meta text-muted-foreground">
                    {String(i + 1).padStart(2, "0")}
                  </span>
                  <div className="flex flex-col gap-2">
                    <h3 className="text-xl font-bold">{t(`features.${feature}.title`)}</h3>
                    <p className="text-base text-muted-foreground">{t(`features.${feature}.body`)}</p>
                  </div>
                </li>
              ))}
            </ol>
            <div className="flex flex-col gap-6">
              <h2 className="text-display font-bold">{t("startTitle")}</h2>
              <ol className="grid gap-px border bg-border sm:grid-cols-3">
                {STEPS.map((step, i) => (
                  <li key={step} className="flex flex-col gap-2 bg-background p-5">
                    <span aria-hidden className="font-mono text-meta text-signal-strong">
                      {`STEP ${i + 1}`}
                    </span>
                    <h3 className="text-title-sm font-bold">{t(`steps.${step}.title`)}</h3>
                    <p className="text-sm text-muted-foreground">{t(`steps.${step}.body`)}</p>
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
