"use client"

import { useQueryClient } from "@tanstack/react-query"
import { useRouter } from "next/navigation"
import { useEffect } from "react"
import { api } from "@/api"
import { fetchLandingPath } from "@/components/shell/landing"
import { useAuthStore } from "@/stores/auth"

// moa: 로그인한 사람이 가입 화면을 열면 로그인 뒤 첫 화면으로 보낸다 (specs/019-basic-signup FR-011, US1-AC12)
// 처음 열 때(아직 모름)는 리프레시 토큰으로 한 번 확인한다 (SilentAuth와 같다). 안 되면 로그아웃 상태로 두고 화면을 그대로 보인다
// enabled=false: 이 화면이 방금 로그인시켰고 스스로 다음 화면으로 보낼 때 (가입 성공)
export function useRedirectIfSignedIn(enabled = true) {
  const router = useRouter()
  const queryClient = useQueryClient()
  const status = useAuthStore((s) => s.status)

  useEffect(() => {
    if (!enabled) return
    if (status === "unknown") {
      api.v1.auth.refresh().catch(() => useAuthStore.getState().signOut())
      return
    }
    if (status !== "signedIn") return
    let cancelled = false
    void fetchLandingPath(queryClient).then((path) => {
      if (!cancelled) router.replace(path)
    })
    return () => {
      cancelled = true
    }
  }, [enabled, status, queryClient, router])

  return status === "signedIn"
}
