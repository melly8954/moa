import { screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it, vi } from "vitest"
import { DeletedUserDrawer, DeleteReasonDialog } from "@/app/(admin)/admin/users/user-delete"
import type { AdminUser } from "@/types/user-admin"
import { renderWithIntl } from "../intl"

// moa 018: 관리자 지우기 사유 창과 삭제된 계정 드로어 (specs/018-member-withdrawal US5, tasks T080)
// 지우기·복구 규칙(사유 서버 검증, 30일, 같은 아이디)은 AdminDeletionNoticeAcceptanceTest가 본다

const DELETED: AdminUser = {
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
  deletedAt: "2026-12-05T10:00:00+09:00",
  deletedReason: "운영 정책 위반",
  purgeAt: "2027-01-04T10:00:00+09:00",
  restorable: true,
}

function renderDialog(notice?: string) {
  const onConfirm = vi.fn()
  renderWithIntl(
    <DeleteReasonDialog
      open
      title="kim_user 계정을 지울까요?"
      description="설명"
      notice={notice}
      pending={false}
      onCancel={vi.fn()}
      onConfirm={onConfirm}
    />,
  )
  return onConfirm
}

describe("관리자 지우기 사유와 삭제된 계정", () => {
  it("US5-AC1 사유가 2자보다 짧으면 삭제 단추가 꺼져 있고, 2자 이상이면 앞뒤 공백을 뺀 사유로 지운다", async () => {
    const onConfirm = renderDialog()
    const remove = screen.getByRole("button", { name: "삭제" })

    await userEvent.type(screen.getByLabelText("사유"), " 가 ")
    expect(remove).toBeDisabled()
    await userEvent.type(screen.getByLabelText("사유"), "나")
    await userEvent.click(remove)

    expect(onConfirm).toHaveBeenCalledWith("가 나")
  })

  it('US5-AC4 보낼 주소가 없으면 확인 창에 "알림 메일을 보낼 주소가 없어요"가 보인다', () => {
    renderDialog("알림 메일을 보낼 주소가 없어요.")

    expect(screen.getByText("알림 메일을 보낼 주소가 없어요.")).toBeInTheDocument()
  })

  it("US5-AC6 삭제된 계정 드로어에 사유·지운 시각·완전 삭제 예정이 보인다", () => {
    renderWithIntl(<DeletedUserDrawer user={DELETED} pending={false} onClose={vi.fn()} onRestore={vi.fn()} />)

    expect(screen.getByText("운영 정책 위반")).toBeInTheDocument()
    expect(screen.getByText("지운 시각")).toBeInTheDocument()
    expect(screen.getByText("완전 삭제 예정")).toBeInTheDocument()
  })

  it('US5-AC7 복구할 수 있으면 "복구" 단추가 있고 누르면 복구를 부른다', async () => {
    const onRestore = vi.fn()
    renderWithIntl(<DeletedUserDrawer user={DELETED} pending={false} onClose={vi.fn()} onRestore={onRestore} />)

    await userEvent.click(screen.getByRole("button", { name: "복구" }))

    expect(onRestore).toHaveBeenCalledTimes(1)
  })

  it('US5-AC9 복구할 수 없는 계정이면 "복구" 단추 대신 이유가 보인다', () => {
    renderWithIntl(
      <DeletedUserDrawer
        user={{ ...DELETED, restorable: false }}
        pending={false}
        onClose={vi.fn()}
        onRestore={vi.fn()}
      />,
    )

    expect(screen.queryByRole("button", { name: "복구" })).not.toBeInTheDocument()
    expect(screen.getByText(/복구할 수 없는 계정이에요/)).toBeInTheDocument()
  })
})
