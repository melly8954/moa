"use client"

import { QueryClient, QueryClientProvider } from "@tanstack/react-query"
import { useState } from "react"
import { ConfirmHost } from "@/components/kit/confirm-dialog"
import { TooltipProvider } from "@/components/ui/tooltip"
import { RealtimeToasts } from "@/components/notification/realtime-toasts"
import { STALE_TIME } from "@/lib/query"
import { RealtimeProvider } from "./realtime-provider"

// 앱 전체 공급자. 루트 layout.tsx가 감싼다 (문구 공급자 NextIntlClientProvider는 layout.tsx에 있다)
//   화면 모드(ThemeProvider)와 토스트 자리(Toaster)는 여기 없다. 셸 영역마다 providers/theme-area.tsx가 둔다
//     (moa: specs/020-ui-foundation research R2. next-themes는 겹친 공급자를 무시하므로 영역마다 하나)
//   QueryClient: 서버 데이터 조회·캐시 (useQuery, useMutation)
//   TooltipProvider: Tooltip을 쓰려면 필요하다 (사이드바 접힘 메뉴 이름)
//   toast(): 결과 안내는 초록(toast.success), 알림은 파랑(toast.info). 띄우는 자리는 ThemeArea의 Toaster다
//     (specs/007-notifications contracts/notifications-screens.md "토스트")
//   ConfirmHost: confirm()이 띄우는 확인 창
//   RealtimeProvider·RealtimeToasts: 로그인하면 실시간 연결을 열고 공지·알림 토스트를 띄운다 (moa 007, 키트로 옮길 것)
export function AppProviders({ wsUrl, children }: { wsUrl: string; children: React.ReactNode }) {
  const [queryClient] = useState(
    () =>
      new QueryClient({
        defaultOptions: { queries: { staleTime: STALE_TIME.DEFAULT, retry: 1, refetchOnWindowFocus: false } },
      }),
  )
  return (
    <QueryClientProvider client={queryClient}>
      <RealtimeProvider wsUrl={wsUrl}>
        <TooltipProvider>
          {children}
          <ConfirmHost />
          <RealtimeToasts />
        </TooltipProvider>
      </RealtimeProvider>
    </QueryClientProvider>
  )
}
