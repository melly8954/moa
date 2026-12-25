"use client"

import { useMutation, useQueryClient } from "@tanstack/react-query"
import { Eye, Heart, Play, Volume2, VolumeX } from "lucide-react"
import { usePathname, useRouter } from "next/navigation"
import { useFormatter, useTranslations } from "next-intl"
import { useEffect, useRef, useState } from "react"
import { toast } from "sonner"
import { api } from "@/api"
import { shortformThumbnailUrl, shortformVideoUrl } from "@/api/shortform"
import { CodeName } from "@/components/code/code-select"
import { AvatarImage } from "@/components/profile/avatar-image"
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip"
import { useErrorMessages } from "@/lib/error-messages"
import { signInPath } from "@/lib/next-path"
import {
  browserViewerKey,
  isPortraitFrame,
  patchShortform,
  setShortformMuted,
  useQuality,
  useShortformMuted,
} from "@/lib/shortform"
import { cn } from "@/lib/utils"
import { useAuthStore } from "@/stores/auth"
import type { Shortform } from "@/types/shortform"

// 이만큼 재생하면 조회수에 센다 (FR-012)
const VIEW_AFTER_SECONDS = 2

// 세로 피드의 한 칸: 9:16 틀 안의 영상과 그 위에 겹친 정보·단추 (specs/015-game-shortform 화면 "세로 뷰어", US3, US6-AC3)
//   active: 화면 가운데 칸. 이 칸만 재생한다. near: 가운데 바로 앞뒤 칸. 영상 머리만 미리 받는다
//   멀리 있는 칸은 썸네일만 그려 메모리를 아낀다
export function ShortSlide({ item, active, near }: { item: Shortform; active: boolean; near: boolean }) {
  const t = useTranslations("shortform.viewer")
  const format = useFormatter()
  const videoRef = useRef<HTMLVideoElement>(null)
  const viewed = useRef(false)
  const muted = useShortformMuted()
  const quality = useQuality(item.hasHd)
  const [paused, setPaused] = useState(true)
  const [expanded, setExpanded] = useState(false)
  const { toggleLike } = useShortformLike(item)
  const thumbnail = shortformThumbnailUrl(item.id)
  const loadVideo = active || near

  // 가운데 칸만 재생하고 지나간 칸은 멈춘다 (US6-AC2)
  useEffect(() => {
    const video = videoRef.current
    if (!video) return
    video.muted = muted
    if (!active) {
      video.pause()
      return
    }
    video.play().catch((error: unknown) => {
      // 소리를 켠 채로 자동 재생이 막히면(사용자 동작 전) 소리를 끄고 다시 한다. 빠르게 넘겨 생긴 중단(AbortError)은 그대로 둔다
      if (error instanceof DOMException && error.name === "NotAllowedError" && !video.muted) setShortformMuted(true)
    })
  }, [active, muted, loadVideo])

  const togglePlay = () => {
    const video = videoRef.current
    if (!video) return
    if (video.paused) void video.play()
    else video.pause()
  }

  const countView = () => {
    const video = videoRef.current
    if (viewed.current || !video || video.currentTime < VIEW_AFTER_SECONDS) return
    viewed.current = true
    const signedIn = useAuthStore.getState().status === "signedIn"
    api.v1.shortform.view(item.id, signedIn ? undefined : browserViewerKey()).catch((error: unknown) => {
      // 조회수는 다음에 볼 때 다시 센다. 화면을 막을 일이 아니라 기록만 남긴다
      console.warn("shortform view not recorded", error)
    })
  }

  const compact = (value: number) => format.number(value, { notation: "compact", maximumFractionDigits: 1 })

  return (
    <div className="relative aspect-9/16 h-full max-w-full overflow-hidden rounded-xl bg-scrim">
      {!isPortraitFrame(item) && (
        // eslint-disable-next-line @next/next/no-img-element -- 서버가 만든 썸네일을 흐리게 깐다 (FR-009)
        <img
          src={thumbnail}
          alt=""
          aria-hidden
          className="absolute inset-0 size-full scale-110 object-cover opacity-70 blur-2xl"
        />
      )}
      {loadVideo ? (
        <video
          ref={videoRef}
          src={shortformVideoUrl(item.id, quality)}
          poster={thumbnail}
          loop
          playsInline
          muted={muted}
          preload={active ? "auto" : "metadata"}
          aria-label={t("video", { name: item.uploader.displayName })}
          className="absolute inset-0 size-full object-contain"
          onPlay={() => setPaused(false)}
          onPause={() => setPaused(true)}
          onTimeUpdate={countView}
        />
      ) : (
        // eslint-disable-next-line @next/next/no-img-element -- 멀리 있는 칸은 썸네일만
        <img src={thumbnail} alt="" aria-hidden className="absolute inset-0 size-full object-contain" />
      )}

      {/* 화면을 누르면 멈추고 다시 누르면 이어진다 (US3-AC4) */}
      <button
        type="button"
        className="absolute inset-0 flex items-center justify-center text-scrim-foreground"
        aria-label={paused ? t("play") : t("pause")}
        onClick={togglePlay}
        tabIndex={active ? 0 : -1}
      >
        {paused && active && (
          <span className="flex size-16 items-center justify-center rounded-full bg-scrim">
            <Play aria-hidden className="size-8 fill-current" />
          </span>
        )}
      </button>

      {/* 오른쪽: 좋아요, 조회수, 소리 */}
      <div className="absolute right-2 bottom-24 flex flex-col items-center gap-4 text-scrim-foreground">
        <button
          type="button"
          aria-pressed={item.liked}
          aria-label={t(item.liked ? "unlike" : "like")}
          onClick={toggleLike}
          tabIndex={active ? 0 : -1}
          className="flex flex-col items-center gap-1 rounded-lg p-1 text-xs tabular-nums"
        >
          <span className="flex size-11 items-center justify-center rounded-full bg-scrim">
            <Heart aria-hidden className={cn("size-6", item.liked && "fill-primary text-primary")} />
          </span>
          {compact(item.likeCount)}
        </button>
        <span className="flex flex-col items-center gap-1 text-xs tabular-nums">
          <span className="flex size-11 items-center justify-center rounded-full bg-scrim">
            <Eye aria-hidden className="size-6" />
          </span>
          <span className="sr-only">{t("views")}</span>
          {compact(item.viewCount)}
        </span>
        <Tooltip>
          <TooltipTrigger
            render={
              <button
                type="button"
                aria-pressed={!muted}
                aria-label={t(muted ? "soundOn" : "soundOff")}
                onClick={() => setShortformMuted(!muted)}
                tabIndex={active ? 0 : -1}
                className="flex size-11 items-center justify-center rounded-full bg-scrim"
              />
            }
          >
            {muted ? <VolumeX aria-hidden className="size-6" /> : <Volume2 aria-hidden className="size-6" />}
          </TooltipTrigger>
          <TooltipContent>{t(item.hasAudio ? (muted ? "soundOn" : "soundOff") : "noAudio")}</TooltipContent>
        </Tooltip>
      </div>

      {/* 아래쪽: 올린 사람, 게임·포지션, 설명 (US3-AC5) */}
      <div className="pointer-events-none absolute inset-x-0 bottom-0 flex flex-col gap-2 bg-scrim/60 p-4 pr-16 text-scrim-foreground">
        <div className="flex items-center gap-2">
          <AvatarImage avatar={item.uploader.avatarKey} className="size-8" />
          <span className="text-sm font-semibold wrap-anywhere">{item.uploader.displayName}</span>
        </div>
        <div className="flex flex-wrap gap-1.5 text-xs">
          <span className="rounded-full bg-wood px-2 py-0.5 text-wood-foreground">
            <CodeName groupCode="GAME" code={item.gameCode} />
          </span>
          {item.positionCode && (
            <span className="rounded-full bg-wood px-2 py-0.5 text-wood-foreground">
              <CodeName groupCode={`${item.gameCode}_POSITION`} code={item.positionCode} />
            </span>
          )}
        </div>
        {item.description && (
          <button
            type="button"
            aria-expanded={expanded}
            onClick={() => setExpanded((value) => !value)}
            tabIndex={active ? 0 : -1}
            className={cn(
              "pointer-events-auto text-left text-sm wrap-anywhere break-keep whitespace-pre-line",
              !expanded && "line-clamp-2",
            )}
          >
            {item.description}
          </button>
        )}
      </div>
    </div>
  )
}

