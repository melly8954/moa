"use client"

import Link from "next/link"
import { useTranslations } from "next-intl"
import { cn } from "@/lib/utils"

// 푸터 줄 "소개 · 도움말 · 이용약관 · 개인정보 처리방침 · 쿠키"
//   (specs/012-terms-privacy FR-004. moa 020: specs/020-ui-foundation FR-024, 2026-12-06 사용자 결정)
//   랜딩과 설정 화면에만 두고, 두 곳 모두 같은 다섯 링크다. 다섯 문서는 모두 로그인 없이 열린다. 이 밖의 링크·저작권 줄은 두지 않는다
//   개인정보 처리방침은 굵게 (012 US2-AC3). 인쇄 때 숨긴다
//   newTab: 쓰던 내용을 잃지 않게 새 탭에서 연다 (012 US2-AC4)
const LINKS = [
  { href: "/about", key: "about" },
  { href: "/help", key: "help" },
  { href: "/terms", key: "terms" },
  { href: "/privacy", key: "privacy", strong: true },
  { href: "/cookies", key: "cookies" },
] as const

export function LegalFooter({ newTab, className }: { newTab?: boolean; className?: string }) {
  const t = useTranslations("legal")
  const target = newTab ? { target: "_blank", rel: "noopener" } : {}
  return (
    <footer className={cn("px-4 py-3 text-xs text-muted-foreground print:hidden", className)}>
      <nav aria-label={t("footer")}>
        {/* 가운뎃점 없이 사이를 띄운다. 좁은 폭에서 줄이 넘어가도 줄 머리에 점만 남지 않는다 */}
        <ul className="flex flex-wrap items-center justify-center gap-x-4 gap-y-1">
          {LINKS.map((link) => (
            <li key={link.href}>
              <Link
                href={link.href}
                className={cn(
                  "underline-offset-4 hover:underline focus-visible:underline",
                  "strong" in link && link.strong && "font-bold text-foreground",
                )}
                {...target}
              >
                {t(`footerLinks.${link.key}`)}
              </Link>
            </li>
          ))}
        </ul>
      </nav>
    </footer>
  )
}
