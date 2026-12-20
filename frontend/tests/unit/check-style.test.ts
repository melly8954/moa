import { describe, expect, it } from "vitest"
import { styleProblems } from "../../scripts/check-style.mjs"

// 모양 검사 (moa: specs/020-ui-foundation US1-AC2, SC-007, research R12)
//   금지 목록 중 기계로 찾을 수 있는 것은 걸리고, 허용한 모양은 통과한다
const caught = (text: string) => styleProblems(text).map((p) => p.what)

describe("US1-AC2 SC-007 모양 검사", () => {
  it.each([
    ['className="bg-linear-to-r from-primary to-info"', "그라디언트"],
    ['className="bg-clip-text"', "그라디언트"],
    ['className="backdrop-blur-sm"', "흐림(backdrop)"],
    ['className="shadow-lg"', "큰 그림자"],
    ['className="rounded-[6px]"', "임의 모서리 값"],
    ['className="rounded-t-[6px]"', "임의 모서리 값"],
    ['className={`font-["Inter"]`}', "글꼴 직접 지정"],
    ['const font = "Inter, sans-serif"', "글꼴 이름"],
    ['const font = "IBM Plex Sans KR"', "글꼴 이름"],
    ['const font = "Chakra Petch"', "글꼴 이름"],
    ['<span>{"🔥"}</span>', "이모지"],
  ])("%s → %s", (text, what) => {
    expect(caught(text)).toContain(what)
  })

  it.each([
    'className="rounded-lg border"',
    'className="rounded-full"',
    'className="rounded-md bg-primary"',
    'className="rounded-xl border bg-card"',
    'className="rounded-t-2xl"',
    'className="shadow-xs"',
    'className="data-[side=left]:slide-in-from-left"',
    "// 주석 안의 이모지 🔥와 rounded-[6px]은 보지 않는다",
    "<span>{t('copyright')} ©</span>",
  ])("%s → 통과", (text) => {
    expect(caught(text)).toEqual([])
  })

  it("글꼴을 불러오는 파일은 글꼴 이름을 적어도 된다", () => {
    expect(styleProblems('Geist({ variable: "--font-sans" }) // "Geist"', { allowFontNames: true })).toEqual([])
    expect(styleProblems('const name = "Geist Mono"', { allowFontNames: true })).toEqual([])
  })
})
