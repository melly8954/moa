"use client"

import { useTranslations } from "next-intl"
import { useState } from "react"
import { SideDrawer } from "@/components/kit/side-drawer"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import { Checkbox } from "@/components/ui/checkbox"
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { Field, FieldDescription, FieldError, FieldLabel } from "@/components/ui/field"
import { Textarea } from "@/components/ui/textarea"
import { formatDateTime } from "@/lib/format"
import type { AdminUser, NoticeChannel } from "@/types/user-admin"

// moa 018: 관리자가 지운 회원 (specs/018-member-withdrawal US5, FR-023~FR-026, contracts/screens.md)
//   지우기 확인 창은 사유(2~200자)를 받고, 보낼 주소가 있는지 알린다. 사유는 회원 알림 메일에 들어간다
//   "삭제된 계정" 드로어는 지운 시각·사유·완전 삭제 예정을 보이고, 회원이고 30일 안이면 복구한다
//   moa 2026-12-13 (US5-AC15): 잠긴 계정이면 드로어에 "잠김"을 보이고, 복구 확인 창에 "잠금도 같이 풀기"(기본 켜짐)를 둔다

const REASON_MIN = 2
const REASON_MAX = 200

export function isReasonValid(reason: string) {
  const length = reason.trim().length
  return length >= REASON_MIN && length <= REASON_MAX
}

