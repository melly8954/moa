// 관리 셸 기준값 (moa: specs/020-ui-foundation research R13, SC-008)
// 020을 들이기 전 src/app/theme.css의 :root·.dark, src/app/layout-tokens.css 값을 그대로 옮겼다
// 관리 화면의 계산된 값이 이것과 같으면 관리 셸 모양이 바뀌지 않은 것이다. 관리 셸 테마를 바꾸기로 정하면 함께 고친다
export const ADMIN_BASELINE = {
  light: {
    "--background": "oklch(1 0 0)",
    "--foreground": "oklch(0.145 0 0)",
    "--primary": "oklch(0.205 0 0)",
    "--popover": "oklch(1 0 0)",
    "--ring": "oklch(0.708 0 0)",
  },
  dark: {
    "--background": "oklch(0.145 0 0)",
    "--foreground": "oklch(0.985 0 0)",
    "--primary": "oklch(0.922 0 0)",
    "--popover": "oklch(0.205 0 0)",
    "--ring": "oklch(0.556 0 0)",
  },
  common: {
    "--radius": "0.625rem",
    "--header-height": "3.5rem",
  },
} as const
