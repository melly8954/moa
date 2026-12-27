import { type Browser, type BrowserContext, expect, type Page, type Route, test } from "@playwright/test"
import { signedIn } from "./support/api"
import { expectNoSeriousA11yViolations } from "./support/layout"

// 길드 (specs/024-guild spec.md "e2e로 확인할 흐름", T085)
//   party.spec.ts처럼 한 테스트 안에서 함께 쓰는 가짜 백엔드(Backend)를 두고, 회원마다 브라우저 문맥을 따로 연다
//   REST는 page.route로, 실시간 연결(STOMP over WebSocket)은 page.routeWebSocket으로 흉내 낸다
//   권한·상한·오류 코드는 백엔드 인수 테스트(backend/src/test/java/com/moa/api/guild)가 본다

type Role = "OWNER" | "MANAGER" | "MEMBER"
type User = { id: number; loginId: string; name: string }
type GuildUser = { userId: number; displayName: string }
type Member = GuildUser & { role: Role; joinedAt: string }
type Guild = {
  id: number
  name: string
  description: string
  gameCode: string | null
  joinPolicy: "OPEN" | "APPROVAL" | "INVITE_ONLY"
  ownerUserId: number
  members: Member[]
  channels: { id: number; name: string }[]
}
type Message = {
  id: number
  channelId: number
  type: "CHAT" | "SYSTEM"
  sender: GuildUser | null
  content: string | null
  systemEvent: "JOINED" | null
  subject: GuildUser | null
  sentAt: string
}
type Invitation = { id: number; guildId: number; inviterUserId: number; inviteeUserId: number }

const OWNER: User = { id: 2, loginId: "owner", name: "길드장모아" }
const GUEST: User = { id: 3, loginId: "guest", name: "회원모아" }
const AT = "2026-12-26T21:00:00+09:00"
const CAPACITY = 100

const code = (c: string, name: string, sortOrder: number) => ({ code: c, name, sortOrder, enabled: true })
const CODES: Record<string, ReturnType<typeof code>[]> = {
  GAME: [code("LOL", "리그 오브 레전드", 10), code("VALORANT", "발로란트", 30)],
}

// 두 번째 회원의 브라우저 문맥. 테스트가 끝나면 닫는다
let others: BrowserContext[] = []

// ---- 실시간 (STOMP) ----

type Stomp = { send: (destination: string, body: unknown) => Promise<void> }

async function mockStomp(page: Page): Promise<Stomp> {
  // 주소마다 구독 번호들. 실제 브로커처럼 한 주소를 여러 곳이 구독하면 모두에게 보낸다
  const subscriptions = new Map<string, Set<string>>()
  let socket: { send: (message: string) => void } | undefined
  let messageId = 0
  await page.routeWebSocket("**/ws", (ws) => {
    socket = ws
    ws.onMessage((raw) => {
      const frame = String(raw)
      const command = frame.split("\n")[0]
      if (command === "CONNECT" || command === "STOMP") {
        ws.send("CONNECTED\nversion:1.2\nheart-beat:0,0\n\n\0")
      } else if (command === "SUBSCRIBE") {
        const header = (name: string) =>
          frame
            .split("\n")
            .find((line) => line.startsWith(`${name}:`))
            ?.slice(name.length + 1) ?? ""
        const ids = subscriptions.get(header("destination")) ?? new Set<string>()
        subscriptions.set(header("destination"), ids.add(header("id")))
      } else if (command === "UNSUBSCRIBE") {
        const id =
          frame
            .split("\n")
            .find((line) => line.startsWith("id:"))
            ?.slice(3) ?? ""
        for (const ids of subscriptions.values()) ids.delete(id)
      }
    })
  })
  return {
    send: async (destination, body) => {
      await expect.poll(() => subscriptions.get(destination)?.size ?? 0).toBeGreaterThan(0)
      for (const id of subscriptions.get(destination) ?? []) {
        messageId += 1
        socket?.send(
          `MESSAGE\ndestination:${destination}\nsubscription:${id}\nmessage-id:${messageId}\ncontent-type:application/json\n\n${JSON.stringify(body)}\0`,
        )
      }
    },
  }
}

