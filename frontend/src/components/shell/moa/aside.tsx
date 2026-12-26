import Link from "next/link"
import { useTranslations } from "next-intl"

// 곁줄 (moa: specs/020-ui-foundation FR-007, research R8, contracts/user-shell.md "곁줄 묶음", design-system.md 6.2절)
//   1280px 이상에서만 보인다. 묶음마다 제목, 짧은 목록(최대 5줄), "더 보기"
//   곁줄에만 있는 정보는 두지 않는다. moreHref가 같은 내용을 보이는 화면이다
//   묶음은 각 기능 스펙이 정하고 그 기능 PR이 꽂는다. 묶음이 없으면 MoaShell이 곁줄을 그리지 않는다
export type AsideModule = {
  key: string
  // 번역한 글자
  title: string
  items: { key: string; label: string; href: string; meta?: string }[]
  moreHref: string
}

const MAX_ITEMS = 5

export function Aside({ modules }: { modules: AsideModule[] }) {
  const t = useTranslations("shell")
  return (
    <aside
      aria-label={t("aside")}
      className="sticky top-0 hidden h-fit w-(--aside-width) shrink-0 flex-col gap-4 py-(--page-padding) xl:flex"
    >
      {modules.map((module) => (
        <section
          key={module.key}
          aria-labelledby={`aside-${module.key}`}
          className="overflow-hidden rounded-xl border bg-card"
        >
          <h2 id={`aside-${module.key}`} className="px-4 pt-3 pb-2 text-title-sm font-bold break-keep">
            {module.title}
          </h2>
          <ul>
            {module.items.slice(0, MAX_ITEMS).map((item) => (
              <li key={item.key}>
                <Link href={item.href} className="flex items-baseline gap-2 px-4 py-2.5 text-sm hover:bg-accent">
                  <span className="min-w-0 flex-1 truncate">{item.label}</span>
                  {item.meta && <span className="shrink-0 text-meta text-muted-foreground">{item.meta}</span>}
                </Link>
              </li>
            ))}
          </ul>
          <Link href={module.moreHref} className="block px-4 py-3 text-sm text-primary hover:underline">
            {t("asideMore")}
          </Link>
        </section>
      ))}
    </aside>
  )
}
