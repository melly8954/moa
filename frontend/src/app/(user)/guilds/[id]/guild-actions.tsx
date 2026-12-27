"use client"

import { useQueryClient } from "@tanstack/react-query"
import { LogIn, LogOut, Pencil, Settings, Trash2, UserPlus } from "lucide-react"
import { usePathname, useRouter } from "next/navigation"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { toast } from "sonner"
import { api } from "@/api"
import { GuildFormDialog } from "@/components/guild/guild-form-dialog"
import { confirm } from "@/components/kit/confirm-dialog"
import { MemberSearchDialog } from "@/components/member/member-search-dialog"
import { Button } from "@/components/ui/button"
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu"
import { Field, FieldDescription, FieldLabel } from "@/components/ui/field"
import { Textarea } from "@/components/ui/textarea"
import { useErrorMessages } from "@/lib/error-messages"
import { signInPath } from "@/lib/next-path"
import { toGuildInput } from "@/lib/schemas/guild"
import { useAuthStore } from "@/stores/auth"
import type { GuildDetail } from "@/types/guild"
import { GUILDS_PATH, guildDetailKey } from "./use-guild"

const APPLY_MESSAGE_MAX = 200

// 길드원이 아닌 사람의 동작 (US2-AC3·AC4·AC8): 가입(공개), 신청·신청 취소(승인), 로그인(로그인 전)
//   내보내진 회원(BANNED)은 들어올 수 없다고 보인다
export function JoinActions({ guild }: { guild: GuildDetail }) {
  const t = useTranslations("guild.join")
  const router = useRouter()
  const pathname = usePathname()
  const queryClient = useQueryClient()
  const { describeError } = useErrorMessages()
  const signedIn = useAuthStore((s) => s.status === "signedIn")
  const [busy, setBusy] = useState(false)
  const [applying, setApplying] = useState(false)

  if (!signedIn)
    return (
      <Button onClick={() => router.push(signInPath(pathname))}>
        <LogIn aria-hidden />
        {t("signInToJoin")}
      </Button>
    )
  if (guild.me.relation === "BANNED") return <p className="text-sm text-muted-foreground">{t("banned")}</p>

  const run = async (action: () => Promise<GuildDetail | void>, done: string) => {
    setBusy(true)
    try {
      const result = await action()
      if (result) queryClient.setQueryData(guildDetailKey(guild.id), result)
      else await queryClient.invalidateQueries({ queryKey: guildDetailKey(guild.id), exact: true })
      void queryClient.invalidateQueries({ queryKey: ["guilds", "me"] })
      toast.success(done)
    } catch (error) {
      toast.error(describeError(error).message)
    } finally {
      setBusy(false)
    }
  }

  if (guild.me.relation === "PENDING")
    return (
      <Button
        variant="outline"
        disabled={busy}
        onClick={() => void run(() => api.v1.guild.cancelApplication(guild.id), t("cancelled"))}
      >
        {t("cancelApplication")}
      </Button>
    )
  if (guild.joinPolicy === "OPEN")
    return (
      <Button disabled={busy} onClick={() => void run(() => api.v1.guild.join(guild.id), t("joined"))}>
        {t("join")}
      </Button>
    )
  return (
    <>
      <Button disabled={busy} onClick={() => setApplying(true)}>
        {t("apply")}
      </Button>
      {applying && (
        <ApplyDialog
          guild={guild}
          onClose={() => setApplying(false)}
          onApply={(message) => run(() => api.v1.guild.apply(guild.id, message).then(() => undefined), t("applied"))}
        />
      )}
    </>
  )
}

function ApplyDialog({
  guild,
  onClose,
  onApply,
}: {
  guild: GuildDetail
  onClose: () => void
  onApply: (message: string) => Promise<void>
}) {
  const t = useTranslations("guild.join")
  const [message, setMessage] = useState("")
  const [busy, setBusy] = useState(false)
  const tooLong = message.length > APPLY_MESSAGE_MAX
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>{t("applyTitle", { name: guild.name })}</DialogTitle>
          <DialogDescription>{t("applyDescription")}</DialogDescription>
        </DialogHeader>
        <form
          className="flex flex-col gap-4"
          onSubmit={async (e) => {
            e.preventDefault()
            if (tooLong || busy) return
            setBusy(true)
            await onApply(message.trim())
            onClose()
          }}
        >
          <Field data-invalid={tooLong}>
            <FieldLabel htmlFor="guild-apply-message">{t("message")}</FieldLabel>
            <Textarea
              id="guild-apply-message"
              value={message}
              rows={3}
              className="resize-none"
              placeholder={t("messagePlaceholder")}
              aria-invalid={tooLong}
              onChange={(e) => setMessage(e.target.value)}
            />
            <FieldDescription className="tabular-nums">
              {t("messageCount", { count: message.length, max: APPLY_MESSAGE_MAX })}
            </FieldDescription>
          </Field>
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              {t("cancel")}
            </Button>
            <Button type="submit" disabled={tooLong || busy} aria-busy={busy}>
              {t("submitApply")}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}

