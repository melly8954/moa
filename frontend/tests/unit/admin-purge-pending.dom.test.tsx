import { screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { DeletedUserDrawer, RestoreLockedDialog } from "@/app/(admin)/admin/users/user-delete"
import { formatDateTime } from "@/lib/format"
import type { AdminUser } from "@/types/user-admin"
import { renderWithIntl } from "../intl"

// moa 018 US6: 파기 예정 계정 드로어와 탈퇴 취소 창 (specs/018-member-withdrawal FR-031·FR-032, tasks T095, 2026-12-27)
//   목록 조건·복구 규칙(30일, 잠금, 작업 이력)은 PurgePendingAcceptanceTest가 본다. 여기서는 보이는 글만 본다

const BASE: AdminUser = {
  id: 10,
  loginId: "kim_user",
  name: "모아킴",
  role: "USER",
  locked: false,
  passwordChangeRequired: false,
  hasPassword: true,
  createdAt: "2026-11-01T10:00:00+09:00",
  accessRoles: [],
  superAdmin: false,
  socialProviders: [],
  restorable: true,
}

const WITHDRAWN: AdminUser = {
  ...BASE,
  pendingStatus: "WITHDRAWAL",
  withdrawnAt: "2026-12-20T10:00:00+09:00",
  requestedAt: "2026-12-20T10:00:00+09:00",
  purgeAt: "2027-01-19T10:00:00+09:00",
  deletedAt: null,
  deletedReason: null,
}

const DELETED_ADMIN: AdminUser = {
  ...BASE,
  id: 20,
  loginId: "ops_admin",
  role: "ADMIN",
  pendingStatus: "DELETED_NOT_PURGED",
  deletedAt: "2026-12-21T10:00:00+09:00",
  requestedAt: "2026-12-21T10:00:00+09:00",
  deletedReason: "퇴사",
  purgeAt: null,
  restorable: false,
}

function renderDrawer(user: AdminUser) {
  renderWithIntl(<DeletedUserDrawer user={user} pending={false} onClose={vi.fn()} onRestore={vi.fn()} />)
}

describe("파기 예정 계정", () => {
  it('US6-AC1 탈퇴 예정 회원은 "탈퇴한 시각"·사유 "—"·완전 삭제 예정·상태 "탈퇴 예정"이 보이고 복구할 수 있다', () => {
    renderDrawer(WITHDRAWN)

    expect(screen.getByText("탈퇴한 시각")).toBeInTheDocument()
    expect(screen.getByText(formatDateTime(WITHDRAWN.withdrawnAt!))).toBeInTheDocument()
    expect(screen.getByText("—")).toBeInTheDocument()
    expect(screen.getByText(formatDateTime(WITHDRAWN.purgeAt!))).toBeInTheDocument()
    expect(screen.getByText("탈퇴 예정")).toBeInTheDocument()
    expect(screen.getByRole("button", { name: "복구" })).toBeInTheDocument()
  })

  it('US6-AC2 지운 관리자 계정은 상태 "삭제됨 · 파기 안 함"·완전 삭제 예정 "—"이고 복구 단추가 없다', () => {
    renderDrawer(DELETED_ADMIN)

    expect(screen.getByText("삭제됨 · 파기 안 함")).toBeInTheDocument()
    expect(screen.getByText("지운 시각")).toBeInTheDocument()
    expect(screen.getByText("퇴사")).toBeInTheDocument()
    expect(screen.getByText("—")).toBeInTheDocument()
    expect(screen.queryByRole("button", { name: "복구" })).not.toBeInTheDocument()
  })

  it('US6-AC5 잠긴 탈퇴 예정 회원의 복구 창은 탈퇴 취소 안내와 "잠금도 같이 풀기"를 보인다', () => {
    const locked = { ...WITHDRAWN, locked: true }
    renderWithIntl(<RestoreLockedDialog user={locked} pending={false} onCancel={vi.fn()} onConfirm={vi.fn()} />)

    expect(
      screen.getByText("로그인을 막아 둔(잠긴) 계정이에요. 탈퇴를 취소하면 회원에게 안내 메일이 가요."),
    ).toBeInTheDocument()
    expect(screen.getByRole("checkbox", { name: "잠금도 같이 풀기" })).toBeChecked()
  })

  it('US6-AC6 탈퇴한 지 30일이 지난 회원은 복구 단추 없이 "탈퇴한 지 30일이 지나 복구할 수 없어요."가 보인다', () => {
    renderDrawer({ ...WITHDRAWN, restorable: false, locked: true })

    expect(screen.getByText("탈퇴한 지 30일이 지나 복구할 수 없어요.")).toBeInTheDocument()
    expect(screen.getByText("탈퇴 예정 · 잠김")).toBeInTheDocument()
    expect(screen.queryByRole("button", { name: "복구" })).not.toBeInTheDocument()
  })
})
