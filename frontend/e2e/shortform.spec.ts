import { expect, type Page, type Route, test } from "@playwright/test"
import { signedIn } from "./support/api"
import { expectNoSeriousA11yViolations } from "./support/layout"

// 숏폼 (specs/015-game-shortform tasks T056)
//   홈 세로 피드(US6, US3-AC1~AC4), 올리기 창(US1), 탐색에서 뷰어 열기(US2-AC1, US3-AC7)
//   검사용 Chromium은 H.264를 재생하지 못해 영상 재생(play·pause·재생 시각)을 흉내 낸다. 규칙·오류 코드는 백엔드 인수 테스트가 본다

type Item = {
  id: number
  uploader: { userId: number; displayName: string; avatarKey: string }
  gameCode: string
  positionCode: string | null
  description: string
  status: "PROCESSING" | "READY" | "FAILED"
  width: number
  height: number
  durationMs: number
  hasAudio: boolean
  hasHd: boolean
  likeCount: number
  viewCount: number
  liked: boolean
  mine: boolean
  createdAt: string
}

const AT = "2026-12-26T21:00:00+09:00"
const code = (c: string, name: string, sortOrder: number) => ({ code: c, name, sortOrder, enabled: true })
const CODES: Record<string, ReturnType<typeof code>[]> = {
  GAME: [code("LOL", "리그 오브 레전드", 10), code("VALORANT", "발로란트", 30)],
  LOL_POSITION: [code("MID", "미드", 30)],
}

const item = (id: number, name: string, description: string, size: { width: number; height: number }): Item => ({
  id,
  uploader: { userId: 100 + id, displayName: name, avatarKey: "default" },
  gameCode: "LOL",
  positionCode: "MID",
  description,
  status: "READY",
  ...size,
  durationMs: 8000,
  hasAudio: true,
  hasHd: false,
  likeCount: 3,
  viewCount: 10,
  liked: false,
  mine: false,
  createdAt: AT,
})

const PORTRAIT = { width: 1080, height: 1920 }
const LANDSCAPE = { width: 1920, height: 1080 }

// 재생 흉내: play()는 바로 재생 중이 되고, 재생 시각은 테스트가 정한다(window.__setTime)
async function mockPlayback(page: Page) {
  await page.addInitScript(() => {
    const proto = HTMLMediaElement.prototype as HTMLMediaElement & { __playing?: boolean; __time?: number }
    Object.defineProperty(proto, "paused", {
      configurable: true,
      get(this: { __playing?: boolean }) {
        return !this.__playing
      },
    })
    Object.defineProperty(proto, "currentTime", {
      configurable: true,
      get(this: { __time?: number }) {
        return this.__time ?? 0
      },
      set(this: { __time?: number }, value: number) {
        this.__time = value
      },
    })
    proto.play = function (this: HTMLMediaElement & { __playing?: boolean }) {
      this.__playing = true
      this.dispatchEvent(new Event("play"))
      return Promise.resolve()
    }
    proto.pause = function (this: HTMLMediaElement & { __playing?: boolean }) {
      if (!this.__playing) return
      this.__playing = false
      this.dispatchEvent(new Event("pause"))
    }
  })
}

// 가짜 백엔드: 목록·상세·좋아요·조회·올리기·영상
async function mockShortforms(page: Page, items: Item[]) {
  const calls = { views: [] as number[], likes: [] as number[], uploads: [] as string[] }
  await page.route("**/api/v1/notices/new", (route) => route.fulfill({ json: { hasNew: false } }))
  await page.route("**/api/v1/notifications/unread-count", (route) => route.fulfill({ json: { count: 0 } }))
  await page.route(
    (url) => url.pathname.startsWith("/api/v1/codes/"),
    (route) => {
      const group = decodeURIComponent(new URL(route.request().url()).pathname.split("/").at(-1) ?? "")
      return route.fulfill({ json: CODES[group] ?? [] })
    },
  )
  await page.route(
    (url) => url.pathname.startsWith("/api/v1/shortforms"),
    async (route: Route) => {
      const request = route.request()
      const url = new URL(request.url())
      const parts = url.pathname.split("/").slice(4)
      const method = request.method()
      if (parts.length === 0 && method === "GET") {
        // 최신 탭 이어 보기: cursor보다 작은 ID만
        const cursor = Number(url.searchParams.get("cursor") ?? "0")
        return route.fulfill({
          json: { items: items.filter((i) => !cursor || i.id < cursor), nextCursor: null },
        })
      }
      if (parts.length === 0 && method === "POST") {
        calls.uploads.push(request.postDataBuffer()?.toString("latin1") ?? "")
        return route.fulfill({ status: 201, json: { ...item(99, "e2e", "", PORTRAIT), status: "PROCESSING" } })
      }
      const id = Number(parts[0])
      const found = items.find((i) => i.id === id)
      if (!found) return route.fulfill({ status: 404, json: { code: "R001", message: "", timestamp: "", path: "" } })
      if (parts[1] === "video") return route.fulfill({ status: 200, contentType: "video/mp4", body: "" })
      if (parts[1] === "thumbnail") return route.fulfill({ status: 200, contentType: "image/jpeg", body: "" })
      if (parts[1] === "views") {
        calls.views.push(id)
        return route.fulfill({ status: 204 })
      }
      if (parts[1] === "like") {
        calls.likes.push(id)
        found.liked = method === "PUT"
        found.likeCount += found.liked ? 1 : -1
        return route.fulfill({ json: { liked: found.liked, likeCount: found.likeCount } })
      }
      return route.fulfill({ json: found })
    },
  )
  return calls
}

