"use client"

import type { InfiniteData, QueryClient } from "@tanstack/react-query"
import { useSyncExternalStore } from "react"
import type { Shortform, ShortformQuality, ShortformSlice } from "@/types/shortform"

// 숏폼 화면 공용 (specs/015-game-shortform)

export const SHORTFORM_MAX_BYTES = 200 * 1024 * 1024
export const SHORTFORM_MIN_SECONDS = 3
export const SHORTFORM_MAX_SECONDS = 60
export const SHORTFORM_DESCRIPTION_MAX = 150
export const SHORTFORM_ACCEPT = "video/mp4,video/quicktime,video/webm,.mp4,.mov,.webm,.m4v"
const EXTENSIONS = ["mp4", "mov", "webm", "m4v"]

// 고른 파일을 서버가 받을지 미리 본다. 길이는 미리보기 video가 읽은 뒤 따로 본다
export function shortformFileProblem(file: File): "format" | "size" | null {
  const extension = file.name.split(".").pop()?.toLowerCase() ?? ""
  if (!EXTENSIONS.includes(extension)) return "format"
  if (file.size > SHORTFORM_MAX_BYTES) return "size"
  return null
}

// 9:16에서 조금이라도 벗어나면 흐린 배경을 깐다 (FR-009)
export const isPortraitFrame = (item: Pick<Shortform, "width" | "height">) =>
  Math.abs(item.width / item.height - 9 / 16) < 0.02

// 소리 켜기: 한 번 켜면 다음 숏폼도 켜진 채다 (US3-AC4). 화면을 다시 열면 처음처럼 꺼진다
let mutedState = true
const mutedListeners = new Set<() => void>()
const subscribeMuted = (listener: () => void) => {
  mutedListeners.add(listener)
  return () => mutedListeners.delete(listener)
}
export function setShortformMuted(muted: boolean) {
  mutedState = muted
  mutedListeners.forEach((listener) => listener())
}
export function useShortformMuted() {
  return useSyncExternalStore(
    subscribeMuted,
    () => mutedState,
    () => true,
  )
}

type NetworkInformation = { effectiveType?: string; saveData?: boolean; downlink?: number }

// 화질 고르기 (FR-008, research R3). 데이터 절약·느린 망·작은 화면이면 sd
export function pickQuality(hasHd: boolean): ShortformQuality {
  if (!hasHd || typeof window === "undefined") return "sd"
  const connection = (navigator as Navigator & { connection?: NetworkInformation }).connection
  if (connection?.saveData) return "sd"
  if (connection?.effectiveType && connection.effectiveType !== "4g") return "sd"
  if (connection?.downlink !== undefined && connection.downlink < 5) return "sd"
  return window.innerHeight * window.devicePixelRatio >= 1200 ? "hd" : "sd"
}

const noSubscribe = () => () => undefined
export function useQuality(hasHd: boolean): ShortformQuality {
  return useSyncExternalStore(
    noSubscribe,
    () => pickQuality(hasHd),
    () => "sd",
  )
}

// 로그인하지 않은 사람의 하루 1회 조회 키 (FR-012). 이 브라우저에만 둔다
const VIEWER_KEY = "moa.shortform-viewer"
export function browserViewerKey(): string | undefined {
  try {
    let key = window.localStorage.getItem(VIEWER_KEY)
    if (!key) {
      key = crypto.randomUUID()
      window.localStorage.setItem(VIEWER_KEY, key)
    }
    return key
  } catch (error) {
    // 저장소를 막은 브라우저(사생활 보호 모드 등)는 세지 않는다
    console.warn("shortform viewer key unavailable", error)
    return undefined
  }
}

// 캐시에 있는 같은 숏폼을 모두 고친다 (좋아요·조회 수). 목록(묶음)과 상세 둘 다
export function patchShortform(queryClient: QueryClient, id: number, patch: (item: Shortform) => Partial<Shortform>) {
  const apply = (item: Shortform) => (item.id === id ? { ...item, ...patch(item) } : item)
  queryClient.setQueriesData<InfiniteData<ShortformSlice> | Shortform>({ queryKey: ["shortforms"] }, (data) => {
    if (!data) return data
    if ("pages" in data)
      return { ...data, pages: data.pages.map((page) => ({ ...page, items: page.items.map(apply) })) }
    if ("id" in data) return apply(data)
    return data
  })
}
