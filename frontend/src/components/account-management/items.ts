import type { ComponentType } from "react"
import { SocialAccountsItem } from "./social-accounts"

// moa: 계정 관리 항목 (specs/018-member-withdrawal FR-016, research R10). 020(2026-12-06)부터 설정 화면 계정 칸에 그린다
//   항목은 order 순으로 위에서부터 그린다. "탈퇴하기"는 이 배열 밖에서 늘 맨 아래 오른쪽에 그린다
//   비어 있으면 항목 영역을 그리지 않는다 (빈 자리 없음, US4-AC2)
//   첫 항목: 010 US5 "소셜 계정" 연결·해제 (specs/010-social-login 결정 D1, 2026-12-05)
// 항목 더하기 (다른 기능의 스펙이 한다)
//   1. 자기 기능 폴더에 항목 컴포넌트를 만든다. 설정 계정 칸의 줄(SettingsRow, <li>)을 그린다: 왼쪽 이름·설명, 오른쪽 단추 (props 없음, 필요한 값은 스스로 읽는다)
//   2. 아래 배열에 { key: "<기능>", order: <숫자>, Component } 한 줄을 더한다. order가 작을수록 위다 (10 단위로 비워 둔다)
//   3. "탈퇴하기"보다 아래에 둘 수 없다. 탈퇴는 이 배열 밖, 설정 맨 아래 칸이다
export type AccountManagementItem = {
  key: string
  order: number
  Component: ComponentType
}

export const ACCOUNT_MANAGEMENT_ITEMS: readonly AccountManagementItem[] = [
  { key: "socialAccounts", order: 10, Component: SocialAccountsItem },
]

export function sortedItems(items: readonly AccountManagementItem[]): AccountManagementItem[] {
  return [...items].sort((a, b) => a.order - b.order)
}
