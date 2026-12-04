"use client"

import { useTranslations } from "next-intl"
import { LegalFooter } from "@/components/legal/legal-footer"
import { MoaShell, type AsideModule } from "@/components/shell/moa/moa-shell"
import { useUserMenu } from "@/components/shell/use-menu"

// 견본 셸: 실제 사용자 메뉴 + 시험 곁줄 묶음 둘(각 5줄). 곁줄 모양을 볼 수 있는 곳은 아직 여기뿐이다 (research R8)
//   UserFrame을 쓰지 않는다: 로그인 확인 없이 열고, 시험 곁줄을 넘기려고
export function SampleShell({ children }: { children: React.ReactNode }) {
  const t = useTranslations("sample")
  const aside: AsideModule[] = (["first", "second"] as const).map((key) => ({
    key,
    title: t(`aside.${key}`),
    items: [1, 2, 3, 4, 5].map((n) => ({
      key: `${key}-${n}`,
      label: t("aside.item", { n }),
      href: "/dev/ui",
      meta: t("aside.meta", { n }),
    })),
    moreHref: "/dev/ui",
  }))
  return (
    <MoaShell menu={useUserMenu()} aside={aside} footer={<LegalFooter />}>
      {children}
    </MoaShell>
  )
}
