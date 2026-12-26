import { expect, type Page, test } from "@playwright/test"
import { signedIn } from "./support/api"
import { expectNoHorizontalOverflow, expectNoSeriousA11yViolations } from "./support/layout"

// moa 018: 관리자가 지운 회원 (specs/018-member-withdrawal US5, tasks T081. 원칙 II "e2e는 핵심 흐름만")
// 백엔드 없이 API를 가로챈다: 사유를 적어 지우고, "파기 예정 계정"(2026-12-27 이름 바꿈, 018 US6) 보기에서 복구한다. 메일·30일 규칙은 AdminDeletionNoticeAcceptanceTest가 본다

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
const MEMBER = { ...base, id: 10, loginId: "kim_member_with_a_long_login", name: "김하늘" }
const DELETED = {
  ...MEMBER,
  deletedAt: "2026-12-05T10:00:00+09:00",
  deletedReason: "운영 정책 위반으로 지웁니다. 아주 긴 사유가 화면에서 줄을 바꾸는지 본다.",
  purgeAt: "2027-01-04T10:00:00+09:00",
  restorable: true,
}

async function mock(page: Page, sent: { deleted?: unknown; restored?: boolean }) {
  await signedIn(page, { me: { id: 2, role: "ADMIN" }, permissions: ["USER_MANAGE"] })
  const page0 = (content: unknown[]) => ({ content, page: 0, size: 20, totalElements: content.length, totalPages: 1 })
  await page.route("**/api/v1/admin/users?*", (route) => {
    const deleted = new URL(route.request().url()).searchParams.get("deleted") === "true"
    return route.fulfill({ json: page0(deleted ? [DELETED] : [ME, MEMBER]) })
  })
  await page.route("**/api/v1/admin/users/10", (route) => {
    if (route.request().method() === "DELETE") {
      sent.deleted = route.request().postDataJSON()
      return route.fulfill({ status: 204 })
    }
    return route.fulfill({ json: { ...MEMBER, noticeChannel: "MEMBER_EMAIL" } })
  })
  await page.route("**/api/v1/admin/users/10/restore", (route) => {
    sent.restored = true
    return route.fulfill({ json: MEMBER })
  })
  await page.route("**/api/v1/admin/users/*/roles", (route) => route.fulfill({ json: [] }))
  await page.route("**/api/v1/admin/roles", (route) => route.fulfill({ json: [] }))
}

test("US5-AC1·AC2·AC6·AC7 사유를 적어 회원을 지우고, 파기 예정 계정 보기에서 사유를 본 뒤 복구한다", async ({
  page,
}) => {
  const sent: { deleted?: unknown; restored?: boolean } = {}
  await mock(page, sent)
  await page.goto("/admin/users")

  const list = page.getByRole("region", { name: "사용자 관리" })
  await list.getByRole("button", { name: MEMBER.loginId, exact: true }).click()
  await page.getByRole("dialog").getByRole("button", { name: "삭제" }).click()

  const confirmDialog = page.getByRole("dialog", { name: `${MEMBER.loginId} 계정을 지울까요?` })
  await expect(confirmDialog.getByText("회원 이메일로 지운 사실과 사유를 알려요.")).toBeVisible()
  await expect(confirmDialog.getByRole("button", { name: "삭제" })).toBeDisabled()
  await confirmDialog.getByLabel("사유").fill("운영 정책 위반")
  await expectNoHorizontalOverflow(page)
  await expectNoSeriousA11yViolations(page)
  await confirmDialog.getByRole("button", { name: "삭제" }).click()
  await expect(page.getByText("계정을 지웠어요.")).toBeVisible()
  expect(sent.deleted).toEqual({ reason: "운영 정책 위반" })

  await page.getByRole("button", { name: "파기 예정 계정" }).click()
  await expect(page).toHaveURL(/deleted=true/)
  await page.getByRole("region", { name: "파기 예정 계정" }).getByRole("button", { name: MEMBER.loginId }).click()
  const drawer = page.getByRole("dialog")
  await expect(drawer.getByText(DELETED.deletedReason)).toBeVisible()
  await expectNoHorizontalOverflow(page)
  await drawer.getByRole("button", { name: "복구" }).click()
  await page.getByRole("alertdialog").getByRole("button", { name: "복구" }).click()
  await expect(page.getByText("계정을 복구했어요.")).toBeVisible()
  expect(sent.restored).toBe(true)
})
