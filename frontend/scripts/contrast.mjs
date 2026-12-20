// 대비 계산 (moa: specs/020-ui-foundation T033, SC-003. check에는 넣지 않는다. 테마 값을 바꿀 때 손으로 돌린다)
//   theme.css의 사용자 화면 범위 값(:root:has([data-ui="moa"]) 밝게, :root.dark:has(...) 어둡게)으로
//   글자 짝 4.5:1, 큰 글자·테두리·포커스 짝 3:1을 WCAG 2.x 상대 휘도로 계산한다. 연한 바탕은 의미 색 10%(밝게)·20%(어둡게)를 바탕에 섞은 값
//   사용: node scripts/contrast.mjs
import { readFileSync } from "node:fs"
import { fileURLToPath } from "node:url"

const css = readFileSync(fileURLToPath(new URL("../src/app/theme.css", import.meta.url)), "utf8")

function block(selector) {
  const start = css.indexOf(`${selector} {`)
  if (start < 0) throw new Error(`없는 선택자: ${selector}`)
  const body = css.slice(start, css.indexOf("}", start))
  return Object.fromEntries([...body.matchAll(/--([\w-]+):\s*(#[0-9A-Fa-f]{6});/g)].map((m) => [m[1], m[2]]))
}

const rgb = (hex) => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16))
const lum = (c) => {
  const [r, g, b] = c.map((v) => {
    const s = v / 255
    return s <= 0.03928 ? s / 12.92 : ((s + 0.055) / 1.055) ** 2.4
  })
  return 0.2126 * r + 0.7152 * g + 0.0722 * b
}
const ratio = (a, b) => {
  const [x, y] = [lum(a), lum(b)].sort((p, q) => q - p)
  return (x + 0.05) / (y + 0.05)
}
const mix = (fg, bg, alpha) => fg.map((v, i) => Math.round(v * alpha + bg[i] * (1 - alpha)))

const PAIRS = [
  ["foreground", "background", 4.5],
  ["muted-foreground", "background", 4.5],
  ["muted-foreground", "muted", 4.5],
  ["muted-foreground", "accent", 4.5],
  ["foreground", "card", 4.5],
  ["muted-foreground", "card", 4.5],
  ["muted-foreground", "popover", 4.5],
  ["sidebar-foreground", "sidebar", 4.5],
  ["muted-foreground", "sidebar", 4.5],
  ["rail-foreground", "rail", 4.5],
  ["primary-foreground", "primary", 4.5],
  ["signal-foreground", "signal", 4.5],
  ["signal-strong", "background", 4.5],
  ["signal-strong", "sidebar", 4.5],
  ["signal-strong", "rail", 4.5],
  ["ring", "background", 3],
  ["input", "background", 3],
  ["input", "card", 3],
  ["destructive-strong", "background", 4.5],
  ["success-strong", "background", 4.5],
  ["warning-strong", "background", 4.5],
  ["info-strong", "background", 4.5],
  ["success", "background", 3],
  ["warning", "background", 3],
  ["discord-foreground", "discord", 4.5],
  ["google-foreground", "google", 4.5],
  ["google-border", "google", 3],
  ["naver-foreground", "naver", 4.5],
  ["naver-border", "naver", 3],
]
const TINTED = ["destructive", "success", "warning", "info"]

let failed = 0
for (const [mode, selector, alpha] of [
  ["밝게", ':root:has([data-ui="moa"])', 0.1],
  ["어둡게", ':root.dark:has([data-ui="moa"])', 0.2],
]) {
  const v = block(selector)
  console.log(`\n${mode}`)
  const rows = PAIRS.map(([fg, bg, min]) => [`${fg} / ${bg}`, ratio(rgb(v[fg]), rgb(v[bg])), min])
  for (const name of TINTED)
    rows.push([
      `${name}-strong / ${name} 연한 바탕`,
      ratio(rgb(v[`${name}-strong`]), mix(rgb(v[name]), rgb(v.background), alpha)),
      4.5,
    ])
  for (const [label, value, min] of rows) {
    const ok = value >= min
    if (!ok) failed++
    console.log(`${ok ? "  " : "X "}${label.padEnd(44)} ${value.toFixed(2)} (기준 ${min})`)
  }
}
if (failed > 0) {
  console.error(`\n기준 미달 ${failed}건`)
  process.exit(1)
}
