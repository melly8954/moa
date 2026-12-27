import type { SignInInput } from "@/lib/schemas/sign-in"
import type { TokenResponse } from "@/types/api"
import type { Me, MyPermissions, PasswordChangeRequest } from "@/types/user"
import { http, refreshAccessToken } from "./client"
// 헬퍼가 더하는 API (apply가 아래 표시 위에 줄을 끼운다. 표시 줄은 지우지 않는다)
import { codeApi } from "./code"
import { loginHistoryApi } from "./login-history"
import { menuApi } from "./menu"
import { notificationApi } from "./notification"
import { noticeAdminApi, noticeApi } from "./notice"
import { oauthApi, termsApi } from "./oauth"
import { profileApi } from "./profile"
import { purgeLogApi } from "./purge-log"
import { roleApi } from "./role"
import { userAdminApi } from "./user-admin"
import { richTextApi } from "./rich-text"
import { bannerAdminApi } from "./banner"
import { popupAdminApi } from "./popup"
import { withdrawalApi } from "./withdrawal"
import { faqAdminApi, faqApi } from "./faq"
import { inquiryAdminApi, inquiryApi } from "./inquiry"
import { legalApi } from "./legal"
import { emailSignupApi, passwordResetApi } from "./email-auth"
import { partyApi } from "./party"
// moa 024: 길드
import { guildApi } from "./guild"
import { shortformApi } from "./shortform"
import { memberApi } from "./member"
import { socialAccountsApi } from "./social-accounts"
import { suspensionApi } from "./suspension"
import { adminSuspensionApi } from "./admin-suspension"
// moa 023: 관리자 작업 이력
import { adminActionHistoryApi } from "./admin-action-history"
// moa 025: 금칙어 관리
import { forbiddenWordAdminApi } from "./forbidden-word"
// moa 026: 이력 내보내기
import { historyExportApi } from "./history-export"
// @helpers:imports

// 백엔드 API 창구. 화면은 이것만 부른다 (axios·fetch를 직접 부르지 않는다)
// 백엔드에 API가 생기면 도메인 하나씩 더한다. 표준 7종이면 resource()를 쓴다 (api/resource.ts)
export const api = {
  v1: {
    auth: {
      login: (data: SignInInput) =>
        http.post<TokenResponse>("/api/v1/auth/login", data, { skipAuth: true }).then((res) => res.data),
      refresh: refreshAccessToken,
      logout: () => http.post<void>("/api/v1/auth/logout", undefined, { skipAuth: true }).then(() => undefined),
      // moa 018: 운영 이메일 (관리자가 지운 계정 안내, specs/018-member-withdrawal FR-025). 설정이 없으면 email이 null
      supportContact: () =>
        http.get<{ email: string | null }>("/api/v1/auth/support-contact", { skipAuth: true }).then((res) => res.data),
    },
    user: {
      me: () => http.get<Me>("/api/v1/users/me").then((res) => res.data),
      myPermissions: () => http.get<MyPermissions>("/api/v1/users/me/permissions").then((res) => res.data),
      changePassword: (data: PasswordChangeRequest) =>
        http.put<void>("/api/v1/users/me/password", data).then(() => undefined),
    },
    // order: resource<OrderResponse, OrderCreateRequest, OrderUpdateRequest, OrderQuery>("/api/v1/orders"),
    code: codeApi,
    loginHistory: loginHistoryApi,
    menu: menuApi,
    notice: noticeApi,
    noticeAdmin: noticeAdminApi,
    notification: notificationApi,
    oauth: oauthApi,
    // moa 010 US5: 계정 관리 탭의 소셜 연결·해제
    socialAccounts: socialAccountsApi,
    profile: profileApi,
    terms: termsApi,
    purgeLog: purgeLogApi,
    role: roleApi,
    userAdmin: userAdminApi,
    richText: richTextApi,
    bannerAdmin: bannerAdminApi,
    popupAdmin: popupAdminApi,
    withdrawal: withdrawalApi,
    party: partyApi,
    guild: guildApi,
    shortform: shortformApi,
    // 회원 찾기 (008 FR-033, 파티·길드 초대)
    member: memberApi,
    faq: faqApi,
    faqAdmin: faqAdminApi,
    inquiry: inquiryApi,
    inquiryAdmin: inquiryAdminApi,
    legal: legalApi,
    emailSignup: emailSignupApi,
    passwordReset: passwordResetApi,
    // moa 021: 내 정지(정지 띠), 사용자 관리의 정지·해제·이력
    suspension: suspensionApi,
    adminSuspension: adminSuspensionApi,
    // moa 023: 관리자 작업 이력 (보기만)
    adminActionHistory: adminActionHistoryApi,
    // moa 025: 금칙어 관리
    forbiddenWordAdmin: forbiddenWordAdminApi,
    // moa 026: 작업·접속·파기 이력 엑셀·PDF 내려받기
    historyExport: historyExportApi,
    // @helpers:api
  },
}
