"use client"

import { useTranslations } from "next-intl"
import { useEffect, useRef, useState } from "react"
import { setShortformMuted, useShortformMuted } from "@/lib/shortform"
import type { Shortform } from "@/types/shortform"
import { ShortSlide } from "./short-slide"

// 남은 칸이 이만큼이면 다음 묶음을 부른다 (US6-AC2)
const PREFETCH_REMAINING = 3

// 세로 피드: 9:16 칸을 한 칸씩 맞춰 넘긴다 (specs/015-game-shortform research R4, US3-AC2, US6-AC2)
//   휴대폰은 위아래로 밀고, 데스크톱은 휠·위아래 방향키. 가운데 칸만 재생한다
//   홈과 뷰어가 같이 쓴다. 높이는 부르는 쪽이 정한다(h-full)
export function ShortsFeed({
  items,
  hasMore,
  onLoadMore,
  label,
  autoFocus = false,
}: {
  items: Shortform[]
  hasMore: boolean
  onLoadMore: () => void
  label: string
  autoFocus?: boolean
}) {
  const t = useTranslations("shortform.viewer")
  const containerRef = useRef<HTMLDivElement>(null)
  const [active, setActive] = useState(0)
  const muted = useShortformMuted()

  // 화면 가운데에 60% 넘게 들어온 칸이 가운데 칸이다
  useEffect(() => {
    const root = containerRef.current
    if (!root) return
    const observer = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          if (entry.isIntersecting) setActive(Number((entry.target as HTMLElement).dataset.index))
        }
      },
      { root, threshold: 0.6 },
    )
    root.querySelectorAll("[data-index]").forEach((el) => observer.observe(el))
    return () => observer.disconnect()
  }, [items.length])

  useEffect(() => {
    if (hasMore && active >= items.length - PREFETCH_REMAINING) onLoadMore()
  }, [active, items.length, hasMore, onLoadMore])

  useEffect(() => {
    if (autoFocus) containerRef.current?.focus({ preventScroll: true })
  }, [autoFocus])

  const step = (direction: 1 | -1) => {
    const root = containerRef.current
    if (!root) return
    const reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches
    root.scrollBy({ top: direction * root.clientHeight, behavior: reduce ? "auto" : "smooth" })
  }

  const onKeyDown = (event: React.KeyboardEvent) => {
    if (event.key === "ArrowDown" || event.key === "PageDown") {
      event.preventDefault()
      step(1)
    } else if (event.key === "ArrowUp" || event.key === "PageUp") {
      event.preventDefault()
      step(-1)
    } else if (event.key === "m" || event.key === "M") {
      setShortformMuted(!muted)
    }
  }

  return (
    <div
      ref={containerRef}
      role="feed"
      aria-label={label}
      aria-busy={hasMore && active >= items.length - 1}
      tabIndex={0}
      onKeyDown={onKeyDown}
      className="h-full snap-y snap-mandatory [scrollbar-width:none] overflow-y-auto overscroll-contain rounded-xl outline-none focus-visible:ring-2 focus-visible:ring-ring"
    >
      {items.map((item, index) => (
        <article
          key={item.id}
          data-index={index}
          aria-posinset={index + 1}
          aria-setsize={hasMore ? -1 : items.length}
          aria-label={t("slide", { name: item.uploader.displayName, index: index + 1 })}
          className="flex h-full snap-start snap-always justify-center"
        >
          <ShortSlide item={item} active={index === active} near={Math.abs(index - active) === 1} />
        </article>
      ))}
    </div>
  )
}
