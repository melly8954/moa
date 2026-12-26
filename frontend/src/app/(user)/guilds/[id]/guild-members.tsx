"use client"

import { useQueryClient } from "@tanstack/react-query"
import { Crown, MoreHorizontal, Shield, ShieldOff, UserMinus } from "lucide-react"
import { useTranslations } from "next-intl"
import { toast } from "sonner"
import { api } from "@/api"
import { GuildRoleMark } from "@/components/guild/guild-display"
import { confirm } from "@/components/kit/confirm-dialog"
import { Button } from "@/components/ui/button"
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu"
import { useErrorMessages } from "@/lib/error-messages"
import { useMe } from "@/lib/me"
import type { GuildDetail, GuildMember } from "@/types/guild"
import { guildDetailKey } from "./use-guild"

// 길드원 목록 (specs/024-guild 화면 "길드 화면"): 닉네임, 역할. 길드장·운영진·길드원 순
//   길드장은 길드원마다 운영진으로 올리기·내리기, 길드장 넘기기, 내보내기를 한다 (US5-AC3~AC5)
//   운영진은 길드원(역할 없음)만 내보낸다 (US5-AC4)
export function GuildMembers({ guild }: { guild: GuildDetail }) {
  const t = useTranslations("guild.members")
  const myId = useMe().data?.id
  const relation = guild.me.relation

  return (
    <section aria-labelledby="guild-members" className="flex min-w-0 flex-col gap-2">
      <h2 id="guild-members" className="text-meta font-medium text-muted-foreground">
        {t("title", { count: guild.memberCount, capacity: guild.capacity })}
      </h2>
      <ul className="flex flex-col divide-y overflow-hidden rounded-xl border bg-card">
        {guild.members.map((member) => {
          const canManage =
            member.userId !== myId && (relation === "OWNER" || (relation === "MANAGER" && member.role === "MEMBER"))
          return (
            <li key={member.userId} className="flex items-center gap-2 px-3 py-2 text-sm">
              <span className="min-w-0 flex-1 truncate font-medium wrap-anywhere">{member.displayName}</span>
              <GuildRoleMark role={member.role} />
              {canManage && <MemberMenu guild={guild} member={member} owner={relation === "OWNER"} />}
            </li>
          )
        })}
      </ul>
    </section>
  )
}

function MemberMenu({ guild, member, owner }: { guild: GuildDetail; member: GuildMember; owner: boolean }) {
  const t = useTranslations("guild.members")
  const queryClient = useQueryClient()
  const { describeError } = useErrorMessages()

  const run = async (action: () => Promise<GuildDetail | void>, done: string) => {
    try {
      const result = await action()
      if (result) queryClient.setQueryData(guildDetailKey(guild.id), result)
      else await queryClient.invalidateQueries({ queryKey: guildDetailKey(guild.id), exact: true })
      toast.success(done)
    } catch (error) {
      toast.error(describeError(error).message)
    }
  }

  const kick = async () => {
    const ok = await confirm({
      title: t("kickTitle", { name: member.displayName }),
      description: t("kickDescription"),
      confirmLabel: t("kick"),
      destructive: true,
    })
    if (ok) await run(() => api.v1.guild.kick(guild.id, member.userId), t("kicked", { name: member.displayName }))
  }

  const transfer = async () => {
    const ok = await confirm({
      title: t("transferTitle", { name: member.displayName }),
      description: t("transferDescription"),
      confirmLabel: t("transfer"),
    })
    if (ok)
      await run(
        () => api.v1.guild.transferOwner(guild.id, member.userId),
        t("transferred", { name: member.displayName }),
      )
  }

  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        render={<Button size="icon-sm" variant="ghost" aria-label={t("menuOf", { name: member.displayName })} />}
      >
        <MoreHorizontal aria-hidden />
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="min-w-48">
        {owner && member.role === "MEMBER" && (
          <DropdownMenuItem
            onClick={() =>
              void run(
                () => api.v1.guild.changeRole(guild.id, member.userId, "MANAGER"),
                t("promoted", { name: member.displayName }),
              )
            }
          >
            <Shield aria-hidden />
            {t("promote")}
          </DropdownMenuItem>
        )}
        {owner && member.role === "MANAGER" && (
          <DropdownMenuItem
            onClick={() =>
              void run(
                () => api.v1.guild.changeRole(guild.id, member.userId, "MEMBER"),
                t("demoted", { name: member.displayName }),
              )
            }
          >
            <ShieldOff aria-hidden />
            {t("demote")}
          </DropdownMenuItem>
        )}
        {owner && (
          <DropdownMenuItem onClick={() => void transfer()}>
            <Crown aria-hidden />
            {t("transfer")}
          </DropdownMenuItem>
        )}
        {owner && <DropdownMenuSeparator />}
        <DropdownMenuItem variant="destructive" onClick={() => void kick()}>
          <UserMinus aria-hidden />
          {t("kick")}
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