const feed = (page: Page) => page.getByRole("feed")
const slide = (page: Page, index: number) => feed(page).getByRole("article").nth(index)

test("US6-AC1·US6-AC2·US6-AC3·US3-AC3·US3-AC4·US4-AC1 홈은 세로 피드이고, 가운데 칸만 재생하며 넘겨도 소리 켜기가 이어진다", async ({
  page,
}) => {
  await mockPlayback(page)
  await signedIn(page)
  const calls = await mockShortforms(page, [
    item(3, "세로모아", "펜타킬 장면", PORTRAIT),
    item(2, "가로모아", "한타 장면", LANDSCAPE),
    item(1, "셋째모아", "바론 스틸", PORTRAIT),
  ])
  await page.goto("/")

  await expect(feed(page)).toBeVisible()
  await expect(feed(page).getByRole("article")).toHaveCount(3)
  // 가운데 칸만 재생한다 (US6-AC1)
  await expect(slide(page, 0).getByRole("button", { name: "멈추기" })).toBeVisible()
  await expect(slide(page, 1).getByRole("button", { name: "재생" })).toBeAttached()
  await expect(slide(page, 0)).toContainText("세로모아")
  await expect(slide(page, 0)).toContainText("리그 오브 레전드")
  await expect(slide(page, 0)).toContainText("미드")
  await expect(slide(page, 0)).toContainText("펜타킬 장면")

  // 소리를 켜고 아래 방향키로 넘기면 다음 칸이 재생되고 지나간 칸은 멈추며, 소리는 켜진 채다 (US6-AC2, US3-AC4)
  await slide(page, 0).getByRole("button", { name: "소리 켜기" }).click()
  await feed(page).focus()
  await page.keyboard.press("ArrowDown")
  await expect(slide(page, 1).getByRole("button", { name: "멈추기" })).toBeVisible()
  await expect(slide(page, 0).getByRole("button", { name: "재생" })).toBeAttached()
  await expect(slide(page, 1).getByRole("button", { name: "소리 끄기" })).toHaveAttribute("aria-pressed", "true")
  // 가로 영상은 자르지 않고(object-contain) 흐린 배경을 깐다 (US3-AC3)
  await expect(slide(page, 1).locator("video")).toHaveClass(/object-contain/)
  await expect(slide(page, 1).locator("img.blur-2xl")).toHaveCount(1)
  await expect(slide(page, 0).locator("img.blur-2xl")).toHaveCount(0)

  // 화면을 누르면 멈추고 다시 누르면 이어진다 (US3-AC4)
  await slide(page, 1).getByRole("button", { name: "멈추기" }).click()
  await expect(slide(page, 1).getByRole("button", { name: "재생" })).toBeVisible()
  await slide(page, 1).getByRole("button", { name: "재생" }).click()
  await expect(slide(page, 1).getByRole("button", { name: "멈추기" })).toBeVisible()

  // 2초 넘게 재생하면 한 번만 조회를 남긴다 (US6-AC3, FR-012)
  const playTo = (seconds: number) =>
    slide(page, 1)
      .locator("video")
      .evaluate((video: HTMLVideoElement, value) => {
        video.currentTime = value
        video.dispatchEvent(new Event("timeupdate"))
      }, seconds)
  await playTo(1.5)
  await playTo(2.5)
  await playTo(3.5)
  await expect.poll(() => calls.views).toEqual([2])

  // 좋아요: 수가 1 늘고 눌린 상태가 된다 (US4-AC1)
  await slide(page, 1).getByRole("button", { name: "좋아요", exact: true }).click()
  await expect(slide(page, 1).getByRole("button", { name: "좋아요 취소" })).toHaveAttribute("aria-pressed", "true")
  await expect(slide(page, 1).getByRole("button", { name: "좋아요 취소" })).toContainText("4")
  expect(calls.likes).toEqual([2])

  await expectNoSeriousA11yViolations(page)
})