// ---- 가짜 백엔드 ----

class Backend {
  guilds: Guild[] = []
  messages: Message[] = []
  invitations: Invitation[] = []
  users: User[] = [OWNER, GUEST]
  sockets = new Map<number, Stomp>()
  sent = new Map<string, unknown>()
  private nextId = 1

  find(id: number) {
    return this.guilds.find((g) => g.id === id)
  }

  relationOf(guild: Guild, userId: number | undefined) {
    return guild.members.find((m) => m.userId === userId)?.role ?? "NONE"
  }

  user(id: number): GuildUser {
    const user = this.users.find((u) => u.id === id)
    return { userId: id, displayName: user?.name ?? "" }
  }

  summary(guild: Guild, userId?: number) {
    const role = this.relationOf(guild, userId)
    return {
      id: guild.id,
      name: guild.name,
      description: guild.description,
      gameCode: guild.gameCode,
      joinPolicy: guild.joinPolicy,
      memberCount: guild.members.length,
      capacity: CAPACITY,
      owner: this.user(guild.ownerUserId),
      myRole: role === "NONE" ? null : role,
      createdAt: AT,
    }
  }

  detail(guild: Guild, userId: number | undefined) {
    const relation = this.relationOf(guild, userId)
    const summary: Partial<ReturnType<Backend["summary"]>> = this.summary(guild, userId)
    delete summary.myRole
    return {
      ...summary,
      members: guild.members,
      channels: relation === "NONE" ? [] : guild.channels,
      me: { relation, joinRequestId: null },
      pendingRequestCount: relation === "OWNER" || relation === "MANAGER" ? 0 : null,
    }
  }

  create(user: User, body: Record<string, unknown>): Guild {
    const guild: Guild = {
      id: this.guilds.length + 1,
      name: String(body.name),
      description: String(body.description ?? ""),
      gameCode: (body.gameCode as string | null) ?? null,
      joinPolicy: body.joinPolicy as Guild["joinPolicy"],
      ownerUserId: user.id,
      members: [{ ...this.user(user.id), role: "OWNER", joinedAt: AT }],
      channels: [{ id: this.nextId++, name: "일반" }],
    }
    this.guilds.push(guild)
    return guild
  }

  invite(guild: Guild, inviter: User, inviteeId: number) {
    const invitation = { id: this.nextId++, guildId: guild.id, inviterUserId: inviter.id, inviteeUserId: inviteeId }
    this.invitations.push(invitation)
    return invitation
  }

  private add(message: Omit<Message, "id" | "sentAt">) {
    const saved = { ...message, id: this.nextId++, sentAt: AT }
    this.messages.push(saved)
    return saved
  }

  private async broadcast(guild: Guild, except: number, type: string, payload: unknown) {
    for (const m of guild.members) {
      if (m.userId === except) continue
      await this.sockets
        .get(m.userId)
        ?.send(`/topic/guilds/${guild.id}`, { type, guildId: guild.id, payload, occurredAt: AT })
    }
  }

  // 가입·초대 수락의 공통 처리: 길드원이 되고 맨 앞 채널에 안내를 남긴 뒤 다른 길드원에게 알린다
  async admit(guild: Guild, user: User) {
    guild.members.push({ ...this.user(user.id), role: "MEMBER", joinedAt: AT })
    const first = guild.channels[0]
    if (!first) return
    const joined = this.add({
      channelId: first.id,
      type: "SYSTEM",
      sender: null,
      content: null,
      systemEvent: "JOINED",
      subject: this.user(user.id),
    })
    await this.broadcast(guild, user.id, "MESSAGE", joined)
    await this.broadcast(guild, user.id, "MEMBERS_CHANGED", {
      members: guild.members,
      memberCount: guild.members.length,
      ownerUserId: guild.ownerUserId,
    })
  }

