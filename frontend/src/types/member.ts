// 회원 찾기 한 줄 (specs/008-party FR-033). 로그인 아이디는 오지 않는다
export type MemberSearchItem = {
  userId: number
  nickname: string
  // 0001~9999. 프로필이 없는 시험 계정은 null
  tag: string | null
  avatarKey: string
}
