import { z } from "zod"
import type { GuildDetail, GuildJoinPolicy, GuildSaveRequest } from "@/types/guild"

// 길드 만들기·고치기 (specs/024-guild FR-001, 화면 "길드 만들기 창")
//   규칙은 백엔드 GuildRequest와 같다: 이름 2~20자, 소개 500자까지
export const GUILD_POLICIES: GuildJoinPolicy[] = ["OPEN", "APPROVAL", "INVITE_ONLY"]
export const GUILD_NAME_MAX = 20
export const GUILD_DESCRIPTION_MAX = 500

export const guildSchema = z.object({
  name: z
    .string()
    .refine((v) => v.trim().length >= 2, "guild.form.nameRange")
    .refine((v) => v.trim().length <= GUILD_NAME_MAX, "guild.form.nameRange"),
  description: z.string().max(GUILD_DESCRIPTION_MAX, "guild.form.descriptionMax"),
  gameCode: z.string(),
  joinPolicy: z.enum(["OPEN", "APPROVAL", "INVITE_ONLY"]),
})

export type GuildInput = z.infer<typeof guildSchema>

export const emptyGuildInput: GuildInput = { name: "", description: "", gameCode: "", joinPolicy: "OPEN" }

export function toGuildInput(guild: GuildDetail): GuildInput {
  return {
    name: guild.name,
    description: guild.description,
    gameCode: guild.gameCode ?? "",
    joinPolicy: guild.joinPolicy,
  }
}

export function toGuildSaveRequest(values: GuildInput): GuildSaveRequest {
  return {
    name: values.name.trim(),
    description: values.description.trim(),
    gameCode: values.gameCode || null,
    joinPolicy: values.joinPolicy,
  }
}