  chat(guild: Guild, channelId: number, user: User, content: string) {
    const message = this.add({
      channelId,
      type: "CHAT",
      sender: this.user(user.id),
      content,
      systemEvent: null,
      subject: null,
    })
    return { message, deliver: () => this.broadcast(guild, user.id, "MESSAGE", message) }
  }
}

const notFound = (route: Route) =>
  route.fulfill({ status: 404, json: { code: "R001", message: "", timestamp: "", path: "" } })

// 회원 한 명의 화면이 부르는 API. signedIn 뒤에 부른다 (나중에 건 route가 먼저다)
async function mockApis(page: Page, backend: Backend, user: User) {
  await page.route("**/api/v1/notices/new", (route) => route.fulfill({ json: { hasNew: false } }))
  await page.route("**/api/v1/notifications/unread-count", (route) => route.fulfill({ json: { count: 0 } }))
  await page.route("**/api/v1/notifications?*", (route) =>
    route.fulfill({ json: { content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 } }),
  )
  await page.route(
    (url) => url.pathname.startsWith("/api/v1/codes/"),
    (route) => {
      const group = decodeURIComponent(new URL(route.request().url()).pathname.split("/").at(-1) ?? "")
      return route.fulfill({ json: CODES[group] ?? [] })
    },
  )
  await page.route("**/api/v1/members/search?*", (route) => {
    const nickname = new URL(route.request().url()).searchParams.get("nickname") ?? ""
    const content = backend.users
      .filter((u) => u.id !== user.id && u.name.includes(nickname))
      .map((u) => ({ userId: u.id, nickname: u.name, tag: "0001", avatarKey: "1" }))
    return route.fulfill({ json: { content, page: 0, size: 10, totalElements: content.length, totalPages: 1 } })
  })
  await page.route(
    (url) => url.pathname === "/api/v1/guilds" || url.pathname.startsWith("/api/v1/guilds/"),
    async (route) => {
      const request = route.request()
      const url = new URL(request.url())
      const path = url.pathname.replace("/api/v1/guilds", "")
      const method = request.method()
      const body = (request.postDataJSON() ?? {}) as Record<string, unknown>
      if (method !== "GET") backend.sent.set(`${method} ${path}`, body)

      if (path === "" && method === "GET") {
        const name = url.searchParams.get("name") ?? ""
        const content = backend.guilds
          .filter((g) => g.joinPolicy !== "INVITE_ONLY" && g.name.includes(name))
          .map((g) => backend.summary(g))
        return route.fulfill({ json: { content, page: 0, size: 12, totalElements: content.length, totalPages: 1 } })
      }
      if (path === "" && method === "POST")
        return route.fulfill({ status: 201, json: backend.detail(backend.create(user, body), user.id) })
      if (path === "/me") {
        return route.fulfill({
          json: {
            guilds: backend.guilds
              .filter((g) => backend.relationOf(g, user.id) !== "NONE")
              .map((g) => backend.summary(g, user.id)),
            joinRequests: [],
            invitations: backend.invitations
              .filter((i) => i.inviteeUserId === user.id)
              .map((i) => {
                const guild = backend.find(i.guildId)
                return {
                  invitationId: i.id,
                  guild: { id: i.guildId, name: guild?.name ?? "", gameCode: guild?.gameCode ?? null },
                  inviter: backend.user(i.inviterUserId),
                  invitedAt: AT,
                  expiresAt: AT,
                }
              }),
          },
        })
      }
      const invitationAction = path.match(/^\/invitations\/(\d+)\/(accept|decline)$/)
      if (invitationAction) {
        const invitation = backend.invitations.find(
          (i) => i.id === Number(invitationAction[1]) && i.inviteeUserId === user.id,
        )
        if (!invitation) return notFound(route)
        backend.invitations = backend.invitations.filter((i) => i !== invitation)
        const guild = backend.find(invitation.guildId)
        if (!guild) return notFound(route)
        if (invitationAction[2] === "decline") return route.fulfill({ status: 204 })
        await backend.admit(guild, user)
        return route.fulfill({ json: backend.detail(guild, user.id) })
      }

      const [, idPart = "", ...restParts] = path.split("/")
      const guild = /^\d+$/.test(idPart) ? backend.find(Number(idPart)) : undefined
      const relation = guild ? backend.relationOf(guild, user.id) : "NONE"
      if (!guild || (guild.joinPolicy === "INVITE_ONLY" && relation === "NONE")) return notFound(route)
      const rest = restParts.length > 0 ? `/${restParts.join("/")}` : ""
      if (rest === "" && method === "GET") return route.fulfill({ json: backend.detail(guild, user.id) })
      if (rest === "/members" && method === "POST") {
        await backend.admit(guild, user)
        return route.fulfill({ json: backend.detail(guild, user.id) })
      }
      if (rest === "/invitations" && method === "POST") {
        const invitation = backend.invite(guild, user, Number(body.userId))
        return route.fulfill({ status: 201, json: { invitationId: invitation.id } })
      }
      const messages = rest.match(/^\/channels\/(\d+)\/messages$/)
      if (messages && method === "GET") {
        const after = Number(url.searchParams.get("after") ?? 0)
        const items = backend.messages.filter((m) => m.channelId === Number(messages[1]) && m.id > after)
        return route.fulfill({ json: { items, hasMore: false } })
      }
      if (messages && method === "POST") {
        const { message, deliver } = backend.chat(guild, Number(messages[1]), user, String(body.content))
        await route.fulfill({ status: 201, json: message })
        return deliver()
      }
      return notFound(route)
    },
  )
}

