"use client"

import { useQueryClient } from "@tanstack/react-query"
import { Hash, MoreHorizontal, Pencil, Plus, Trash2 } from "lucide-react"
import { useTranslations } from "next-intl"
import { useState } from "react"
import { toast } from "sonner"
import { api } from "@/api"
import { toApiError } from "@/api/error"
import { confirm } from "@/components/kit/confirm-dialog"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from "@/components/ui/dropdown-menu"
import { Field, FieldLabel } from "@/components/ui/field"
import { Input } from "@/components/ui/input"
import { useErrorMessages } from "@/lib/error-messages"
import { cn } from "@/lib/utils"
import type { GuildChannel, GuildDetail } from "@/types/guild"
import { guildDetailKey } from "./use-guild"

const CHANNEL_NAME_MAX = 20

// 채널 목록 (specs/024-guild US3-AC3, US6-AC2~AC4)
//   지금 채널은 aria-current, 보지 않는 채널에 새 메시지가 오면 점 표시(FR-017, 이 화면을 연 동안만)
//   길드장·운영진은 채널 더하기, 이름 바꾸기, 지우기(한 번 더 묻는다)를 한다
export function ChannelList({
  guild,
  selectedId,
  unread,
  manager,
  onSelect,
}: {
  guild: GuildDetail
  selectedId: number
  unread: ReadonlySet<number>
  manager: boolean
  onSelect: (channelId: number) => void
}) {
  const t = useTranslations("guild.channels")
  const [editing, setEditing] = useState<GuildChannel | "new" | null>(null)

  return (
    <nav aria-labelledby="guild-channels" className="flex min-w-0 flex-col gap-2">
      <div className="flex items-center justify-between gap-2">
        <h2 id="guild-channels" className="text-meta font-medium text-muted-foreground">
          {t("title")}
        </h2>
        {manager && (
          <Button
            size="icon-sm"
            variant="ghost"
            aria-label={t("add")}
            title={t("add")}
            onClick={() => setEditing("new")}
          >
            <Plus aria-hidden />
          </Button>
        )}
      </div>
      <ul className="flex flex-row gap-1 overflow-x-auto lg:flex-col lg:overflow-visible">
        {guild.channels.map((channel) => {
          const current = channel.id === selectedId
          const fresh = !current && unread.has(channel.id)
          return (
            <li key={channel.id} className="flex shrink-0 items-center gap-1">
              <button
                type="button"
                aria-current={current ? "page" : undefined}
                onClick={() => onSelect(channel.id)}
                className={cn(
                  "flex h-9 min-w-0 flex-1 items-center gap-1.5 rounded-lg px-2 text-sm outline-none focus-visible:ring-3 focus-visible:ring-ring/50",
                  current ? "bg-muted font-medium text-foreground" : "text-muted-foreground hover:bg-muted/60",
                  fresh && "font-medium text-foreground",
                )}
              >
                <Hash className="size-4 shrink-0" aria-hidden />
                <span className="truncate">{channel.name}</span>
                {fresh && (
                  <>
                    <span className="ml-auto size-2 shrink-0 rounded-full bg-primary" aria-hidden />
                    <span className="sr-only">{t("unread")}</span>
                  </>
                )}
              </button>
              {manager && <ChannelMenu guild={guild} channel={channel} onRename={() => setEditing(channel)} />}
            </li>
          )
        })}
      </ul>
      {editing && (
        <ChannelNameDialog
          guildId={guild.id}
          channel={editing === "new" ? null : editing}
          onClose={() => setEditing(null)}
          onCreated={onSelect}
        />
      )}
    </nav>
  )
}

function ChannelMenu({
  guild,
  channel,
  onRename,
}: {
  guild: GuildDetail
  channel: GuildChannel
  onRename: () => void
}) {
  const t = useTranslations("guild.channels")
  const queryClient = useQueryClient()
  const { describeError } = useErrorMessages()

  const remove = async () => {
    const ok = await confirm({
      title: t("deleteTitle", { name: channel.name }),
      description: t("deleteDescription"),
      confirmLabel: t("delete"),
      destructive: true,
    })
    if (!ok) return
    try {
      await api.v1.guild.deleteChannel(guild.id, channel.id)
      toast.success(t("deleted", { name: channel.name }))
      await queryClient.invalidateQueries({ queryKey: guildDetailKey(guild.id), exact: true })
    } catch (error) {
      toast.error(describeError(error).message)
    }
  }

  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        render={<Button size="icon-sm" variant="ghost" aria-label={t("menuOf", { name: channel.name })} />}
      >
        <MoreHorizontal aria-hidden />
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end">
        <DropdownMenuItem onClick={onRename}>
          <Pencil aria-hidden />
          {t("rename")}
        </DropdownMenuItem>
        <DropdownMenuItem variant="destructive" disabled={guild.channels.length <= 1} onClick={() => void remove()}>
          <Trash2 aria-hidden />
          {t("delete")}
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}

// 채널 더하기·이름 바꾸기 창. 1~20자
function ChannelNameDialog({
  guildId,
  channel,
  onClose,
  onCreated,
}: {
  guildId: number
  channel: GuildChannel | null
  onClose: () => void
  onCreated: (channelId: number) => void
}) {
  const t = useTranslations("guild.channels")
  const queryClient = useQueryClient()
  const { describeError } = useErrorMessages()
  const [name, setName] = useState(channel?.name ?? "")
  const [error, setError] = useState<string>()
  const [busy, setBusy] = useState(false)
  const trimmed = name.trim()
  const invalid = trimmed.length < 1 || trimmed.length > CHANNEL_NAME_MAX

  const submit = async () => {
    if (invalid || busy) return
    setBusy(true)
    setError(undefined)
    try {
      if (channel) {
        await api.v1.guild.renameChannel(guildId, channel.id, trimmed)
        toast.success(t("renamed"))
      } else {
        const created = await api.v1.guild.createChannel(guildId, trimmed)
        toast.success(t("created", { name: created.name }))
        onCreated(created.id)
      }
      await queryClient.invalidateQueries({ queryKey: guildDetailKey(guildId), exact: true })
      onClose()
    } catch (e) {
      setError(describeError(toApiError(e)).message)
      setBusy(false)
    }
  }

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>{t(channel ? "renameTitle" : "addTitle")}</DialogTitle>
          <DialogDescription>{t("nameHint", { max: CHANNEL_NAME_MAX })}</DialogDescription>
        </DialogHeader>
        <form
          className="flex flex-col gap-4"
          onSubmit={(e) => {
            e.preventDefault()
            void submit()
          }}
        >
          {error && (
            <Alert variant="destructive">
              <AlertDescription>{error}</AlertDescription>
            </Alert>
          )}
          <Field>
            <FieldLabel htmlFor="guild-channel-name">{t("name")}</FieldLabel>
            <Input
              id="guild-channel-name"
              value={name}
              autoFocus
              maxLength={CHANNEL_NAME_MAX + 5}
              autoComplete="off"
              onChange={(e) => setName(e.target.value)}
            />
          </Field>
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              {t("cancel")}
            </Button>
            <Button type="submit" disabled={invalid || busy} aria-busy={busy}>
              {t(channel ? "save" : "add")}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}
