"use client"

import { keepPreviousData, useMutation, useQuery } from "@tanstack/react-query"
import { Plus } from "lucide-react"
import Link from "next/link"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { toast } from "sonner"
import { api } from "@/api"
import { toApiError } from "@/api/error"
import { BulkToolbar } from "@/components/kit/bulk-toolbar"
import { confirm } from "@/components/kit/confirm-dialog"
import { type Column, DataTable } from "@/components/kit/data-table"
import { ListPage } from "@/components/kit/page-header"
import { ChoiceFilter, KeywordFilter, SearchField, SearchPanel, SearchRow } from "@/components/kit/search-panel"
import { SegmentedButtons } from "@/components/kit/segmented-buttons"
import { Button } from "@/components/ui/button"
import { formatDateTime } from "@/lib/format"
import { useListSearch } from "@/lib/list-search"
import { useMe } from "@/lib/me"
import type { AdminUser } from "@/types/user-admin"
import { CreateUserDrawer, UserDrawer, UserStatus } from "./user-drawer"
import { UserExtraDialogs, useUserExtraActions } from "./user-extras"
import { rolesText } from "./user-roles"
import { SocialBadges } from "./user-social"
import { DeletedUserDrawer, DeleteReasonDialog, useNoticeText } from "./user-delete"
import { pendingText, RestoreLockedDialog } from "./user-delete"
import { isPermanentlySuspended } from "@/components/admin-users/suspension-status"
import { ROLES, TemporaryPasswordDialog, useInvalidateUsers, useUserErrorText } from "./user-dialogs"

// 사용자 관리 (user-admin 헬퍼, 권한 USER_MANAGE)
// moa: 관리 화면 정리 (specs/002-admin-users FR-005~FR-008, research R6·R7·R11)
//   목록에 역할 열(최고 관리자·역할 없음·역할 이름들, 회원은 빈 칸). 행 아무 곳이나 누르면 드로어에서 다룬다
//   (2026-11-22, FR-007. 아이디 칸은 밑줄 없는 단추로 두어 키보드로도 연다)
//   만들기도 드로어에서 하고 임시 비밀번호를 드로어 안에 한 번 보인다. 관리자 계정의 역할도 드로어에서 준다
// 막는 것 (서버도 막는다. 화면은 버튼을 끈다)
//   - 내 행: 계정 종류 바꾸기·로그인 막기(잠그기)·삭제 (B001)
//   - 다룰 수 없는 계정(protection): 최고 관리자 계정, 나보다 권한이 많은 관리자 계정 (A005)
//   - 비밀번호 없는 계정(소셜): 비밀번호 초기화 (B001)
// 일괄 처리는 삭제만이다 (2026-11-24, FR-006). 위에서 지울 수 없는 행은 체크 칸이 꺼진다
// moa 018 (specs/018-member-withdrawal US5): 지우기·한꺼번에 지우기는 사유를 받고(2~200자) 회원에게 알림 메일이 간다.
//   "계정"·"삭제된 계정" 보기를 바꾼다(deleted=true). 삭제된 계정은 지운 시각·사유·완전 삭제 예정을 보이고 30일 안이면 복구한다
// moa 018 US6 (2026-12-27): "삭제된 계정"을 "파기 예정 계정"으로 바꿔 탈퇴 예정 회원도 함께 보이고, pending으로 상태를 거른다.
//   탈퇴 예정 회원도 복구(탈퇴 취소)한다 (specs/018-member-withdrawal FR-031·FR-032)
// moa 021: suspended="true"면 지금 정지 중인 계정만 (specs/021-member-suspension contracts/screens.md "목록")
const DEFAULTS = { keyword: "", role: "", locked: "", deleted: "", suspended: "", pending: "" }
// moa 018 US6: 파기 예정 계정 상태 거르기 (지운 관리자 계정은 삭제 예정 쪽에 나온다)
const PENDING_FILTERS = ["WITHDRAWAL", "DELETION"] as const

type Deleting = {
  ids: number[]
  title: string
  description: string
  notice?: string
  blocked?: string
  single: boolean
}