// 확인 창이 열릴 때마다 새로 그려 입력을 비운다 (부르는 쪽이 key로 다시 그린다)
export function DeleteReasonDialog({
  open,
  title,
  description,
  notice,
  blocked,
  pending,
  onCancel,
  onConfirm,
}: {
  open: boolean
  title: string
  description: string
  notice?: string
  // moa 021: 지울 수 없는 이유(영구 정지). 있으면 그 문구를 보이고 삭제 단추를 끈다 (specs/021-member-suspension D4)
  blocked?: string
  pending: boolean
  onCancel: () => void
  onConfirm: (reason: string) => void
}) {
  const t = useTranslations("userAdmin")
  const [reason, setReason] = useState("")
  const [touched, setTouched] = useState(false)
  const valid = isReasonValid(reason)
  const showError = touched && !valid

  return (
    <Dialog open={open} onOpenChange={(next) => !next && onCancel()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle className="[overflow-wrap:anywhere] break-keep">{title}</DialogTitle>
          <DialogDescription className="break-keep">{description}</DialogDescription>
        </DialogHeader>
        <Field data-invalid={showError}>
          <FieldLabel htmlFor="delete-reason">{t("deletion.reason")}</FieldLabel>
          <Textarea
            id="delete-reason"
            value={reason}
            maxLength={REASON_MAX}
            rows={3}
            aria-invalid={showError}
            aria-describedby={showError ? "delete-reason-help delete-reason-error" : "delete-reason-help"}
            onChange={(event) => setReason(event.target.value)}
            onBlur={() => setTouched(true)}
          />
          <FieldDescription id="delete-reason-help">
            {t("deletion.reasonHelp", { count: reason.trim().length })}
          </FieldDescription>
          {showError && <FieldError id="delete-reason-error">{t("deletion.reasonRule")}</FieldError>}
        </Field>
        {notice && (
          <Alert>
            <AlertDescription className="break-keep">{notice}</AlertDescription>
          </Alert>
        )}
        {blocked && (
          <Alert variant="destructive">
            <AlertDescription className="break-keep">{blocked}</AlertDescription>
          </Alert>
        )}
        <DialogFooter>
          <Button variant="outline" onClick={onCancel}>
            {t("cancel")}
          </Button>
          <Button
            variant="destructive"
            disabled={!valid || pending || !!blocked}
            onClick={() => onConfirm(reason.trim())}
          >
            {t("remove")}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}

// 보낼 곳 안내 문구 (주소 원문은 서버가 주지 않는다)
export function useNoticeText() {
  const t = useTranslations("userAdmin.deletion")
  return (channel?: NoticeChannel | null) => {
    if (channel === "MEMBER_EMAIL") return t("noticeMemberEmail")
    if (channel === "SOCIAL_EMAIL") return t("noticeSocialEmail")
    if (channel === "NONE") return t("noticeNone")
    return undefined
  }
}

// moa 018 US6: 파기 예정 계정의 상태 글 (탈퇴 예정, 삭제 예정, 삭제됨 · 파기 안 함). 잠겼으면 "잠김"을 덧붙인다
export function pendingText(user: AdminUser, t: ReturnType<typeof useTranslations<"userAdmin">>) {
  const parts = [
    user.pendingStatus ? t(`deletion.pendingStatus.${user.pendingStatus}`) : "",
    user.locked ? t("statusLocked") : "",
  ]
  return parts.filter(Boolean).join(" · ")
}

export function DeletedUserDrawer({
  user,
  pending,
  onClose,
  onRestore,
}: {
  user?: AdminUser
  pending: boolean
  onClose: () => void
  onRestore: () => void
}) {
  const t = useTranslations("userAdmin")
  const withdrawal = user?.pendingStatus === "WITHDRAWAL"
  return (
    <SideDrawer
      open={!!user}
      onOpenChange={(open) => !open && onClose()}
      title={<span className="break-all">{user?.loginId}</span>}
      footer={
        user?.restorable ? (
          <Button disabled={pending} onClick={onRestore}>
            {t("deletion.restore")}
          </Button>
        ) : undefined
      }
    >
      {user && (
        <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-3 text-sm">
          <dt className="text-muted-foreground">{t("name")}</dt>
          <dd className="break-all">{user.name}</dd>
          <dt className="text-muted-foreground">{t("role")}</dt>
          <dd>{t(`roles.${user.role}`)}</dd>
          {/* moa 018 US6: 탈퇴 예정은 탈퇴한 시각, 사유 "—" */}
          <dt className="text-muted-foreground">{t(withdrawal ? "deletion.withdrawnAt" : "deletion.deletedAt")}</dt>
          <dd>{formatDateTime(user.requestedAt ?? user.deletedAt ?? "")}</dd>
          <dt className="text-muted-foreground">{t("deletion.reason")}</dt>
          <dd className="[overflow-wrap:anywhere] break-keep whitespace-pre-wrap">
            {user.deletedReason ?? t("deletion.empty")}
          </dd>
          <dt className="text-muted-foreground">{t("deletion.purgeAt")}</dt>
          <dd>{user.purgeAt ? formatDateTime(user.purgeAt) : t("deletion.empty")}</dd>
          <dt className="text-muted-foreground">{t("status")}</dt>
          <dd>{pendingText(user, t)}</dd>
        </dl>
      )}
      {user && !user.restorable && (
        <Alert className="mt-4">
          <AlertDescription className="break-keep">
            {t(withdrawal ? "deletion.withdrawalNotRestorable" : "deletion.notRestorable")}
          </AlertDescription>
        </Alert>
      )}
    </SideDrawer>
  )
}

// moa 2026-12-13: 잠긴 계정을 복구할 때 묻는 창 (specs/018-member-withdrawal US5-AC15). 잠기지 않은 계정은 기존 확인 창을 쓴다
//   "잠금도 같이 풀기"는 기본 켜짐. 끄면 복구만 하고 잠금은 남는다(복구 메일도 "아직 로그인이 제한돼 있다"로 간다)
//   열릴 때마다 새로 그려 체크를 기본값으로 되돌린다 (부르는 쪽이 key로 다시 그린다)
export function RestoreLockedDialog({
  user,
  pending,
  onCancel,
  onConfirm,
}: {
  user?: AdminUser
  pending: boolean
  onCancel: () => void
  onConfirm: (unlock: boolean) => void
}) {
  const t = useTranslations("userAdmin")
  const [unlock, setUnlock] = useState(true)
  return (
    <Dialog open={!!user} onOpenChange={(next) => !next && onCancel()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle className="[overflow-wrap:anywhere] break-keep">
            {t("deletion.restoreTitle", { loginId: user?.loginId ?? "" })}
          </DialogTitle>
          {/* moa 018 US6: 탈퇴 예정 회원은 탈퇴 취소 안내 (사유가 없다) */}
          <DialogDescription className="break-keep">
            {t(
              user?.pendingStatus === "WITHDRAWAL"
                ? "deletion.cancelWithdrawalLockedDescription"
                : "deletion.restoreLockedDescription",
            )}
          </DialogDescription>
        </DialogHeader>
        <Field orientation="horizontal">
          <Checkbox id="restore-unlock" checked={unlock} onCheckedChange={(checked) => setUnlock(checked === true)} />
          <FieldLabel htmlFor="restore-unlock" className="font-normal">
            {t("deletion.restoreUnlock")}
          </FieldLabel>
        </Field>
        {!unlock && (
          <Alert>
            <AlertDescription className="break-keep">{t("deletion.restoreStillLocked")}</AlertDescription>
          </Alert>
        )}
        <DialogFooter>
          <Button variant="outline" onClick={onCancel}>
            {t("cancel")}
          </Button>
          <Button disabled={pending} onClick={() => onConfirm(unlock)}>
            {t("deletion.restore")}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