// 좋아요 누르기·취소 (US4-AC1). 화면은 바로 바꾸고, 실패하면 되돌린다. 로그인하지 않았으면 로그인한 뒤 돌아온다
function useShortformLike(item: Shortform) {
  const router = useRouter()
  const pathname = usePathname()
  const queryClient = useQueryClient()
  const signedIn = useAuthStore((s) => s.status === "signedIn")
  const { describeError } = useErrorMessages()
  const like = useMutation({
    mutationFn: (next: boolean) => (next ? api.v1.shortform.like(item.id) : api.v1.shortform.unlike(item.id)),
    onMutate: (next) => {
      patchShortform(queryClient, item.id, (current) => ({
        liked: next,
        likeCount: Math.max(0, current.likeCount + (next ? 1 : -1)),
      }))
      return { liked: item.liked, likeCount: item.likeCount }
    },
    onSuccess: (result) => patchShortform(queryClient, item.id, () => result),
    onError: (error, _next, previous) => {
      if (previous) patchShortform(queryClient, item.id, () => previous)
      toast.error(describeError(error).message)
    },
  })
  const toggleLike = () => {
    if (!signedIn) {
      router.push(signInPath(pathname))
      return
    }
    if (!like.isPending) like.mutate(!item.liked)
  }
  return { toggleLike }
}
