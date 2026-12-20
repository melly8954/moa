import { expect, type Page, test } from "@playwright/test"
import { signedIn } from "./support/api"
import { expectNoHorizontalOverflow, expectNoSeriousA11yViolations, setWidth } from "./support/layout"
import { memberShell } from "./support/shell"

// moa 021: 회원 정지 (specs/021-member-suspension tasks T049. 원칙 II "e2e는 핵심 흐름만")
// 백엔드 없이 API를 가로챈다. 정지 규칙(쓰기 막기, 메일, 이력)은 인수 테스트(*SuspensionAcceptanceTest)가 본다

const ENDS_AT = "2026-12-19T10:00:00+09:00"
const SUSPENSION = {
  type: "READ_ONLY",
  endsAt: ENDS_AT,
  reason: "욕설을 되풀이해 정지합니다. 아주 긴 사유가 좁은 화면에서도 줄을 바꾸는지 본다.",
  supportEmail: "help@moa.example",
}

async function readOnlyMember(page: Page) {
  await memberShell(page)
  await page.route("**/api/v1/users/me/suspension", (route) => route.fulfill({ json: SUSPENSION }))
  await page.route("**/api/v1/auth/oauth/providers", (route) => route.fulfill({ json: { providers: ["google"] } }))
  await page.route("**/api/v1/users/me/social-accounts", (route) =>
    route.fulfill({ json: { hasPassword: true, accounts: [] } }),
  )
}

for (const width of [1440, 900, 360]) {
  test(`US2-AC1 읽기 전용 정지 회원은 홈과 설정 본문 맨 위에 정지 띠가 보이고 ${width}px에서 넘치지 않는다`, async ({
    page,
  }) => {
    await readOnlyMember(page)
    await setWidth(page, width)

    for (const path of ["/", "/settings"]) {
      await page.goto(path)
      const banner = page.getByRole("main").getByRole("status").filter({ hasText: "읽기 전용으로 이용이 정지됐어요" })
      await expect(banner).toBeVisible()
      await expect(banner).toContainText("2026-12-19")
      await banner.getByRole("button", { name: "자세히" }).click()
      await expect(banner.getByText(`문의: ${SUSPENSION.supportEmail}`)).toBeVisible()
      // 띠는 본문 맨 위에 있다(화면 제목보다 위)
      const heading = page.getByRole("main").getByRole("heading", { level: 1 }).first()
      if ((await heading.count()) > 0) {
        expect((await banner.boundingBox())!.y).toBeLessThan((await heading.boundingBox())!.y)
      }
      await expectNoHorizontalOverflow(page)
      await expectNoSeriousA11yViolations(page)
    }
    // 설정의 본인 항목: 정지 중에는 소셜 "연결"이 꺼져 있다 (P7)
    await expect(page.getByText("정지 중에는 소셜 계정을 연결할 수 없어요")).toBeVisible()
  })
}

const base = {
  role: "USER",
  locked: false,
  lockedAt: null,
  passwordChangeRequired: false,
  hasPassword: true,
  createdAt: "2026-11-01T09:00:00+09:00",
  superAdmin: false,
  protection: null,
  socialProviders: [],
  accessRoles: [],
  restorable: false,
}
const ME = { ...base, id: 2, loginId: "e2e", name: "나", role: "ADMIN" }
const MEMBER = { ...base, id: 10, loginId: "kim_member", name: "김하늘", suspension: null }

test("US1-AC1 (화면) 관리자가 드로어에서 종류·기간·사유를 골라 회원을 정지하면 목록 상태 칸에 정지가 보인다 @wide", async ({
  page,
}) => {
  let suspendedWith: unknown
  await signedIn(page, { me: { id: 2, role: "ADMIN" }, permissions: ["USER_MANAGE"] })
  const member = () => (suspendedWith ? { ...MEMBER, suspension: { type: "ACCESS_BLOCKED", endsAt: ENDS_AT } } : MEMBER)
  const page0 = (content: unknown[]) => ({ content, page: 0, size: 20, totalElements: content.length, totalPages: 1 })
  await page.route("**/api/v1/admin/users?*", (route) => route.fulfill({ json: page0([ME, member()]) }))
  await page.route("**/api/v1/admin/users/10", (route) =>
    route.fulfill({ json: { ...member(), noticeChannel: "MEMBER_EMAIL" } }),
  )
  await page.route("**/api/v1/admin/users/10/suspension", (route) => {
    if (route.request().method() === "POST") {
      suspendedWith = route.request().postDataJSON()
      return route.fulfill({
        json: {
          suspension: {
            type: "ACCESS_BLOCKED",
            period: "DAYS_7",
            startedAt: ENDS_AT,
            endsAt: ENDS_AT,
            reason: "욕설 반복",
          },
          noticeChannel: "MEMBER_EMAIL",
        },
      })
    }
    return route.fulfill({
      json: { type: "ACCESS_BLOCKED", period: "DAYS_7", startedAt: ENDS_AT, endsAt: ENDS_AT, reason: "욕설 반복" },
    })
  })
  await page.route("**/api/v1/admin/users/10/suspensions?*", (route) => route.fulfill({ json: page0([]) }))
  await page.route("**/api/v1/admin/users/*/roles", (route) => route.fulfill({ json: [] }))
  await page.route("**/api/v1/admin/roles", (route) => route.fulfill({ json: [] }))
  await page.goto("/admin/users")

  const list = page.getByRole("region", { name: "사용자 관리" })
  await list.getByRole("button", { name: MEMBER.loginId, exact: true }).click()
  await page.getByRole("dialog").getByRole("button", { name: "정지", exact: true }).click()

  const dialog = page.getByRole("dialog", { name: `${MEMBER.loginId} 계정 정지` })
  await expect(dialog.getByRole("button", { name: "정지", exact: true })).toBeDisabled()
  await dialog.getByRole("button", { name: "접속 차단" }).click()
  await expect(dialog.getByText("모든 기기에서 바로 로그아웃돼요.")).toBeVisible()
  await dialog.getByLabel("기간").selectOption("DAYS_7")
  await dialog.getByLabel("사유").fill("욕설 반복")
  await expect(dialog.getByText("알림 메일을 보내요.")).toBeVisible()
  await expectNoHorizontalOverflow(page)
  await expectNoSeriousA11yViolations(page)
  await dialog.getByRole("button", { name: "정지", exact: true }).click()

  await expect(page.getByText("정지했어요.")).toBeVisible()
  expect(suspendedWith).toEqual({ type: "ACCESS_BLOCKED", period: "DAYS_7", reason: "욕설 반복" })
  // 드로어에도 지금 정지가 보이고, 드로어를 닫으면 목록 상태 칸에 보인다
  await expect(page.getByRole("dialog").getByRole("button", { name: "정지 해제" })).toBeVisible()
  await page.keyboard.press("Escape")
  await expect(list.getByText("정지(접속 차단)")).toBeVisible()
})
