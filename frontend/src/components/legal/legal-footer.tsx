"use client"

import Link from "next/link"
import { useTranslations } from "next-intl"
import { SITE } from "@/lib/site"
import { cn } from "@/lib/utils"

// 푸터 줄 "소개 · 이용약관 · 개인정보처리방침 · 고객센터 · 공지사항 · © moa"
//   (specs/012-terms-privacy FR-004, contracts/screens.md "링크". moa 020: specs/020-ui-foundation FR-024, research R9)
//   개인정보처리방침은 굵게 (012 US2-AC3). 인쇄 때 숨긴다
//   newTab: 가입 화면. 쓰던 내용을 잃지 않게 새 탭에서 연다 (012 US2-AC4)
//   소개(/about)는 랜딩 PR(020 T063)에서 화면이 생길 때 켠다. 그 전에는 없는 주소를 가리키지 않게 끈다
const SHOW_ABOUT = false

export function LegalFooter({ newTab, className }: { newTab?: boolean; className?: string }) {
  const t = useTranslations("legal")
  const target = newTab ? { target: "_blank", rel: "noopener" } : {}
  const links = [
    ...(SHOW_ABOUT ? [{ href: "/about", label: t("footerLinks.about") }] : []),
    { href: "/terms", label: t("terms") },
    { href: "/privacy", label: t("privacy"), strong: true },
    { href: "/support", label: t("footerLinks.support") },
    { href: "/notices", label: t("footerLinks.notices") },
  ]
  return (
    <footer className={cn("px-4 py-3 text-xs text-muted-foreground print:hidden", className)}>
      <nav aria-label={t("footer")}>
        <ul className="flex flex-wrap items-center justify-center gap-x-3 gap-y-1">
          {links.map((link, i) => (
            <li key={link.href} className="flex items-center gap-x-3">
              {i > 0 && <span aria-hidden>·</span>}
              <Link
                href={link.href}
                className={cn(
                  "underline-offset-4 hover:underline focus-visible:underline",
                  link.strong && "font-bold text-foreground",
                )}
                {...target}
              >
                {link.label}
              </Link>
            </li>
          ))}
          {/* 좁은 폭에서는 저작권 줄을 따로 둔다 (줄 머리에 가운뎃점만 남지 않게) */}
          <li className="flex w-full items-center justify-center gap-x-3 sm:w-auto">
            <span aria-hidden className="hidden sm:inline">
              ·
            </span>
            <span>{t("copyright", { year: new Date().getFullYear(), name: SITE.name })}</span>
          </li>
        </ul>
      </nav>
    </footer>
  )
}