test("US6-AC4·US6-AC5·US1-AC1·US1-AC3 숏폼이 없으면 안내와 올리기가 보이고, 올리기 창에서 잘못된 파일은 그 자리에서 알린다", async ({
  page,
}) => {
  await mockPlayback(page)
  await signedIn(page)
  const calls = await mockShortforms(page, [])
  await page.goto("/")

  await expect(page.getByText("아직 올라온 숏폼이 없어요.")).toBeVisible()
  await expect(page.getByRole("link", { name: "탐색" }).last()).toHaveAttribute("href", "/explore")
  await expect(page.getByRole("link", { name: "내 숏폼" })).toHaveAttribute("href", "/my-shorts")
  await page.getByRole("button", { name: "올리기" }).first().click()

  const dialog = page.getByRole("dialog", { name: "숏폼 올리기" })
  await expect(dialog).toBeVisible()
  // 받지 않는 형식은 고르는 즉시 알린다 (US1-AC3)
  await dialog
    .getByLabel("영상 파일")
    .setInputFiles({ name: "clip.avi", mimeType: "video/x-msvideo", buffer: Buffer.from("x") })
  await expect(dialog.getByText("MP4·MOV·WebM 영상만 올릴 수 있어요.")).toBeVisible()
  // 게임을 고르지 않고 올리면 그 칸을 알린다 (US1-AC5)
  await dialog
    .getByLabel("영상 파일")
    .setInputFiles({ name: "play.mp4", mimeType: "video/mp4", buffer: Buffer.from("x") })
  await dialog.getByRole("button", { name: "올리기" }).click()
  await expect(dialog.getByText("게임을 골라 주세요.")).toBeVisible()
  expect(calls.uploads).toHaveLength(0)

  await dialog.getByRole("button", { name: "리그 오브 레전드" }).click()
  await dialog.getByRole("button", { name: "미드" }).click()
  await dialog.getByLabel("설명").fill("첫 숏폼")
  await dialog.getByRole("button", { name: "올리기" }).click()

  await expect(page.getByText("처리 중이에요. 끝나면 알려 드릴게요.")).toBeVisible()
  await expect(dialog).toBeHidden()
  expect(calls.uploads).toHaveLength(1)
  expect(calls.uploads[0]).toContain('name="gameCode"')
  expect(calls.uploads[0]).toContain("LOL")
  expect(calls.uploads[0]).toContain('name="positionCode"')
})

test("US2-AC1·US3-AC1·US3-AC7 탐색 격자의 칸을 누르면 그 숏폼부터 뷰어가 열리고, Esc를 누르면 격자로 돌아온다", async ({
  page,
}) => {
  await mockPlayback(page)
  await signedIn(page)
  await mockShortforms(page, [
    item(3, "세로모아", "펜타킬 장면", PORTRAIT),
    item(2, "가로모아", "한타 장면", LANDSCAPE),
    item(1, "셋째모아", "바론 스틸", PORTRAIT),
  ])
  await page.goto("/explore")

  await expect(page.getByRole("tab", { name: "최신" })).toHaveAttribute("aria-selected", "true")
  const tiles = page.getByRole("link", { name: /의 숏폼, 조회수/ })
  await expect(tiles).toHaveCount(3)
  await page.getByRole("link", { name: "가로모아의 숏폼, 조회수 10" }).click()

  await expect(page).toHaveURL(/\/shorts\/2$/)
  const viewer = page.getByRole("dialog", { name: "숏폼" })
  await expect(viewer).toBeVisible()
  // 고른 숏폼이 첫 칸이고 소리 없이 바로 재생된다. 그다음은 격자 순서다 (US3-AC1, US3-AC2)
  await expect(viewer.getByRole("article").first()).toContainText("가로모아")
  await expect(viewer.getByRole("article").first().getByRole("button", { name: "멈추기" })).toBeVisible()
  await expect(viewer.getByRole("article").first().getByRole("button", { name: "소리 켜기" })).toBeVisible()
  await expect(viewer.getByRole("article").nth(1)).toContainText("셋째모아")

  await page.keyboard.press("Escape")
  await expect(page).toHaveURL(/\/explore$/)
  await expect(tiles).toHaveCount(3)
})
