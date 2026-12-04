// 모양 검사 (moa: specs/020-ui-foundation FR-020, research R12. 키트로 옮길 것)
//   사용자 화면 코드에 디자인 시스템이 막은 모양을 쓰지 않는다 (design-system.md 5장 모서리·그림자, 2장 글꼴, 10장 금지 목록)
//   그라디언트, 흐림(backdrop), 큰 그림자, 정한 것보다 큰 모서리, 글꼴 이름 직접 지정, 코드 안 이모지
//   주석은 보지 않는다. 관리 셸과 공용 부품(components/ui, kit)은 키트 모양 그대로라 보지 않는다
import { readdirSync, readFileSync, statSync } from "node:fs"
import { join, relative } from "node:path"
import { fileURLToPath } from "node:url"
import { GENERATED } from "./generated-files.mjs"

const ROOT = fileURLToPath(new URL("..", import.meta.url))
const SRC = join(ROOT, "src")
const SKIP = [
  ...GENERATED.map((path) => join(ROOT, path)),
  // 이 검사만 빼는 것은 여기에 적는다
  join(SRC, "components", "ui"),
  join(SRC, "components", "kit"),
  join(SRC, "app", "(admin)"),
  join(SRC, "app", "(dev)"),
  join(SRC, "components", "shell", "admin-shell.tsx"),
  join(SRC, "components", "shell", "sidebar-shell.tsx"),
  join(SRC, "components", "shell", "account-bar.tsx"),
  join(SRC, "components", "shell", "theme-menu.tsx"),
  // 관리 화면만 쓰는 부품 (메뉴 관리의 아이콘 고르기)
  join(SRC, "components", "menu", "icon-picker.tsx"),
  // 관리 화면과 함께 쓰는 공용 부품. 고치면 관리 셸 모양이 바뀐다(FR-022). 사용자 화면에서는 --radius가 작아 모서리도 함께 작아진다
  join(SRC, "components", "rich-text"),
]
// 글꼴은 루트 레이아웃이 불러온다. 그 파일만 글꼴 이름 검사를 뺀다
const FONT_LOADER = join(SRC, "app", "layout.tsx")

const RULES = [
  {
    pattern:
      /\bbg-(?:gradient|linear|radial|conic)-|(?<=^|[\s"'`:])(?:from|via|to)-[a-z][\w/-]*(?=[\s"'`])|\bbg-clip-text\b/,
    what: "그라디언트",
    instead: "단색 테마 변수 (bg-card, bg-signal 등)",
  },
  { pattern: /\bbackdrop-/, what: "흐림(backdrop)", instead: "불투명 바탕 (bg-popover 등)" },
  { pattern: /\bshadow-(?:md|lg|xl|2xl)\b|\bshadow-\[/, what: "큰 그림자", instead: "테두리와 바탕색 단계" },
  {
    pattern:
      /\brounded-(?:md|xl|2xl|3xl|4xl)\b|\brounded-[trblse]{1,2}-(?:md|xl|2xl|3xl|4xl)\b|\brounded-[trblse]{0,2}-?\[/,
    what: "정한 것보다 큰 모서리",
    instead: "rounded-none, rounded-sm(배지·칩), rounded-lg(그 밖), rounded-full(사람 아바타·점)",
  },
  { pattern: /\bfont-\[/, what: "글꼴 직접 지정", instead: "font-sans, font-mono, font-display" },
  {
    pattern: /["'`][^"'`]*\b(?:Inter|Pretendard|Geist|Poppins|Roboto|Noto Sans)\b[^"'`]*["'`]/,
    what: "글꼴 이름",
    instead: "font-sans, font-mono, font-display",
    fontName: true,
  },
  { pattern: /(?![©®™])\p{Extended_Pictographic}/u, what: "이모지", instead: "lucide 아이콘" },
]

function* files(dir) {
  for (const name of readdirSync(dir)) {
    const path = join(dir, name)
    if (SKIP.includes(path)) continue
    if (statSync(path).isDirectory()) yield* files(path)
    else if (/\.(tsx?|jsx?)$/.test(name) && !name.endsWith(".d.ts")) yield path
  }
}

// 주석을 지운다: /* */ 덩어리, 그리고 줄 끝 // (앞이 ':'이면 주소라서 남긴다). check-i18n.mjs와 같다
function stripComments(text) {
  return text
    .replace(/\/\*[\s\S]*?\*\//g, (block) => block.replace(/[^\n]/g, " "))
    .split(/\r?\n/)
    .map((line) => line.replace(/(^|[^:])\/\/.*$/, "$1"))
}

// 글 하나를 검사해 걸린 것을 돌려준다. 단위 테스트(tests/unit/check-style.test.ts)도 이 함수를 쓴다
//   allowFontNames: 글꼴을 불러오는 파일(루트 레이아웃)만 true
/** @param {string} text @param {{ allowFontNames?: boolean }} [options] @returns {{ line: number, what: string, instead: string, text: string }[]} */
export function styleProblems(text, { allowFontNames = false } = {}) {
  const problems = []
  stripComments(text).forEach((line, i) => {
    for (const rule of RULES) {
      if (rule.fontName && allowFontNames) continue
      if (rule.pattern.test(line))
        problems.push({ line: i + 1, what: rule.what, instead: rule.instead, text: line.trim() })
    }
  })
  return problems
}

// 명령줄에서 돌릴 때만 src를 훑는다 (테스트에서 불러올 때는 돌지 않는다)
if (process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1]) {
  const found = []
  for (const file of files(SRC)) {
    for (const p of styleProblems(readFileSync(file, "utf8"), { allowFontNames: file === FONT_LOADER }))
      found.push(`${relative(ROOT, file)}:${p.line}: ${p.what} → ${p.instead}: ${p.text}`)
  }
  if (found.length > 0) {
    console.error("모양 검사 실패 (specs/020-ui-foundation/design-system.md):\n" + found.join("\n"))
    process.exit(1)
  }
  console.log("모양 검사 통과")
}
