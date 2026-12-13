// moa 010 US5: 내 소셜 연결 (specs/010-social-login contracts "GET /api/v1/users/me/social-accounts")
// npm run gen:api를 다시 돌리면 생성 타입(Schema<"SocialAccountsResponse"> 등)으로 바꾼다 (tasks T046)
export type SocialAccountProvider = "GOOGLE" | "NAVER" | "DISCORD"

export type SocialAccounts = {
  accounts: { provider: SocialAccountProvider; email: string | null; linkedAt: string }[]
  // 거짓이고 연결이 하나뿐이면 해제할 수 없다 (유일한 로그인 수단, US5-AC6)
  hasPassword: boolean
}

export type SocialConnectStart = { authorizeUrl: string }