// 로그인한 회원의 화면을 준비한다: 실시간 연결, 로그인 상태, API
async function asMember(page: Page, backend: Backend, user: User) {
  backend.sockets.set(user.id, await mockStomp(page))
  await signedIn(page, { me: { id: user.id, loginId: user.loginId, name: user.name } })
  await mockApis(page, backend, user)
}

async function openAs(browser: Browser, baseURL: string | undefined, backend: Backend, user: User) {
  const context = await browser.newContext({ baseURL })
  others.push(context)
  const page = await context.newPage()
  await asMember(page, backend, user)
  return page
}

const chatInput = (page: Page) => page.getByLabel(/채널에 보낼 메시지$/)
const members = (page: Page) => page.getByRole("region", { name: /^길드원 / })

test.afterEach(async () => {
  for (const context of others) await context.close()
  others = []
})

test("US1-AC1·US2-AC1·US2-AC3·US3-AC1·US3-AC6 회원이 공개 길드를 만들면 다른 회원이 길드 찾기에서 찾아 가입하고 채널에서 메시지를 주고받는다", async ({
  page,
  browser,
  baseURL,
}) => {
  const backend = new Backend()
  await asMember(page, backend, OWNER)

  // 1. 길드 찾기에서 길드 만들기 창을 열어 공개 길드를 만든다 (US1-AC1)
  await page.goto("/guilds")
  await page.getByRole("button", { name: "길드 만들기" }).first().click()
  const create = page.getByRole("dialog", { name: "길드 만들기" })
  await create.getByLabel("이름").fill("저녁 롤 길드")
  await create.getByLabel("소개").fill("평일 저녁 9시에 모여요")
  await create.getByRole("group", { name: "주 게임" }).getByRole("button", { name: "리그 오브 레전드" }).click()
  await expect(create.getByText("누구나 바로 들어와요.")).toBeVisible()
  await create.getByRole("button", { name: "만들기" }).click()

  await expect(page).toHaveURL(/\/guilds\/1$/)
  await expect(page.getByRole("heading", { level: 1, name: "저녁 롤 길드" })).toBeVisible()
  expect(backend.sent.get("POST ")).toMatchObject({ name: "저녁 롤 길드", gameCode: "LOL", joinPolicy: "OPEN" })
  await expect(members(page).getByRole("listitem")).toHaveText([/길드장모아/])
  await expect(page.getByRole("button", { name: "일반", exact: true })).toHaveAttribute("aria-current", "page")
  await expectNoSeriousA11yViolations(page)

  // 2. 다른 회원이 길드 찾기에서 이름으로 찾아 들어가 가입한다 (US2-AC1, US2-AC3)
  const guest = await openAs(browser, baseURL, backend, GUEST)
  await guest.goto("/guilds")
  await guest.getByLabel("길드 이름").fill("저녁")
  await guest.getByRole("button", { name: "찾기" }).click()
  await expect(guest).toHaveURL(/name=%EC%A0%80%EB%85%81/)
  const card = guest.getByRole("link", { name: /저녁 롤 길드/ })
  await expect(card).toContainText("길드원 1/100명")
  await card.click()
  await expect(guest.getByText("채널과 채팅은 길드원에게만 보여요.")).toBeVisible()
  await guest.getByRole("button", { name: "가입하기" }).click()

  // 3. 길드장의 화면에 새로고침 없이 가입 안내와 길드원이 보인다 (US3-AC6)
  await expect(chatInput(guest)).toBeVisible()
  await expect(members(page).getByRole("listitem")).toHaveText([/길드장모아/, /회원모아/])
  await expect(page.getByText("회원모아님이 들어왔어요.")).toBeVisible()

  // 4. 메시지를 주고받는다 (US3-AC1). Enter로 보낸다
  await chatInput(guest).fill("안녕하세요, 오늘 같이 해요")
  await chatInput(guest).press("Enter")
  await expect(chatInput(guest)).toHaveValue("")
  await expect(page.getByText("안녕하세요, 오늘 같이 해요")).toBeVisible()
  await chatInput(page).fill("환영해요")
  await page.getByRole("button", { name: "보내기" }).click()
  await expect(guest.getByText("환영해요")).toBeVisible()
})