// 길드원의 동작: 회원 초대(길드장·운영진), 길드 관리 메뉴(길드장: 정보 고치기, 해산), 나가기
//   되돌리기 어려운 동작은 한 번 더 묻는다: 나가기, 해산, 승인에서 다른 방식으로 바꾸기
export function MemberActions({ guild }: { guild: GuildDetail }) {
  const t = useTranslations("guild")
  const router = useRouter()
  const queryClient = useQueryClient()
  const { describeError } = useErrorMessages()
  const [inviting, setInviting] = useState(false)
  const [editing, setEditing] = useState(false)
  const [busy, setBusy] = useState(false)
  const owner = guild.me.relation === "OWNER"
  const manager = owner || guild.me.relation === "MANAGER"
  const alone = guild.memberCount <= 1

  const leaveTo = (message: string) => {
    queryClient.removeQueries({ queryKey: guildDetailKey(guild.id) })
    void queryClient.invalidateQueries({ queryKey: ["guilds"] })
    toast.success(message)
    router.replace(GUILDS_PATH)
  }

  const leave = async () => {
    if (owner && !alone) {
      toast.error(t("actions.ownerCannotLeave"))
      return
    }
    const ok = await confirm({
      title: t("actions.leaveTitle", { name: guild.name }),
      description: owner ? t("actions.leaveLastDescription") : t("actions.leaveDescription"),
      confirmLabel: t("actions.leave"),
      destructive: true,
    })
    if (!ok) return
    setBusy(true)
    try {
      await api.v1.guild.leave(guild.id)
      leaveTo(t("actions.left"))
    } catch (error) {
      toast.error(describeError(error).message)
      setBusy(false)
    }
  }

  const disband = async () => {
    const ok = await confirm({
      title: t("actions.disbandTitle", { name: guild.name }),
      description: t("actions.disbandDescription"),
      confirmLabel: t("actions.disband"),
      destructive: true,
    })
    if (!ok) return
    setBusy(true)
    try {
      await api.v1.guild.disband(guild.id)
      leaveTo(t("actions.disbanded"))
    } catch (error) {
      toast.error(describeError(error).message)
      setBusy(false)
    }
  }

  return (
    <>
      {manager && (
        <Button variant="soft" onClick={() => setInviting(true)}>
          <UserPlus aria-hidden />
          {t("invite.open")}
        </Button>
      )}
      {owner && (
        <DropdownMenu>
          <DropdownMenuTrigger render={<Button variant="outline" disabled={busy} />}>
            <Settings aria-hidden />
            {t("actions.menu")}
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end" className="min-w-48">
            <DropdownMenuItem onClick={() => setEditing(true)}>
              <Pencil aria-hidden />
              {t("actions.edit")}
            </DropdownMenuItem>
            <DropdownMenuSeparator />
            <DropdownMenuItem variant="destructive" onClick={() => void disband()}>
              <Trash2 aria-hidden />
              {t("actions.disband")}
            </DropdownMenuItem>
          </DropdownMenuContent>
        </DropdownMenu>
      )}
      <Button variant="outline" disabled={busy} onClick={() => void leave()}>
        <LogOut aria-hidden />
        {t("actions.leave")}
      </Button>
      <MemberSearchDialog
        open={inviting}
        onOpenChange={setInviting}
        title={t("invite.title")}
        description={t("invite.description", { name: guild.name })}
        onInvite={async (member) => {
          await api.v1.guild.invite(guild.id, member.userId)
          toast.success(t("invite.sent", { name: member.nickname }))
        }}
      />
      {editing && (
        <GuildFormDialog
          open={editing}
          onOpenChange={setEditing}
          mode="edit"
          initial={toGuildInput(guild)}
          onSubmit={async (data) => {
            if (
              guild.joinPolicy === "APPROVAL" &&
              data.joinPolicy !== "APPROVAL" &&
              !(await confirm({
                title: t("actions.policyTitle"),
                description: t("actions.policyDescription"),
                confirmLabel: t("actions.policyConfirm"),
              }))
            )
              return undefined
            return api.v1.guild.modify(guild.id, data)
          }}
          onSaved={(saved) => {
            queryClient.setQueryData(guildDetailKey(guild.id), saved)
            toast.success(t("actions.saved"))
            setEditing(false)
          }}
        />
      )}
    </>
  )
}