export default function UsersPage() {
  const t = useTranslations("userAdmin")
  const me = useMe().data
  const search = useListSearch({ defaults: DEFAULTS })
  const users = useQuery({
    queryKey: ["admin", "users", search.params],
    queryFn: () => api.v1.userAdmin.getPage(search.params),
    placeholderData: keepPreviousData,
  })
  const invalidate = useInvalidateUsers()
  const errorText = useUserErrorText()
  const extraActions = useUserExtraActions()
  const [creating, setCreating] = useState(false)
  const [openId, setOpenId] = useState<number>()
  const [password, setPassword] = useState<{ loginId: string; value: string }>()
  // moa 018: 사유를 받는 지우기 창, 삭제된 계정 드로어
  const [deleting, setDeleting] = useState<Deleting>()
  const [deletingKey, setDeletingKey] = useState(0)
  const [deletedOpenId, setDeletedOpenId] = useState<number>()
  // moa 2026-12-13: 잠긴 계정 복구 창 (018 US5-AC15). key로 열 때마다 체크를 기본값(켜짐)으로 되돌린다
  const [restoringLocked, setRestoringLocked] = useState<AdminUser>()
  const [restoringKey, setRestoringKey] = useState(0)
  const noticeText = useNoticeText()
  const deletedView = search.filters.deleted === "true"

  const run = useMutation({
    mutationFn: (action: () => Promise<unknown>) => action(),
    onSuccess: () => invalidate(),
    onError: (error) => toast.error(errorText(error)),
  })

  const isSelf = (u: AdminUser) => u.id === me?.id
  // moa: 일괄 삭제 (FR-006, research R18). 드로어에서 지울 수 없는 행(내 계정, 최고 관리자 계정, 다룰 수 없는 계정)은 고를 수 없다
  //   고른 것은 이 조건(쪽·검색) 안에서만 산다. 조건이 바뀌거나 지워져 목록에서 빠진 행은 고른 것에서 빠진다
  const rows = users.data?.content ?? []
  const canSelect = (u: AdminUser) => !u.protection && !u.superAdmin && !isSelf(u)
  const paramsKey = JSON.stringify(search.params)
  const [picked, setPicked] = useState<{ key: string; ids: number[] }>({ key: paramsKey, ids: [] })
  const selected =
    picked.key === paramsKey ? picked.ids.filter((id) => rows.some((u) => u.id === id && canSelect(u))) : []

  const openDeleting = (next: Deleting) => {
    setDeletingKey((key) => key + 1)
    setDeleting(next)
  }

  const bulkRemove = () =>
    openDeleting({
      ids: selected,
      title: t("bulkRemoveTitle", { count: selected.length }),
      description: t("bulkRemoveDescription"),
      notice: t("deletion.noticeBulk"),
      single: false,
    })

  // moa 018: 사유를 받아 지운다. 하나면 DELETE, 여럿이면 한꺼번에 지우기 (FR-023)
  const confirmDelete = (reason: string) => {
    const target = deleting
    if (!target) return
    run.mutate(async () => {
      try {
        if (target.single) await api.v1.userAdmin.remove(target.ids[0], reason)
        else await api.v1.userAdmin.bulkDelete(target.ids, reason)
      } catch (error) {
        // moa 021: 영구 정지 계정이 섞이면 아무것도 지우지 않았다. 그 계정들을 알린다 (A407 details.ids)
        const apiError = toApiError(error)
        if (apiError.code !== "A407") throw error
        const raw: unknown = apiError.details.ids
        const blockedIds = Array.isArray(raw) ? raw.map(Number) : []
        const loginIds = rows.filter((u) => blockedIds.includes(u.id)).map((u) => u.loginId)
        toast.error(t("suspension.bulkDeleteBlocked", { loginIds: loginIds.join(", ") }))
        return
      }
      setDeleting(undefined)
      setPicked({ key: paramsKey, ids: [] })
      if (openId !== undefined && target.ids.includes(openId)) setOpenId(undefined)
      toast.success(target.single ? t("removed") : t("bulkRemoved", { count: target.ids.length }))
    })
  }

  const toggleLock = async (u: AdminUser) => {
    const ok = await confirm({
      title: t(u.locked ? "unlockTitle" : "lockTitle", { loginId: u.loginId }),
      description: u.locked ? undefined : t("lockDescription"),
      destructive: !u.locked,
    })
    if (!ok) return
    run.mutate(async () => {
      await (u.locked ? api.v1.userAdmin.unlock(u.id) : api.v1.userAdmin.lock(u.id))
      toast.success(t(u.locked ? "unlocked" : "locked"))
    })
  }

  const resetPassword = async (u: AdminUser) => {
    if (!(await confirm({ title: t("resetTitle", { loginId: u.loginId }), description: t("resetDescription") }))) return
    run.mutate(async () => {
      const { temporaryPassword } = await api.v1.userAdmin.resetPassword(u.id)
      setPassword({ loginId: u.loginId, value: temporaryPassword })
    })
  }

  // moa 018: 하나 조회로 보낼 곳(noticeChannel)을 읽어 확인 창에 알린다 (주소 원문은 없다, FR-024)
  const remove = async (u: AdminUser) => {
    const detail = await api.v1.userAdmin.get(u.id).catch(() => undefined)
    openDeleting({
      ids: [u.id],
      title: t("removeTitle", { loginId: u.loginId }),
      description: t("removeDescription"),
      notice: noticeText(detail?.noticeChannel),
      // moa 021: 영구 정지 계정은 정지를 먼저 풀어야 지운다 (spec D4)
      blocked: isPermanentlySuspended(detail?.suspension ?? u.suspension) ? t("suspension.deleteBlocked") : undefined,
      single: true,
    })
  }

  // moa 018: 관리자가 지운 지 30일 안의 회원 복구 (FR-026). B508 같은 아이디의 계정, B401 복구할 수 없음
  const restore = useMutation({
    mutationFn: ({ id, unlock }: { id: number; unlock?: boolean; withdrawal?: boolean }) =>
      api.v1.userAdmin.restore(id, unlock),
    onSuccess: () => {
      setRestoringLocked(undefined)
      setDeletedOpenId(undefined)
      toast.success(t("deletion.restored"))
      void invalidate()
    },
    onError: (error, { withdrawal }) => {
      const code = toApiError(error).code
      if (code === "B508") toast.error(t("deletion.restoreLoginIdTaken"))
      // moa 018 US6-AC6: 탈퇴 예정 회원은 탈퇴한 지 30일이 지났다는 안내
      else if (code === "B401")
        toast.error(t(withdrawal ? "deletion.restoreWithdrawalUnavailable" : "deletion.restoreUnavailable"))
      else toast.error(errorText(error))
    },
  })

  const confirmRestore = async (u: AdminUser) => {
    // moa 2026-12-13: 잠긴 계정은 "잠금도 같이 풀기"가 있는 창으로 묻는다 (018 US5-AC15)
    if (u.locked) {
      setRestoringKey((key) => key + 1)
      setRestoringLocked(u)
      return
    }
    const withdrawal = u.pendingStatus === "WITHDRAWAL"
    const ok = await confirm({
      title: t("deletion.restoreTitle", { loginId: u.loginId }),
      description: t(withdrawal ? "deletion.cancelWithdrawalDescription" : "deletion.restoreDescription"),
      confirmLabel: t("deletion.restore"),
    })
    if (ok) restore.mutate({ id: u.id, withdrawal })
  }

  const columns: Column<AdminUser>[] = [
    {
      key: "loginId",
      header: t("loginId"),
      // moa: 소셜 계정은 아이디 뒤에 제공자 배지 (FR-004)
      cell: (u) => (
        <span className="flex flex-wrap items-center gap-1.5">
          <button type="button" className="text-left" onClick={() => setOpenId(u.id)}>
            {u.loginId}
          </button>
          <SocialBadges user={u} />
        </span>
      ),
    },
    { key: "name", header: t("name") },
    { key: "role", header: t("role"), kind: "status", cell: (u) => t(`roles.${u.role}`) },
    {
      key: "accessRoles",
      header: t("accessRoles"),
      cell: (u) => (
        <span className={u.superAdmin || u.accessRoles.length > 0 ? undefined : "text-muted-foreground"}>
          {rolesText(u, t)}
        </span>
      ),
    },
    { key: "status", header: t("status"), kind: "status", cell: (u) => <UserStatus user={u} /> },
    { key: "createdAt", header: t("createdAt"), kind: "datetime" },
  ]
  // moa 018: 파기 예정 계정 보기의 열. US6: 요청 시각, 탈퇴 예정은 사유 "—", 지운 관리자 계정은 완전 삭제 예정 "—"
  const deletedColumns: Column<AdminUser>[] = [
    {
      key: "loginId",
      header: t("loginId"),
      cell: (u) => (
        <button type="button" className="text-left break-all" onClick={() => setDeletedOpenId(u.id)}>
          {u.loginId}
        </button>
      ),
    },
    { key: "name", header: t("name") },
    { key: "role", header: t("role"), kind: "status", cell: (u) => t(`roles.${u.role}`) },
    { key: "requestedAt", header: t("deletion.requestedAt"), kind: "datetime" },
    {
      key: "deletedReason",
      header: t("deletion.reason"),
      cell: (u) => <span className="line-clamp-1 max-w-64 break-all">{u.deletedReason ?? t("deletion.empty")}</span>,
    },
    {
      key: "purgeAt",
      header: t("deletion.purgeAt"),
      kind: "datetime",
      cell: (u) => (u.purgeAt ? formatDateTime(u.purgeAt) : t("deletion.empty")),
    },
    // moa 2026-12-13: 잠긴 채 지운 계정을 목록에서 알아본다 (018 US5-AC15). US6: 탈퇴 예정·삭제 예정·파기 안 함
    { key: "status", header: t("status"), kind: "status", cell: (u) => pendingText(u, t) },
  ]
  // 드로어는 목록의 최신 값을 본다 (바꾸면 목록을 다시 읽는다)
  const opened = deletedView ? undefined : users.data?.content.find((u) => u.id === openId)
  const deletedOpened = deletedView ? users.data?.content.find((u) => u.id === deletedOpenId) : undefined

  return (
    <ListPage
      title={t("title")}
      description={t.rich("description", { link: (chunks) => <Link href="/admin/roles">{chunks}</Link> })}
      actions={
        <Button onClick={() => setCreating(true)}>
          <Plus />
          {t("create")}
        </Button>
      }
      search={
        <SearchPanel search={search}>
          <SearchRow>
            <SearchField label={t("role")}>
              <ChoiceFilter name="role" options={ROLES.map((r) => ({ value: r, label: t(`roles.${r}`) }))} />
            </SearchField>
            {deletedView && (
              <SearchField label={t("status")}>
                <ChoiceFilter
                  name="pending"
                  options={PENDING_FILTERS.map((s) => ({ value: s, label: t(`deletion.pendingStatus.${s}`) }))}
                />
              </SearchField>
            )}
            {!deletedView && (
              <SearchField label={t("status")}>
                <ChoiceFilter
                  name="locked"
                  options={[
                    { value: "false", label: t("statusActive") },
                    { value: "true", label: t("statusLocked") },
                  ]}
                />
              </SearchField>
            )}
            {!deletedView && (
              <SearchField label={t("suspension.section")}>
                <ChoiceFilter name="suspended" options={[{ value: "true", label: t("suspension.filterSuspended") }]} />
              </SearchField>
            )}
          </SearchRow>
          <SearchField label={t("keyword")}>
            <KeywordFilter name="keyword" placeholder={t("keywordPlaceholder")} />
          </SearchField>
        </SearchPanel>
      }
    >
      <div className="flex flex-col gap-2">
        {/* moa 018: "계정"·"파기 예정 계정" 보기 (US5-AC6, US6) */}
        <SegmentedButtons
          aria-label={t("views.label")}
          items={[
            { value: "", label: t("views.active") },
            { value: "true", label: t("views.deleted") },
          ]}
          value={search.filters.deleted}
          onChange={(value) => search.submit({ deleted: value, locked: "", suspended: "", pending: "" })}
        />
        {deletedView ? (
          <DataTable
            caption={t("views.deleted")}
            columns={deletedColumns}
            query={users}
            search={search}
            rowKey={(u) => u.id}
            onRowClick={(u) => setDeletedOpenId(u.id)}
          />
        ) : (
          <>
            {/* 일괄 처리 줄은 늘 같은 자리·높이 (001-admin-menus FR-010) */}
            <BulkToolbar
              label={t("bulkToolbar")}
              selected={selected.length > 0 ? t("bulkSelected", { count: selected.length }) : t("bulkHint")}
            >
              <Button
                size="sm"
                variant="outline"
                disabled={selected.length === 0 || run.isPending}
                onClick={bulkRemove}
              >
                {t("remove")}
              </Button>
            </BulkToolbar>
            <DataTable
              caption={t("title")}
              columns={columns}
              query={users}
              search={search}
              rowKey={(u) => u.id}
              onRowClick={(u) => setOpenId(u.id)}
              selection={{
                selected,
                onChange: (ids) => setPicked({ key: paramsKey, ids: ids.map(Number) }),
                canSelect,
                rowLabel: (u) => u.loginId,
              }}
            />
          </>
        )}
      </div>
      <DeleteReasonDialog
        key={`delete-${deletingKey}`}
        open={!!deleting}
        title={deleting?.title ?? ""}
        description={deleting?.description ?? ""}
        notice={deleting?.notice}
        blocked={deleting?.blocked}
        pending={run.isPending}
        onCancel={() => setDeleting(undefined)}
        onConfirm={confirmDelete}
      />
      <RestoreLockedDialog
        key={`restore-${restoringKey}`}
        user={restoringLocked}
        pending={restore.isPending}
        onCancel={() => setRestoringLocked(undefined)}
        onConfirm={(unlock) => {
          if (!restoringLocked) return
          restore.mutate({ id: restoringLocked.id, unlock, withdrawal: restoringLocked.pendingStatus === "WITHDRAWAL" })
        }}
      />
      <DeletedUserDrawer
        user={deletedOpened}
        pending={restore.isPending}
        onClose={() => setDeletedOpenId(undefined)}
        onRestore={() => deletedOpened && void confirmRestore(deletedOpened)}
      />
      <CreateUserDrawer open={creating} onOpenChange={setCreating} />
      <UserDrawer
        user={opened}
        onClose={() => setOpenId(undefined)}
        isSelf={!!opened && isSelf(opened)}
        extraActions={extraActions}
        onToggleLock={() => opened && void toggleLock(opened)}
        onResetPassword={() => opened && void resetPassword(opened)}
        onRemove={() => opened && void remove(opened)}
      />
      <TemporaryPasswordDialog
        value={password?.value}
        loginId={password?.loginId}
        onClose={() => setPassword(undefined)}
      />
      <UserExtraDialogs />
    </ListPage>
  )
}