test("US4-AC1·US4-AC2 길드장이 초대 전용 길드에 회원을 초대하면 그 회원이 내 길드에서 수락해 길드원이 된다", async ({
  page,
  browser,
  baseURL,
}) => {
  const backend = new Backend()
  backend.create(OWNER, { name: "비밀 길드", description: "", gameCode: null, joinPolicy: "INVITE_ONLY" })
  await asMember(page, backend, OWNER)

  // 1. 길드장이 회원 초대 창에서 닉네임으로 찾아 초대한다 (US4-AC1)
  await page.goto("/guilds/1")
  await page.getByRole("button", { name: "회원 초대" }).click()
  const invite = page.getByRole("dialog", { name: "길드에 초대" })
  await invite.getByLabel("닉네임").fill("회원")
  await invite.getByRole("button", { name: "초대", exact: true }).click()
  await expect(page.getByText("회원모아님을 초대했어요.")).toBeVisible()
  expect(backend.sent.get("POST /1/invitations")).toEqual({ userId: GUEST.id })
  // 초대 창은 여러 명을 이어서 초대하도록 열린 채 남는다. 닫아야 뒤 화면(길드원 목록)을 읽을 수 있다
  await page.keyboard.press("Escape")
  await expect(invite).toBeHidden()

  // 2. 초대받은 회원은 길드 찾기에서 그 길드를 볼 수 없고, 내 길드의 받은 초대에서 수락한다 (US4-AC2)
  const guest = await openAs(browser, baseURL, backend, GUEST)
  await guest.goto("/my-guilds")
  const invitations = guest.getByRole("region", { name: "받은 초대" })
  await expect(invitations).toContainText("비밀 길드")
  await expect(invitations).toContainText("길드장모아님이 초대")
  await invitations.getByRole("button", { name: "수락" }).click()

  await expect(guest).toHaveURL(/\/guilds\/1$/)
  await expect(chatInput(guest)).toBeVisible()
  await expect(members(page).getByRole("listitem")).toHaveText([/길드장모아/, /회원모아/])
})
