"use client"

import { RotateCw } from "lucide-react"
import { useTranslations } from "next-intl"
import { PageHeader } from "@/components/kit/page-header"
import { StatusText } from "@/components/kit/status-text"
import { Seats } from "@/components/party/seats"
import { CountBadge } from "@/components/shell/moa/nav-band"
import { Button } from "@/components/ui/button"
import { Skeleton } from "@/components/ui/skeleton"

// 견본 본문. 문구는 messages/ko.json의 sample.* (이 화면도 문구 검사를 받는다)
export function UiSample() {
  const t = useTranslations("sample")
  return (
    <>
      <PageHeader title={t("title")} description={t("description")} />
      <Section title={t("buttons")}>
        <div className="flex flex-wrap gap-2">
          <Button>{t("primary")}</Button>
          <Button variant="soft">{t("soft")}</Button>
          <Button variant="outline">{t("outline")}</Button>
          <Button variant="ghost">{t("ghost")}</Button>
          <Button variant="destructive">{t("destructive")}</Button>
        </div>
      </Section>
      <Section title={t("badges")}>
        <div className="flex items-center gap-3">
          <CountBadge count={3} />
          <CountBadge count={120} />
          <span className="text-meta text-muted-foreground">#0421</span>
        </div>
      </Section>
      <Section title={t("seats")}>
        <Seats filled={[null, null, null]} open={[null, null]} />
        <Seats filled={Array(10).fill(null)} open={[]} />
      </Section>
      <Section title={t("chips")}>
        <div className="flex gap-1.5">
          <span className="rounded-full bg-wood px-2.5 py-0.5 text-xs font-medium text-wood-foreground">
            {t("chipText")}
          </span>
        </div>
      </Section>
      <Section title={t("status")}>
        {/* 상태는 색과 함께 글자로도 보인다 (FR-011, US3-AC3) */}
        <div className="flex flex-wrap gap-4 text-sm">
          <StatusText tone="positive">{t("statusDone")}</StatusText>
          <StatusText tone="negative">{t("statusFailed")}</StatusText>
          <StatusText>{t("statusWaiting")}</StatusText>
        </div>
      </Section>
      <Section title={t("loading")}>
        <ul aria-busy="true" className="flex flex-col divide-y rounded-xl border bg-card">
          {[1, 2, 3].map((n) => (
            <li key={n} className="flex items-center gap-3 px-4 py-3">
              <Skeleton className="size-10 rounded-full" />
              <div className="flex flex-1 flex-col gap-2">
                <Skeleton className="h-4 w-1/3" />
                <Skeleton className="h-4 w-2/3" />
              </div>
            </li>
          ))}
        </ul>
      </Section>
      <Section title={t("empty")}>
        <div className="flex flex-col items-center gap-3 rounded-xl border bg-card px-4 py-8 text-center">
          <p className="text-sm text-muted-foreground">{t("emptyText")}</p>
          <Button variant="outline" size="sm">
            {t("emptyAction")}
          </Button>
        </div>
      </Section>
      <Section title={t("error")}>
        <div role="alert" className="flex flex-col items-center gap-3 rounded-xl border bg-card px-4 py-8 text-center">
          <p className="text-sm">{t("errorText")}</p>
          <p className="font-mono text-xs text-muted-foreground">{t("traceId")}</p>
          <Button variant="outline" size="sm">
            <RotateCw aria-hidden />
            {t("retry")}
          </Button>
        </div>
      </Section>
    </>
  )
}

function Section({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <section className="flex flex-col gap-3">
      <h2 className="text-title-sm font-bold break-keep">{title}</h2>
      {children}
    </section>
  )
}
