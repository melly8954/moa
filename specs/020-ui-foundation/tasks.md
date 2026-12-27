---

description: "UI 기반 (ui-foundation) 작업 목록"
---

# Tasks: UI 기반 (ui-foundation)

**Input**: `specs/020-ui-foundation/`의 설계 문서

**Prerequisites**: plan.md, spec.md, design-system.md, research.md, data-model.md, contracts/areas-and-routes.md, contracts/user-shell.md, quickstart.md

**Tests**: 원칙 II에 따라 이번 범위의 AC마다 테스트를 하나 둔다. 이름은 e2e `test("US<n>-AC<m> ...")`, 백엔드 `@DisplayName("US<n>-AC<m> ...")`이다. 테스트는 기능 코드를 모두 만든 뒤 PR 직전에 쓴다(`CLAUDE.md`). 그래서 스토리 단계에는 구현만 두고, 테스트는 PR마다 맨 끝 단계(Phase 8, Phase 13)에 모았다. 테스트가 실패하면 테스트를 고치지 말고 spec.md부터 본다 (원칙 V).

**범위**: 이번에 구현하는 AC는 36개다. US1(4), US2(10), US3(3), US4-AC1~AC4(4), US6(5), US7(4), US9(6). US4-AC5·AC6은 010 연결·해제 화면 때, US5는 014·015 구현 때 만든다. US8은 지금 화면이 이미 따르고 그 화면의 e2e가 본다 (research.md R16).

**검사**: 로컬에서는 빠른 검사(`./gradlew build`, `npm run check`)만 돌린다. `dbTest`와 e2e는 PR CI로 본다 (`CLAUDE.md`).

**경로 줄임**:
- `FE` = `frontend/src`
- `BE` = `backend/src/main/java/com/moa`
- `BT` = `backend/src/test/java/com/moa`
- `MIG` = `backend/src/main/resources/db/migration`
- `DS` = `specs/020-ui-foundation/design-system.md` (값의 정본)

## Format: `[ID] [P?] [Story] Description`

- **[P]**: 병렬 가능 (다른 파일, 의존 없음)
- **[Story]**: 작업이 속한 사용자 스토리

## 공통 규칙 (모든 작업)

- 값(색, 크기, 모서리, 와이어프레임)은 DS가 정본이다. 값을 지어내지 않는다. DS 15장 "AI 도구에게 주는 규칙"을 따른다
- 관리 셸(`app/(admin)`, `components/shell/{admin-shell,sidebar-shell,account-bar,theme-menu}.tsx`, 관리자 계정의 계정 화면)은 모양·테마·화면 모드가 바뀌면 안 된다 (FR-022). `components/ui`의 기존 종류(variant) 클래스는 고치지 않는다
- 각진 화면이다: 화면 코드의 모서리는 `rounded-none`, `rounded-sm`, `rounded-lg`, `rounded-full`(사람 아바타·상태 점)만 쓴다. 도트 글꼴·꾸밈 기호·깜빡이는 커서는 쓰지 않는다 (DS 1장·5장, 2026-12-05)
- 수·숫자 시각·태그·코드는 `font-mono`(굵기는 `font-medium`까지). 한글이 섞인 글은 `font-sans`
- 화면 문구는 `frontend/messages/ko.json`에만 둔다 (`check:i18n`). 색은 테마 변수 클래스로만 쓴다 (`check:colors`)
- moa가 키트 파일(`components/ui`, `components/kit`)을 고치면 그 줄에 `// moa: ... (키트로 옮길 것)` 주석을 단다 (지금 방식)

---

# PR 1: 토대와 셸 (`feat/020-ui-foundation`)

## Phase 1: Setup

- [x] T001 dev에서 `feat/020-ui-foundation` 브랜치를 딴다 (docs PR 병합 뒤)
- [x] T002 [P] 지금 관리 셸의 기준값을 기록한다: `FE/app/theme.css`의 `:root`·`.dark`에서 `--background`, `--foreground`, `--primary`, `--ring`, `--radius` 값과 `FE/app/layout-tokens.css`의 `--header-height`를 `frontend/e2e/support/admin-baseline.ts`에 상수로 옮긴다 (research.md R13, T053이 쓴다)

---

## Phase 2: Foundational (모든 스토리의 바탕)

**Purpose**: 범위 표시, 영역별 화면 모드, 글꼴, 토큰, 배치 상수. 이것이 끝나야 셸과 화면을 바꿀 수 있다

### 글꼴

- [x] T003 `FE/app/layout.tsx`에서 `next/font/google`로 세 벌을 더 받는다 (research.md R4, DS 2장)
  - `IBM_Plex_Sans_KR({ variable: "--font-plex-kr", weight: ["400","500","700"], display: "swap", preload: false })`
  - `Chakra_Petch({ variable: "--font-chakra", weight: ["600","700"], subsets: ["latin"], display: "swap" })`
  - `IBM_Plex_Mono({ variable: "--font-plex-mono", weight: ["400","500"], subsets: ["latin"], display: "swap", preload: false })`
  - Geist 두 벌은 그대로 둔다. 세 변수 클래스를 `<html>`에 더한다
  - 주석: "관리 셸은 Geist, 사용자 화면 범위는 Plex·Chakra (020 FR-003, FR-022)"

### 범위와 토큰

- [x] T004 `FE/app/theme.css`에 사용자 화면 범위 값을 둔다 (DS 4.1절, data-model.md 4)
  - 파일 머리 주석: "관리 셸은 shadcn/ui neutral 기본값(:root, .dark), 사용자 화면은 moa 테마(:root:has([data-ui=\"moa\"]), 020)"
  - `:root:has([data-ui="moa"]) { 밝게 값 }`, `:root.dark:has([data-ui="moa"]) { 어둡게 값 }`. 값은 DS 4.1절 표 그대로. 어둡게 면 차례 `rail` #0D0D0F → `sidebar` #151518 → `background` #1A1A1E → `card` #202025 → `popover` #24242A → `muted` #26262C → `accent` #2C2C33, 글자 #ECECEF
  - 범위 안에서 `--radius: 0.125rem`(2px, DS 5장 모서리), `--font-sans: var(--font-plex-kr), "Apple SD Gothic Neo", "Malgun Gothic", "Noto Sans KR", system-ui, sans-serif`, `--font-heading: var(--font-sans)`, `--font-mono: var(--font-plex-mono), ui-monospace, "SF Mono", Menlo, monospace`
  - 새 토큰 `signal`, `signal-foreground`, `signal-strong`, `rail`, `rail-foreground`, `warning`, `warning-strong`, `info`, `info-strong`, `scrim`, `scrim-foreground`, `discord`, `discord-foreground`, `google`, `google-foreground`, `google-border`을 범위 안 값과 함께 `:root`·`.dark`에도 같은 이름으로 둔다(클래스가 깨지지 않게, 관리 화면 코드는 쓰지 않는다). `success-strong`은 이미 있다
  - 지금 `:root`·`.dark` 값은 한 글자도 바꾸지 않는다
- [x] T005 `FE/app/globals.css`를 고친다 (DS 14장)
  - `@theme inline`에 새 색 토큰 `--color-<이름>`, `--font-display: var(--font-chakra), var(--font-sans)`, `--font-mono: var(--font-mono)`(지금 `var(--font-geist-mono)` 줄은 `:root`에서 `--font-mono: var(--font-geist-mono)`로 옮겨 관리 셸 값 유지), 글자 크기 `--text-meta`·`--text-body`·`--text-title-sm`·`--text-display`·`--text-hero`와 각 `--line-height`(DS 3장 값)
  - 범위 포커스 규칙: `:root:has([data-ui="moa"]) :focus-visible { outline: 2px solid var(--ring); outline-offset: 2px; }` (research.md R11)
  - 범위 동작 줄이기 규칙: `@media (prefers-reduced-motion: reduce) { :root:has([data-ui="moa"]) *, ... { animation-duration: 0.01ms; transition-property: opacity; } }`의 꼴로 미끄러짐·커짐을 끈다 (FR-015, DS 5장 움직임)
- [x] T006 [P] `FE/app/layout-tokens.css`에 배치 상수를 더한다 (research.md R5, DS 6.1절)
  - `:root`에 `--nav-width: 16.25rem`, `--nav-width-compact: 4.5rem`, `--content-gap: 1.5rem`, `--aside-width: 20rem`, `--feed-max-width: 37.5rem`, `--wide-max-width: 58.5rem`, `--tabbar-height: 3.5rem`, `--landing-column: 18.75rem`
  - `:root:has([data-ui="moa"]) { --header-height: 3rem; }`. 관리 셸의 `--header-height: 3.5rem`, `--rail-width`, `--panel-width`는 그대로
  - DS 5장 움직임 토큰(시간·곡선)을 더한다

### 영역별 화면 모드

- [x] T007 `FE/providers/theme-area.tsx`를 만든다 (research.md R2, contracts/areas-and-routes.md "영역")
  - `ThemeArea({ area: "moa" | "admin", children })`. `ThemeProvider attribute="class" enableSystem disableTransitionOnChange`
  - `moa`: `storageKey="moa-theme"`, `defaultTheme="dark"`, `<div data-ui="moa" className="contents">`로 children을 감싼다
  - `admin`: `storageKey="theme"`, `defaultTheme="system"`. 범위 표시 없음
  - 안에 `<Toaster richColors position="bottom-right" />`를 둔다(테마를 읽어야 하므로 공급자 안)
  - 주석: "next-themes는 겹친 공급자를 무시한다. 한 화면에 ThemeArea는 하나다"
- [x] T008 `FE/providers/app-providers.tsx`에서 `ThemeProvider`와 `Toaster`를 뺀다. `ConfirmHost`, `RealtimeToasts`, `TooltipProvider`, `QueryClientProvider`, `RealtimeProvider`는 그대로. 머리 주석을 고친다 (T007에 의존)
- [x] T009 라우트 묶음 레이아웃을 영역으로 감싼다 (T007에 의존, contracts/areas-and-routes.md "영역")
  - `FE/app/(admin)/layout.tsx`: `ThemeArea area="admin"`
  - `FE/app/(dev)/layout.tsx`를 만든다: `ThemeArea area="admin"` (지금 개발 화면 모양 그대로)
  - `FE/app/(user)/layout.tsx`, `FE/app/(public)/layout.tsx`, `FE/app/(legal)/layout.tsx`: `ThemeArea area="moa"`
  - `FE/app/(account)/layout.tsx`: 서버에서 `cookies()`의 `moa_session`이 `admin`이면 `admin`, 아니면 `moa` (T010의 이름 상수를 쓴다)
  - `FE/app/not-found.tsx`, `FE/app/error.tsx`: `ThemeArea area="moa"`로 감싼다. `global-error.tsx`는 자기 `<html>`을 그리므로 그 안에서 같은 영역으로
- [x] T010 [P] `FE/lib/session-hint.ts`를 만든다 (research.md R3, data-model.md 2)
  - `SESSION_HINT_COOKIE = "moa_session"`, 값 타입 `"member" | "admin"`
  - `writeSessionHint(role)`: `Path=/; Max-Age=1209600; SameSite=Lax`, https면 `Secure`. `role === "ADMIN"`이면 `admin`, 아니면 `member`
  - `clearSessionHint()`, 서버용 `readSessionHint(cookieStore)`
  - 주석: "화면 고르기 표시일 뿐 비밀값이 아니다. 권한 판단에 쓰지 않는다 (원칙 VI, 020 R3)"
- [x] T011 세션 표시를 쓰고 지우는 곳을 잇는다 (T010에 의존, contracts/areas-and-routes.md "세션 표시 쿠키를 쓰고 지우는 곳")
  - 쓰기: `FE/lib/me.ts` 내 정보 쿼리가 성공하면 `writeSessionHint(me.role)` (로그인·재발급 모두 여기를 지난다). `FE/app/(public)/sign-in/page.tsx`, `FE/app/(public)/auth/oauth/done/page.tsx`, `FE/app/(public)/sign-up/nickname/page.tsx`는 `fetchLandingPath`로 내 정보를 읽은 뒤 이동하므로, 이동 전에 쿠키가 쓰였는지 확인한다(쿼리 성공 콜백이 아니라 `fetchLandingPath` 안에서 쓰는 쪽이 확실하면 `FE/components/shell/landing.ts`에서 쓴다)
  - 지우기: `FE/stores/auth.ts`의 `signOut`·`expire`에서 `clearSessionHint()`
  - 영역을 건너는 이동: 관리자 로그인을 마치고 `/admin`으로 갈 때(`landingPath`가 `ADMIN_HOME`), `FE/app/(public)/sign-in/page.tsx`·`auth/oauth/done`은 `router.replace` 대신 `window.location.assign`을 쓴다. 관리 셸 로그아웃 뒤 로그인 화면 이동도 문서 이동이다(`FE/providers/auth-gate.tsx`에서 관리 영역일 때) (research.md R2)

### 공용 컴포넌트

- [x] T012 [P] `FE/components/ui/button.tsx`에 `signal` 종류를 더한다: `bg-signal text-signal-foreground hover:bg-signal/90`. 기존 종류는 그대로. `// moa: 시그널 단추 (020 FR-011, 키트로 옮길 것)`
- [x] T013 [P] `FE/components/menu/icons.ts`에 `bell`(lucide `Bell`)이 없으면 더한다 (research.md R7)

### 백엔드: 알림 메뉴

- [x] T014 [P] `BE/api/screen/NotificationScreens.java`를 만든다: `ScreenDefinition.user("NOTIFICATIONS", "알림", "/notifications", true)`, `@Order`는 기존 `*Screens`의 다음 값. 클래스 주석에 020 FR-006, research.md R7
- [x] T015 [P] `MIG/V<다음 번호>__ui_foundation.sql`을 만든다(번호는 PR 직전에 정한다. 지금 마지막 V16). `tb_menu`에 한 행: `parent_id` NULL, `name` '알림', `screen_key` 'NOTIFICATIONS', `icon` 'bell', `sort_order` 35, `enabled` TRUE, `audience` 'USER', `visibility` 'MEMBER'. V15처럼 `WHERE NOT EXISTS (... screen_key = 'NOTIFICATIONS' AND deleted_at IS NULL)`. 기존 행은 고치지 않는다 (`docs/db.md`, data-model.md 1)

**Checkpoint**: 사용자 화면이 어둡게·Plex 글꼴·2px 모서리로, 관리 화면은 그대로 보인다. 셸 모양은 아직 예전 사이드바다

---

## Phase 3: User Story 1 - 팀원이 표준만 보고 새 화면을 만든다 (Priority: P1)

**Goal**: 검사가 "AI 느낌"을 막고, 지금 사용자 화면이 새 규칙을 통과한다

**Independent Test**: `npm run check`가 통과하고, 사용자 화면 파일에 `bg-gradient-to-r`나 `rounded-xl`을 넣으면 `check:style`이 실패한다

- [x] T016 [P] [US1] `frontend/scripts/check-style.mjs`를 만든다 (research.md R12 표, FR-020)
  - 찾는 것: 그라디언트(`bg-(gradient|linear|radial|conic)-`, `from-`/`via-`/`to-` 색 클래스, `bg-clip-text`), `backdrop-`, `shadow-(md|lg|xl|2xl)`·`shadow-[`, 모서리 `rounded(-[trbl]{1,2})?-(md|xl|2xl|3xl|4xl)`·`rounded-[`, 따옴표 안 글꼴 이름(`Inter`, `Pretendard`, `Geist`, `Poppins`, `Roboto`, `Noto Sans`), `font-[`, 코드의 이모지 `\p{Extended_Pictographic}`(주석 제외, `check-i18n.mjs`의 `stripComments` 방식)
  - 보지 않는 곳: `GENERATED`, `src/components/ui`, `src/components/kit`, `src/app/(admin)`, `src/app/(dev)`, `src/components/shell/{admin-shell,sidebar-shell,account-bar,theme-menu}.tsx`, 글꼴 이름은 `src/app/layout.tsx`도. 목록은 스크립트 머리에 둔다
  - 실패하면 `파일:줄: 무엇 → 대신 쓸 것`을 출력한다 (`check-colors.mjs`와 같은 꼴)
- [x] T017 [P] [US1] `frontend/scripts/check-i18n.mjs`에 `messages/*.json` 값의 이모지 검사(`\p{Extended_Pictographic}`)를 더한다
- [x] T018 [US1] `frontend/package.json`에 `"check:style": "node scripts/check-style.mjs"`를 더하고 `check`의 `check:colors` 뒤에 넣는다 (T016에 의존)
- [x] T019 [US1] 지금 사용자 화면을 새 규칙에 맞춘다 (T016에 의존). `rounded-md`·`rounded-xl` 이상을 DS 5장 표대로 `rounded-sm`(배지·칩) 또는 `rounded-lg`(그 밖)로 바꾼다
  - `FE/app/(account)/notifications/page.tsx`, `FE/app/(public)/sign-up/nickname/page.tsx`, `FE/app/(user)/(signed-in)/my-party/page.tsx`, `FE/app/(user)/(signed-in)/support/inquiries/[id]/page.tsx`, `FE/app/(user)/parties/[id]/member-list.tsx`(2곳), `FE/app/(user)/support/page.tsx`, `FE/components/legal/legal-document.tsx`(2곳), `FE/components/legal/legal-versions.tsx`, `FE/components/party/party-card.tsx`, `FE/components/support/image-thumbnails.tsx`
  - 모임 아바타가 있으면 `rounded-lg`, 사람 아바타는 `rounded-full` (DS 7장 아바타)
  - 수(인원 "3/5" 제외, 그것은 `font-display`)·숫자 시각은 `font-mono`로, `font-semibold`는 `font-bold`나 `font-medium`으로 (DS 2장)
  - `npm run check`가 통과할 때까지
- [x] T020 [P] [US1] `specs/020-ui-foundation/design-system.md` 15장 "AI 도구에게 주는 규칙"을 `frontend/AGENTS.md`(있으면 그 끝, 없으면 `CLAUDE.md`의 프론트 절)가 가리키게 한 줄 더한다. 규칙을 복사하지 않고 경로만 적는다 (FR-021)

**Checkpoint**: 검사가 금지 목록을 막고 지금 화면이 통과한다

---

## Phase 4: User Story 2 - 회원이 메인 셸에서 길을 찾는다 (Priority: P1) 🎯 MVP

**Goal**: 메뉴 띠·가운데 본문 열·곁줄·아래 탭 줄·서랍·프로필 줄·푸터 줄을 가진 사용자 셸

**Independent Test**: `/notices`와 `/dev/ui`를 1920·1440·1100·900·375px로 열어 contracts/user-shell.md "폭별 배치" 표대로인지 본다 (quickstart.md 2)

- [x] T021 [P] [US2] `FE/components/shell/moa/moa-shell.tsx`를 만든다 (contracts/user-shell.md "틀"·"폭별 배치", DS 6.2절)
  - props `menu: MenuItem[]`, `aside?: AsideModule[]`, `footer?: ReactNode`, `wide?: boolean`, `children`
  - 틀: 메뉴 띠(`md` 이상, `sticky top-0 h-svh`) + 남은 공간. 남은 공간 안에서 본문 열(`w-full max-w-(--feed-max-width)`, `wide`면 `max-w-(--wide-max-width)`)과 곁줄(`xl` 이상이고 `aside`가 있을 때 `w-(--aside-width)`, 사이 `gap-(--content-gap)`)을 `mx-auto`로 가운데에 둔다
  - 본문 열: `<main id="main">`, 맨 아래 `footer`(본문이 짧으면 화면 맨 아래, `min-h-svh flex flex-col` + `mt-auto`)
  - 첫 요소 "본문으로 건너뛰기" 링크(`sr-only focus:not-sr-only`, `shell.skipToMain`, `#main`)
  - 보이고 숨기기는 CSS 폭 클래스만. `useIsMobile`로 배치를 고르지 않는다 (research.md R6)
  - `AsideModule` 타입을 이 파일에서 내보낸다 (data-model.md 6)
- [x] T022 [P] [US2] `FE/components/shell/moa/nav-band.tsx`를 만든다 (contracts/user-shell.md "메뉴 띠", DS 6.2절)
  - `<nav aria-label={t("shell.nav")}>`, `bg-sidebar`, 폭 `lg` 이상 `w-(--nav-width)`, `md`~`lg` `w-(--nav-width-compact)`
  - 위에서부터 표지(`font-display`, `/`), 고정 메뉴(`shrink-0`), 크루 목록 자리(이번에는 그리지 않음, 주석으로 자리만), 프로필 줄(`shrink-0`, `mt-auto`). 높이가 모자라면 전체 `overflow-y-auto`
  - 항목: 링크, 높이 48px, `rounded-lg px-3 gap-4`, 아이콘 24px + `text-base` 이름. 지금 화면이면 `aria-current="page"`, `font-bold`, 아이콘 `strokeWidth` 2.5. 바탕색으로 고름을 나타내지 않는다. `hover:bg-sidebar-accent`
  - 배지: `item.badge`(공지 새 글 점, 006 그대로), 알림 수(T026)는 DS 7장 수 배지(`rounded-sm bg-signal font-mono text-xs font-medium`), 99 넘으면 `99+`
  - 잠긴 메뉴(`locked`)는 지금 `SidebarShell`과 같게(흐리게 + 자물쇠, 누르면 토스트)
  - `md`~`lg`: 이름 숨김, `aria-label` + `Tooltip`(오른쪽)
- [x] T023 [P] [US2] `FE/components/shell/moa/profile-row.tsx`를 만든다 (FR-023, DS 6.2절)
  - 로그인함: 줄 전체가 `DropdownMenu` 단추(`aria-haspopup`), 높이 64px, `rounded-lg px-3 gap-3 hover:bg-sidebar-accent`, 아바타 40px 원(`avatar-image.tsx`) + 닉네임 `text-sm font-bold` + 태그 `font-mono text-meta text-muted-foreground` + `Ellipsis` 16px. 위에 `border-t`·바탕 차이를 두지 않는다(MUST NOT)
  - 메뉴(위로 연다): 내 프로필(`/account/profile`), 설정(`/settings`), 구분선, 로그아웃(`useSignOut`)
  - 로그인 안 함: 로그인 링크 단추(`signInPath(지금 주소)`)
  - `md`~`lg`: 아바타만, `aria-label`
  - 계정 줄의 벨·톱니·로그아웃 단추는 두지 않는다
- [x] T024 [P] [US2] `FE/components/shell/moa/body-header.tsx`를 만든다 (contracts/user-shell.md "본문 머리 줄")
  - 지금 1단계 메뉴(`isActive`)의 `children`이 있으면 같은 폭 탭(`<nav>` 안 링크, 높이 48px, 고름 `font-bold text-foreground` + 아래 3px `bg-signal-strong` 모서리 없음 + `aria-current`). 없으면 아무것도 그리지 않는다
  - h1을 두지 않는다
- [x] T025 [P] [US2] `FE/components/shell/moa/mobile-nav.tsx`를 만든다: 머리 줄·아래 탭 줄·서랍 (contracts/user-shell.md "767px 이하")
  - 머리 줄 `md:hidden h-(--header-height)`: 표지, `screenTitle(menu, pathname)`, 프로필 줄과 같은 메뉴를 여는 아바타(로그인 안 함이면 로그인 단추)
  - 아래 탭 줄 `<nav aria-label={t("shell.tabbar")}>` `md:hidden fixed bottom-0 h-(--tabbar-height) pb-[env(safe-area-inset-bottom)]`: 고정 메뉴 앞 넷 + "더보기". 배지 같음, `aria-current`
  - 서랍: `Sheet side="left"`, 안에 `NavBand`와 같은 내용(표지, 고정 메뉴, 크루 자리, 프로필 줄, 이름 보임). 메뉴를 고르면 닫힌다. 열림 상태만 클라이언트 상태다
  - 본문 열은 탭 줄 높이만큼 아래 여백을 둔다
- [x] T026 [US2] `FE/components/shell/use-menu.ts`의 `useUserMenu()`에서 주소가 `/notifications`인 메뉴에 안 읽은 수(`useUnreadCount()`, `components/notification/use-notifications.ts`)를 단다. 0이면 없음. `MenuItem`에 `count?: number`를 더하고(`FE/components/shell/menu.ts`) 기존 `badge`(점)와 나눈다 (research.md R7)
- [x] T027 [P] [US2] `FE/components/shell/moa/aside.tsx`를 만든다 (FR-007, research.md R8, DS 6.2절)
  - `<aside aria-label={t("shell.aside")}>`, 묶음마다 `rounded-lg border bg-card`, 제목 `text-title-sm px-4 pt-3 pb-2`, 줄 최대 5개 `px-4 py-2.5 hover:bg-accent`, "더 보기" `text-sm text-signal-strong px-4 py-3`
  - 묶음이 없으면 `MoaShell`이 그리지 않는다
- [x] T028 [US2] `FE/components/legal/legal-footer.tsx`를 넓힌다 (FR-024, research.md R9, DS 6.7절)
  - 링크 순서: 소개(`/about`), 이용약관, 개인정보처리방침(`font-bold text-foreground`, 지금 `font-semibold`를 바꾼다), 고객센터(`/support`), 공지사항(`/notices`). 끝에 `© {지금 해} moa`(링크 아님)
  - `<footer>` 안 `<nav aria-label={t("legal.footer")}>`, 링크는 `<ul>`, 가운뎃점은 `aria-hidden`, `flex flex-wrap gap-x-3 gap-y-1 px-4 py-3 text-xs text-muted-foreground`, 올림·포커스는 밑줄
  - `newTab`(가입 화면) 동작은 그대로. 인쇄 때 숨김 그대로
  - `/about` 화면은 PR 2(T063)에서 만든다. 그 전까지 없는 주소를 가리키지 않게 `about` 링크는 T063과 함께 켠다(지금은 상수로 끔)
- [x] T029 [US2] `FE/components/shell/user-shell.tsx`가 `MoaShell`(+ `NavBand`, `MobileNav`, `BodyHeader`)을 그리게 바꾼다. `menu={useUserMenu()}`, `footer={<LegalFooter />}`, `aside={[]}`. 주석에 "사용자 셸은 020 메뉴 띠 셸, 관리 셸은 SidebarShell 그대로 (FR-005, FR-022)" (T021~T028에 의존)
- [x] T030 [P] [US2] `FE/components/shell/user-frame.tsx`를 만든다: `SilentAuth` + `MemberOnly` + `UserShell`. `FE/app/(user)/layout.tsx`가 이것을 쓴다(PR 2의 `/` 홈도 쓴다, research.md R3)
- [x] T031 [US2] `frontend/messages/ko.json`에 `shell.nav`("메뉴"), `shell.aside`("추천"), `shell.tabbar`("빠른 메뉴"), `shell.skipToMain`("본문으로 건너뛰기"), `shell.more`("더보기"), `shell.profileMenu.*`(내 프로필, 설정, 로그아웃), `legal.footerLinks.*`(소개, 고객센터, 공지사항), `legal.copyright`를 더한다. 해요체, 느낌표·이모지 없음 (DS 9장)
- [x] T032 [US2] `FE/app/(sample)/dev/ui/page.tsx`와 `layout.tsx`를 만든다 (research.md R16, contracts/areas-and-routes.md)
  - `layout.tsx`: `ThemeArea area="moa"` + `UserFrame`이 아니라 `MoaShell`을 직접(시험 묶음을 넘기려고). 시험 곁줄 묶음 둘(각 5줄)
  - `page.tsx`: 셸 견본과 상태 견본(T041의 자리 표시·빈 결과·오류). 글자는 `messages/ko.json`의 `sample.*`
  - 검색 엔진에 올리지 않는다(`robots: { index: false }`)

**Checkpoint**: 사용자 셸이 새 모양이다. 관리 셸은 그대로다

---

## Phase 5: User Story 3 - 회원이 밝게·어둡게 어느 쪽에서도 편히 읽는다 (Priority: P1)

**Goal**: 두 모드 모두 대비 기준을 넘고, 상태가 색만으로 나타나지 않는다

**Independent Test**: `/notices`, `/dev/ui`를 두 모드에서 axe로 돌려 색 대비 위반 0

- [x] T033 [US3] DS 4.2절 대비 표를 T004의 실제 값으로 다시 잰다. `frontend/scripts/contrast.mjs`(작은 스크립트, `check`에는 넣지 않는다)로 글자·바탕 짝 4.5:1, 테두리·포커스·선택 짝 3:1을 계산해 표와 다르면 DS를 먼저 고치고 값을 맞춘다 (SC-003)
- [x] T034 [P] [US3] 상태 표시를 점검한다: `FE/components/kit/status-text.tsx`와 사용자 화면의 상태 배지가 색과 함께 글자나 아이콘을 보이는지 본다. 모자라면 사용자 화면 쪽(배지를 쓰는 화면 파일)에 글자·아이콘을 더한다. `kit` 파일의 기존 모양은 바꾸지 않는다 (FR-011, US3-AC3)

---

## Phase 6: User Story 6 - 키보드·화면 읽기 도구·움직임 줄이기 (Priority: P2)

**Goal**: 건너뛰기 링크, 이름 붙은 영역, 툴팁, 움직임 줄이기, 창 포커스

**Independent Test**: 사용자 셸에서 Tab 첫 번째가 "본문으로 건너뛰기", 영역 목록에 메뉴 띠·본문·곁줄이 이름과 함께 있다

- [x] T035 [US6] 셸의 영역 이름과 h1 하나를 점검한다: `MoaShell`·`NavBand`·`MobileNav`·`Aside`의 `aria-label`이 contracts/user-shell.md "영역 이름" 표와 같은지, 머리 줄이 h1을 두지 않는지, 사용자 화면마다 `PageHeader`의 h1이 하나인지 (FR-014)
- [x] T036 [P] [US6] 아이콘만 있는 단추에 이름과 툴팁을 단다: `NavBand` 아이콘만 폭, `MobileNav` 아바타·더보기, `ProfileRow` 아바타만 폭 (US6-AC3)
- [x] T037 [US6] 서랍(`Sheet`)·창(`Dialog`)이 범위 안에서 동작 줄이기를 따르는지 본다. T005의 규칙으로 부족하면 `MobileNav`의 `Sheet`에 `motion-reduce:` 클래스를 더한다. `components/ui`의 기존 클래스는 바꾸지 않는다 (US6-AC4, FR-015)

---

## Phase 7: User Story 7 - 같은 방식으로 기다리고, 비었음을 알고, 실패에서 돌아온다 (Priority: P3)

**Goal**: 자리 표시·빈 결과·오류가 DS 8장대로

**Independent Test**: `/notices` 목록을 느린·빈·오류 응답으로 바꿔 본다

- [x] T038 [US7] `FE/components/kit/query-state.tsx`, `FE/components/kit/error-view.tsx`, `FE/components/ui/empty.tsx`가 DS 8장(처음은 같은 모양 자리 표시, 다시 불러올 때 있던 내용 유지, 빈 결과 한 줄 + 할 일 하나, 오류는 문구·"다시 시도"·문의 번호 `font-mono`)과 맞는지 비교해 차이를 적는다. `kit`의 기존 모양을 바꾸지 않고, 모자란 것은 사용자 화면 쪽 사용(`loading`·`empty` props)으로 맞춘다
  - 결과(2026-12-05): 처음 자리 표시·다시 불러올 때 유지·오류 다시 시도는 맞다. 다른 점 둘: `QueryState` 오류의 문의 번호가 `font-mono`가 아니고, `Empty`에 할 일 단추 자리가 없다(문구 한 줄). 둘 다 `kit`·`ui`라 관리 셸과 함께 바뀌므로 고치지 않고 키트에 넘긴다. 할 일이 필요한 화면은 `empty`에 문구와 단추를 함께 넘긴다
- [x] T039 [US7] `FE/app/(user)/notices/page.tsx`(공지 목록)를 T038 결과대로 맞춘다: 목록 줄과 같은 높이의 `Skeleton`, 빈 결과 한 줄, 오류 다시 시도. 이 화면이 US7 AC 테스트 대상이다
- [x] T040 [US7] 저장 단추 진행 중 상태(US7-AC4)는 지금 폼(`FE/components/profile/profile-form.tsx`)이 이미 하는지 본다. 하면 그대로, 아니면 `disabled` + 진행 표시를 더한다
- [x] T041 [P] [US7] T032 견본 화면의 상태 견본 칸에 자리 표시·빈 결과·오류 세 가지를 둔다

---

## Phase 8: PR 1 테스트 (PR 직전)

**Purpose**: PR 1 범위 AC(US1 4, US2 10, US3 3, US6 5, US7 4 = 26개)마다 테스트 하나

- 로컬에서는 `npm run check`, `./gradlew build`까지만. e2e·`dbTest` 통과는 PR CI로 본다
- 테스트가 실패하면 테스트를 고치지 말고 spec.md부터 본다 (원칙 V)

### 테스트 지원

- [x] T042 [P] `frontend/e2e/support/api.ts`
  - `USER_MENUS`에 `{ id: 106, name: "알림", path: "/notifications", icon: "bell", children: [] }`을 모집 뒤 자리에 더하고, 모집·내 파티 메뉴가 없으면 001 FR-007 표 순서로 더한다
  - 알림 안 읽은 수 API(`**/api/v1/notifications/unread-count`, 실제 경로는 `FE/api/notification.ts`에서 확인)를 가로채는 값 옵션을 더한다
- [x] T043 [P] `frontend/e2e/support/layout.ts`에 폭 배열 `[1920, 1440, 1100, 900, 375, 320]`과 `setWidth(page, w)` 도우미를 더한다

### 백엔드

- [x] T044 `BT/api/AdminMenusAcceptanceTest.java`의 사용자 메뉴 기대값을 001 FR-007 표(알림 더함)에 맞춘다. 001 spec 표와 US2-AC4·US3-AC1은 docs PR에서 먼저 고쳤다 (원칙 V)
  - 로그인한 회원: "홈", "공지", "모집", ("이벤트" 시험 메뉴), "알림", "내 파티", "고객센터". 로그인 안 함: "알림"(회원만) 없음
  - 메뉴 관리 목록(US3-AC1)의 사용자 메뉴에 "알림"
  - 연결 화면 목록을 보는 테스트가 있으면 `NOTIFICATIONS`를 더한다

### 프론트 단위

- [x] T045 [P] `frontend/tests/unit/check-style.test.ts`: T016 스크립트의 판정 함수를 내보내고, 금지 문자열(그라디언트, `backdrop-blur`, `shadow-lg`, `rounded-xl`, `rounded-t-2xl`, `font-["Inter"]`, 이모지)은 걸리고 허용 문자열(`rounded-lg`, `rounded-full`, `shadow-xs`, 주석 안 이모지)은 통과하는지 본다. 이름에 `US1-AC2`, `SC-007`
- [x] T046 [P] `frontend/tests/unit/messages.test.ts`(있음)에 문구 파일 이모지 없음 테스트를 더한다

### e2e

- [x] T047 [P] `frontend/e2e/ui-standard.spec.ts`: US1-AC1(사용자 화면 계산된 `font-family`에 Plex, 색은 범위 값), US1-AC3(범위 표시가 있는 화면의 `--signal`이 테마 파일 값과 같다), US1-AC2는 T045가 맡는다고 주석
- [x] T048 [P] `frontend/e2e/ui-shell.spec.ts`: US2-AC1~AC10. `/dev/ui`(곁줄 있음)와 `/notices`를 T043 폭으로
  - AC1·AC2: 1440·1920에서 본문 열과 곁줄의 `boundingBox` 폭이 같고, 왼쪽 여백과 오른쪽 여백이 같다(±1px)
  - AC3: 시험 메뉴 `children`으로 탭이 보이고 고른 메뉴에 `aria-current`
  - AC4~AC6: 1100·900·375에서 곁줄·이름·탭 줄·서랍. AC6은 `expectNoHorizontalOverflow`
  - AC7: 크루 목록은 이번에 없으므로 메뉴 띠 높이가 모자란 화면(높이 400px)에서 메뉴 띠 전체가 스크롤되어 마지막 항목에 닿는지로 본다. 크루 스펙이 생기면 고친다고 주석
  - AC8: 프로필 줄 위에 `border-top-width` 0, 바탕색이 메뉴 띠와 같다, 누르면 메뉴 셋
  - AC9: 안 읽은 수 3을 가로채 "알림" 항목과 375의 탭 줄에 "3"
  - AC10: 짧은 화면은 푸터 줄 아래 끝이 화면 아래 끝, 긴 화면은 본문 끝
- [x] T049 [P] `frontend/e2e/ui-modes.spec.ts`: US3-AC1(두 모드 `expectNoSeriousA11yViolations`, `/notices`·`/dev/ui`), US3-AC2(Tab으로 옮긴 요소의 `outline-width` 2px), US3-AC3(상태 배지에 글자가 있다)
- [x] T050 [P] `frontend/e2e/ui-access.spec.ts`: US6-AC1(첫 Tab 건너뛰기 → `#main` 포커스), AC2(`navigation`·`main`·`complementary` 이름, h1 하나), AC3(900 폭 아이콘 단추 `aria-label`과 툴팁), AC4(`reducedMotion: "reduce"`로 서랍을 열고 `transform` 변화 없음), AC5(프로필 줄 메뉴나 서랍에서 Tab이 안에서 돌고 Esc로 닫으면 연 단추로 포커스)
- [x] T051 [P] `frontend/e2e/ui-states.spec.ts`: US7-AC1~AC4. `/notices` 목록을 느린(`route` 지연)·빈·오류(500) 응답으로, AC4는 프로필 저장 단추
- [x] T052 `frontend/e2e/screens.spec.ts` 등 기존 e2e가 새 셸에서 깨지는 곳(사이드바 선택자, 계정 줄 벨·톱니)을 새 셸의 같은 역할 요소로 바꾼다. 기대 동작(AC)은 바꾸지 않는다 (원칙 V). 관리 셸 e2e는 고치지 않는다
- [x] T053 [P] `frontend/e2e/admin-unchanged.spec.ts`: US1-AC4·SC-008. 관리자로 사용자 관리·메뉴 관리·관리자 `/settings`를 두 모드로 열어 T002 기준값과 계산된 값이 같고, `font-family`에 Geist, `[data-ui="moa"]`가 없다. 메뉴 지우기 확인 창과 토스트의 `--popover`도 같은 값 (research.md R13)

### 추적

- [x] T054 `grep -rhoE 'US(1|2|3|6|7)-AC[0-9]+' frontend/e2e frontend/tests | sort -u | wc -l`이 26인지 본다

## Phase 9: PR 1 마무리

- [x] T055 frontend/에서 `npm run format`, `npm run check`. backend/에서 `./gradlew spotlessApply`, `./gradlew build`
- [x] T056 마이그레이션 번호를 정한다: dev를 받은 뒤 마지막 번호 + 1로 T015 파일 이름을 맞춘다
- [ ] T057 quickstart.md 2·4·6·7을 사람이 본다. 시험 계정 비밀번호가 필요하므로 에이전트는 하지 않는다 (원칙 VI)

---

# PR 2: 랜딩과 공개 화면 (`feat/020-landing`)

PR 1을 병합한 뒤 dev에서 딴다.

## Phase 10: User Story 9 - 처음 온 사람이 랜딩에서 moa가 무엇인지 알고 시작한다 (Priority: P2)

**Goal**: 로그인하지 않은 `/`는 랜딩, 로그인한 `/`는 깜빡임 없이 홈

**Independent Test**: 비공개 창과 로그인한 창에서 `/`를 1280·375로 연다 (quickstart.md 1)

- [ ] T058 [US9] 홈 내용을 옮긴다: `FE/app/(user)/(signed-in)/page.tsx`의 내용을 `FE/components/home/home-page.tsx`로 옮기고 그 page 파일을 지운다 (research.md R3)
- [ ] T059 [US9] `FE/app/(home)/page.tsx`를 만든다 (contracts/areas-and-routes.md "`/` 고르기")
  - 서버 컴포넌트. `readSessionHint(await cookies())`
  - 없음 → `<ThemeArea area="moa"><Landing /></ThemeArea>`
  - `member` → `<ThemeArea area="moa"><UserFrame><AuthGate onSignedOut="landing"><HomePage /></AuthGate></UserFrame></ThemeArea>`
  - `admin` → `redirect(ADMIN_HOME)`
  - `generateMetadata`: 표시 없음이면 제목 `moa`, 설명 `landing.meta.description`, 검색 엔진 허용. 있으면 제목 홈, `robots: { index: false }`
- [ ] T060 [US9] `FE/providers/auth-gate.tsx`에 `onSignedOut?: "signIn" | "landing"`을 더한다. `landing`이면 재발급 실패 때 로그인 화면으로 보내지 않고 `clearSessionHint()` 뒤 `router.refresh()`. 기본은 지금 동작(`signIn`)이다
- [ ] T061 [P] [US9] `FE/components/landing/landing.tsx`를 만든다 (FR-025, DS 6.6절, 2026-12-06)
  - 바탕 하나, 선 없음. `lg:grid lg:grid-cols-[minmax(0,45fr)_minmax(0,55fr)] lg:gap-x-12`(경계 = 화면 폭의 45%, 사이 3rem). 1024px 이상은 창을 고정(`lg:h-svh lg:overflow-hidden`)하고 소개 판만 따로 스크롤. 로그인 판은 왼쪽 칸 오른쪽 끝(`justify-self-end`, 최대 32rem) `lg:h-svh`, 맨 아래 푸터 줄: 표지, h1(`landing.title`), `SignInForm`(T067), "처음이세요?" + 계정 만들기(`variant="signal"`, `/sign-up`)
  - 소개 판은 오른쪽 칸 왼쪽 끝(`justify-self-start`, 최대 42rem): 워드마크·한 줄 소개, 기능 소개 줄 넷(번호·제목·설명), "이렇게 시작해요" 세 단계. 칸 전체가 `lg:h-svh lg:overflow-y-auto`. `LegalFooter`는 1024px 이상 로그인 판 맨 아래 가운데, 그 아래 폭은 화면 맨 아래, 선 없음
  - 게시물·파티·회원 내용 없음. 그림·그라디언트·움직임 없음 (DS 13장)
- [ ] T062 [P] [US9] `FE/app/(home)/opengraph-image.png`를 둔다: 1200×630, `bg-rail` 단색 위 `moa` 워드마크(Chakra Petch)와 시그널 색 한 줄. 사람이 디자인 도구로 만들거나, `next/og`로 만들 경우 색 값이 화면 코드에 들어가므로 png 파일로 둔다
- [ ] T063 [US9] `FE/app/(legal)/about/page.tsx`를 만든다 (FR-024). 문서 화면 틀(`(legal)` 레이아웃), 글은 `messages/ko.json`의 `about.*`(무엇을 하는 곳인지 짧게, 해요체). 메타 제목 "소개", 검색 엔진 허용. T028의 `about` 링크를 켠다
- [ ] T064 [US9] `frontend/messages/ko.json`에 `landing.*`(title "같이 할 사람, 지금 모여요", subtitle "오늘 시작하세요", or, signUp, haveAccount, signIn, meta.description), `about.*`, `home.title`(메타)을 더한다. 문구는 DS 6.6절 예시에서 시작하고 느낌표 없이 (DS 9장)

## Phase 11: User Story 4 - 처음 온 사람이 소셜 계정으로 시작한다 (Priority: P2, AC1~AC4)

**Goal**: 로그인 화면 두 판, Discord·Google 순 소셜 단추

**Independent Test**: `/sign-in`을 1440·375, 두 모드로 연다. 제공자 하나만 준 응답에서 빈자리 없음

- [ ] T065 [P] [US4] `frontend/public/brands/discord.svg`, `frontend/public/brands/google.svg`: 각 제공자 브랜드 페이지의 공식 로고 파일을 사람이 받아 넣는다. 에이전트는 그림을 지어 그리지 않는다. 파일이 없으면 단추는 글자만 보인다 (research.md R14)
- [ ] T066 [US4] `FE/components/auth/social-buttons.tsx`를 만든다 (FR-009, DS 6.4절)
  - 순서 `["discord", "google"]`, 서버 `/auth/oauth/providers`에 있는 것만
  - 높이 40px, 폭 가득, `rounded-lg`, 로고 20px 왼쪽 12px(`<img src="/brands/<제공자>.svg" alt="">`, 실패하면 숨김), 글자 `text-sm font-medium` 가운데. `bg-discord text-discord-foreground`, `bg-google text-google-foreground border-google-border`. 로고 크기·여백·모서리는 두 지침 원문을 열어 맞추고 다르면 지침을 따른다
  - 누르면 진행 중(`disabled` + `aria-busy`), 두 번 넘어가지 않는다. `window.location.assign(api.v1.oauth.authorizePath(provider, next))`
  - `messages/ko.json`의 `continueWith.discord` "Discord로 계속하기"를 더한다
- [ ] T067 [US4] 로그인 폼을 `FE/components/auth/sign-in-form.tsx`로 옮긴다 (DS 6.4절, 2026-12-06)
  - 지금 `(public)/sign-in/page.tsx`의 폼·안내·오류 처리를 그대로 옮기고, 소셜 단추를 `SocialButtons`로 바꿔 폼 위로, 사이에 "또는" 구분선. 카드 없음
  - `FE/app/(public)/sign-in/page.tsx`는 같은 쿼리로 `/`에 보낸다(`redirect`)
- [ ] T068 [US4] `FE/app/(public)/layout.tsx`는 지금 틀(가운데 한 열)을 둔다. 로그인 화면이 랜딩으로 합쳐져 두 판 틀이 필요 없다 (2026-12-06)

## Phase 12: 화면 모드 칸 (FR-026, US3)

- [ ] T069 [US3] `FE/components/settings/theme-mode-field.tsx`를 만든다 (research.md R10, DS 6.8절)
  - `<fieldset>` + `<legend>`("화면 모드"), `RadioGroup` 세 줄: 어둡게(`Moon`, 기본), 밝게(`Sun`), 기기 설정(`Monitor`). 줄마다 이름 + 한 줄 설명 `text-meta text-muted-foreground`, 줄 높이 48px 이상
  - `useTheme()`의 `theme`·`setTheme`. 고르면 바로 적용, 저장 단추·토스트 없음
- [ ] T070 [US3] `FE/app/(account)/settings/page.tsx`: 회원(`me.role !== "ADMIN"`)이면 `ThemeModeField`를 `PushToggle` 위에 둔다. 관리자 계정에는 두지 않는다 (지금 톱니 메뉴 그대로)
- [ ] T082 [US9] 로그인하지 않으면 랜딩으로 보낸다 (FR-025, 2026-12-06)
  - `FE/lib/next-path.ts`의 `signInPath(next)`가 `/?next=<주소>`를 돌려준다. `safeNextPath`는 `/sign-in`을 계속 거른다
  - `FE/app/(user)/layout.tsx`의 모든 화면을 `AuthGate`로 감싼다(`(signed-in)` 묶음 밖의 공지·모집·고객센터·파티도)
  - 프로필 줄의 로그인 단추(로그인 안 함 상태)는 지운다(셸은 로그인한 회원만 본다)
- [ ] T083 [US9] 프로필 줄을 프로필 카드 + 톱니로 바꾼다 (FR-023, DS 6.2절, 2026-12-06): `FE/components/shell/moa/profile-row.tsx`. 누르면 `Popover` 카드(아바타·닉네임·태그, "프로필 편집" 단추만). 오른쪽 톱니는 `/settings`. 768~1023px은 아바타 아래 톱니, 머리 줄은 아바타만
- [ ] T088 [US9] 홈·알림·내 파티·설정을 넓은 폭으로, 푸터 줄은 랜딩과 설정에만 (FR-024, 2026-12-06): `FE/components/shell/user-shell.tsx`의 `WIDE_PATHS`에 `/`, `/notifications`, `/my-party`, `/settings`, `/account/profile`을 더하고 `MoaShell`에 푸터 줄을 넘기지 않는다. `(public)`·`(legal)`·견본 화면의 `LegalFooter`를 뺀다. 설정 화면 맨 아래(회원만)에 둔다
- [ ] T089 [US9] 계정 관리를 설정으로 합치기 (FR-026, 2026-12-06): `FE/components/settings/account-actions.tsx`에 계정 관리 항목과 `WithdrawSection`을 더하고, `FE/components/profile/mypage-frame.tsx`의 탭과 폭 상한을 없앤다. `FE/app/(account)/account/profile/manage/page.tsx`는 쿼리를 붙여 `/settings`로 보낸다. `BE/.../SocialLoginApplication.java`의 `MANAGE_PATH`를 `/settings`로
- [ ] T090 [US9] 한 번 눌러 고르기와 글 상자 크기 고정 (FR-027, 2026-12-06): `FE/components/form/choice-buttons.tsx`를 만들고 `CodeSelect`가 그것을 그린다. 마이페이지(성별, 디스코드 공개 범위), 파티 만들기·고치기(인원), 모집 거르기, 초대 참가(포지션), 문의 쓰기(종류)의 드롭다운을 바꾼다. `FE/components/ui/textarea.tsx`에 `resize-none`. 내 파티의 `max-w-lg`를 없애고 파티 창을 `sm:max-w-2xl`로
- [ ] T091 [US9] 푸터 줄 다섯 링크와 설정 줄 배치 (FR-024·FR-026, 2026-12-06): `FE/components/legal/legal-footer.tsx`를 소개·도움말·이용약관·개인정보 처리방침·쿠키로(저작권 줄·고객센터·공지사항 없음). 공개 문서 `FE/app/(legal)/help/page.tsx`, `FE/app/(legal)/cookies/page.tsx`. `FE/components/settings/settings-row.tsx`(칸, 옵션 줄, 이동 줄, 동작 줄)로 바꾼다. 오른쪽 조작은 옵션 줄(화면 모드, 브라우저 알림, 소셜 계정)만, 비밀번호 변경·고객센터·로그아웃·탈퇴는 줄 전체를 누른다. 소셜 계정은 디스코드·구글 두 줄을 늘 그린다. 차례: 화면, 알림, 계정, 고객센터, 탈퇴
- [ ] T092 [US9] 탈퇴·로그아웃 강조와 탈퇴 확인 바꾸기 (018 FR-004, 2026-12-06): `FE/components/settings/settings-row.tsx`에 `SettingsSection tone="danger"`와 `SettingsButtonRow icon`을 더하고, 탈퇴 칸(`UserX`)에 쓰고, 로그아웃은 `danger`(글씨만 빨간색)로 한다. `FE/components/account-management/withdraw-dialog.tsx`는 지금 비밀번호(`me.hasPassword`일 때)와 확인 문구를 받는다. `BE/.../WithdrawalRequest.java`를 `password`·`confirmation`으로, `MemberWithdrawalService`가 문구와 비밀번호를 확인한다(V001 칸 `password`·`confirmation`). 탈퇴 인수 테스트 다섯 개의 요청 본문을 바꾼다
- [ ] T087 [US9] 설정 화면에 계정 칸(비밀번호 변경, 로그아웃)을 둔다 (FR-026, DS 6.10절): `FE/components/settings/account-actions.tsx`, 회원만. `messages/ko.json` `settings.account.*`. 프로필 줄 메뉴 문구(`shell.profileMenu.*`)는 지운다
- [ ] T084 [US9] 사용자 메뉴에서 고객센터를 뺀다 (FR-006): `backend/src/main/resources/db/migration/V<다음 번호>__ui_landing.sql`. `screen_key = 'SUPPORT' AND audience = 'USER' AND name = '고객센터'`이고 지워지지 않은 행만 소프트 삭제한다(관리자가 바꾼 행은 두기, docs/db.md). 메뉴 인수 테스트 기대값을 함께 고친다
- [ ] T085 [US9] 설정 화면에 고객센터 칸을 둔다 (FR-026, DS 6.9절): `FE/components/settings/support-links.tsx`, 회원만. `messages/ko.json` `settings.support.*`
- [ ] T086 [US9] `FE/components/legal/legal-footer.tsx`에 `publicOnly`를 더한다: 소개·이용약관·개인정보처리방침과 저작권 줄만 (FR-024)
- [ ] T071 [US3] `frontend/messages/ko.json`에 `settings.themeMode.*`(legend, dark, light, system과 설명)를 더한다

## Phase 13: PR 2 테스트 (PR 직전)

**Purpose**: US9 6개, US4-AC1~AC4 4개, FR-026

- [ ] T072 [P] `frontend/e2e/support/api.ts`의 `signedIn()`이 `page.context().addCookies([{ name: "moa_session", value: role === "ADMIN" ? "admin" : "member", url: <baseURL> }])`를 넣게 한다. `signedOut()`은 넣지 않는다. 주석: 쿠키가 없으면 `/`가 랜딩이다 (research.md R17)
- [ ] T073 `frontend/e2e/screens.spec.ts`의 "로그인하지 않고 `/` → 로그인 화면" 기대를 랜딩으로 바꾼다. spec FR-025가 먼저 바뀌었다 (원칙 V)
- [ ] T074 [P] `frontend/tests/unit/session-hint.test.ts`: 역할 → 값, 쓰기 속성(Path, Max-Age, SameSite), 지우기
- [ ] T075 [P] `frontend/e2e/landing.spec.ts`: US9-AC1~AC8 (AC7 랜딩으로 보내고 돌아오기, AC8 톱니 → 설정 → 고객센터)
  - AC1: 쿠키 없이 `/` → h1, 소셜 단추 순서, 로그인 단추, 푸터 줄, `navigation` 메뉴 띠 없음. 계정 만들기는 `SIGN_UP_PATH`가 없으므로 없음을 확인한다고 주석
  - AC2: `signedIn` 후 `/`의 첫 응답 HTML(`page.request.get("/")` 본문)에 랜딩 h1이 없다
  - AC3: Discord 단추가 인가 주소로 가고, `oauthError=failed`로 돌아오면 로그인 화면 실패 안내
  - AC4: 푸터 줄 링크 다섯과 저작권 줄, 소개·약관·공지를 쿠키 없이 연다
  - AC5: 375에서 단추 폭 = 열 폭, 가로 넘침 없음
  - AC6: `/`의 `og:title`·`og:description`·`og:image`가 있고 `robots`에 `noindex`가 없다. 낡은 표시(쿠키 있음 + 재발급 401) → 랜딩으로 바뀐다는 확인도 여기 둔다
- [ ] T076 [P] `frontend/e2e/sign-in-social.spec.ts`(또는 기존 `social-login.spec.ts`에 더함): US4-AC1~AC4. 제공자 응답 둘·하나, 두 단추 `boundingBox` 높이·폭·로고 x 같음, 누른 뒤 `aria-busy`, 실패 안내 위치
- [ ] T077 [P] `frontend/e2e/theme-mode.spec.ts`: FR-026. 처음 온 사람은 `colorScheme: "light"`에서도 `<html class="dark">`, 설정에서 밝게를 고르면 바로·새로고침 후에도 밝게, 기기 설정 + `emulateMedia` 변경을 따른다, `localStorage`에 `moa-theme`과 `theme`이 따로, 관리 셸 톱니로 바꿔도 `moa-theme`은 그대로. 이름에 `FR-026`
- [ ] T078 `grep -rhoE 'US(4|9)-AC[0-9]+' frontend/e2e frontend/tests | sort -u | wc -l`이 12인지 본다 (US9 8개, US4 4개)

## Phase 14: PR 2 마무리

- [ ] T079 frontend/에서 `npm run format`, `npm run check`
- [ ] T080 `specs/README.md`에서 `020-ui-foundation` 상태를 `구현됨`으로 바꾼다. US4-AC5·AC6, US5가 남았음을 그 줄에 적는다
- [ ] T081 quickstart.md 1·3·5를 사람이 본다 (원칙 VI)

## Phase 15: 다시 디자인 (2026-12-10, PR 3)

**Purpose**: spec Session 2026-12-10. 밝게 기본, 초록·우드, Pretendard, 모서리 차례, Discord 로그인 빼기, 검색(FR-028). 배치·동작 요구(랜딩 45%·같은 바탕, 푸터 줄 두 곳, 설정 줄, 고르기 단추, 탈퇴 확인 등)는 바꾸지 않는다. 브랜치 `design/020-redesign`

토큰·글꼴

- [x] T093 `frontend/src/app/theme.css`: 사용자 화면 범위 값을 design-system.md 4.1절로 바꾼다. 밝게가 `:root:has([data-ui="moa"])`, 어둡게가 `:root.dark:has(...)`. `signal*`·`rail*`·`discord*` 토큰을 빼고 `primary-soft*`·`wood*`를 더한다. 사용자 화면 범위의 `--radius`는 `0.625rem`
- [x] T094 `frontend/src/app/globals.css` `@theme inline`: 뺀 토큰의 `--color-*`를 지우고 새 토큰을 더한다. `--font-display`를 빼고 `--font-heading`·`--font-google`을 둔다. 글자 크기 단계를 design-system.md 3절 값으로
- [x] T095 `frontend/src/app/layout.tsx`: IBM Plex Sans KR·Chakra Petch·IBM Plex Mono를 빼고 Pretendard 동적 조각을 내려 준다(design-system.md 2절. npm `pretendard`, 글꼴 파일이 우리 서버에서 나가는지 확인). Geist는 관리 셸용으로 둔다. Google Sans를 받을 수 있는 출처·라이선스를 확인하고 결과를 design-system.md 2절에 적는다
- [x] T096 `frontend/src/providers/theme-area.tsx`: 사용자 화면 `defaultTheme`를 `light`로. 설정 화면 화면 모드 고르기 단추 차례를 밝게·어둡게·기기 설정으로(문구 `messages/ko.json`)
- [x] T097 `frontend/src/components/ui/button.tsx`: `signal` 종류를 `soft`(`bg-primary-soft text-primary-soft-foreground`)로 바꾼다. 관리 셸 모양은 그대로
- [x] T098 `frontend/scripts/check-style.mjs`: `rounded-md`·`rounded-xl` 이상 금지를 없애고 `rounded-[...]`만 막는다. 글꼴 이름 목록에 `Chakra Petch`, `IBM Plex`를 더하고 `Pretendard`를 뺀다. `frontend/scripts/contrast.mjs`가 새 토큰 짝을 재게 한다

화면

- [x] T099 사용자 화면 코드의 `bg-signal`·`text-signal-strong`·`bg-rail`·`font-display`와 라벨의 `font-mono`를 design-system.md 4·7장 값으로 바꾼다(`components/shell/moa/*`, `components/landing/landing.tsx`, `app/(account)/notifications/page.tsx`, `app/(sample)/dev/ui/ui-sample.tsx` 등. `grep -rn "signal\|bg-rail\|font-display" frontend/src`가 0줄). 모서리는 design-system.md 5장 표대로
- [x] T100 자리 표시 컴포넌트 `frontend/src/components/party/seats.tsx`(새): 찬 자리 아바타, 빈 자리 점선 원, "N자리 남음", 화면 읽기 문구 한 줄(design-system.md 7장). 008 모집 목록 줄과 랜딩 견본 카드가 쓴다
- [x] T101 `frontend/src/components/landing/landing.tsx`: 오른쪽 판에 큰 제목·견본 카드(자리 표시)·번호 없는 기능 줄·번호 있는 "이렇게 시작해요"(design-system.md 6.6). 로그인 판은 카드 없이 같은 바탕, 계정 만들기는 `soft`
- [x] T102 Discord 로그인 빼기(`010` Session 2026-12-10): `components/auth/social-buttons.tsx`, `components/account-management/social-accounts.tsx`(구글·네이버 두 줄), `types/social-accounts.ts`·`lib/sign-up-email.ts`의 `"DISCORD"`, `messages/ko.json`의 디스코드 로그인 문구. 마이페이지 디스코드 태그(`profile-form.tsx`, `schemas/profile.ts`, `types/profile.ts`)는 그대로 둔다
- [x] T103 소셜 단추: `components/auth/social-buttons.tsx`를 design-system.md 6.4 "소셜 단추 규칙"대로. 순서 Google, 네이버, 둘 다 알약. Google은 Light/Dark 테마 색과 여백 12/10/12. 네이버는 `022`의 `naver*` 토큰을 두 모드에 그대로 둔다. 시작 전에 사람이 네이버 로그인 버튼 사용 가이드에서 알약 모양이 되는지 확인한다 (2026-12-20: 만들었고, 가이드 확인은 아직 사람이 해야 한다)

검색 (FR-028)

- [ ] T104 `frontend/src/app/layout.tsx` `metadataBase`(환경 변수 사이트 주소, 없으면 로컬)와 `verification`(Google·네이버 환경 변수, 없으면 넣지 않음). `frontend/.env.example`에 두 이름을 더한다 (2026-12-20: 코드는 `SITE_URL`·`GOOGLE_SITE_VERIFICATION`·`NAVER_SITE_VERIFICATION`을 읽는다. `.env.example`에 이름을 더하는 것이 남았다)
- [x] T105 [P] `frontend/src/app/robots.ts`, `frontend/src/app/sitemap.ts`: 검색에 올리는 여섯 화면만
- [x] T106 [P] 여섯 화면의 `generateMetadata`에 `description`·`alternates.canonical`·`openGraph`, 랜딩에 `WebSite` JSON-LD
- [x] T107 `frontend/src/app/(legal)/terms/page.tsx`, `privacy/page.tsx`, `components/legal/legal-page.tsx`: 서버 컴포넌트에서 본문을 받아 그린다(받은 HTML에 본문이 있다). 실패하면 지금 오류 화면

테스트 (PR 직전)

- [x] T108 [P] e2e 기대를 고친다: `theme-mode.spec.ts`(처음 온 사람은 밝게), `landing.spec.ts` AC1·AC3(Google, 네이버 순), `sign-in-social.spec.ts`(두 단추와 아이디 로그인 단추의 높이·폭 같음, 하나만 설정된 경우), 소셜 계정 두 줄
- [x] T109 [P] `frontend/e2e/seo.spec.ts`(새): `/robots.txt`·`/sitemap.xml` 내용, `/terms`·`/privacy` 첫 응답 HTML에 본문 글, 여섯 화면 `canonical`·`og:*`, 로그인 화면 `noindex` (2026-12-20: 화면 검사에는 백엔드가 없어 약관 본문을 거르는 것은 단위 테스트 `tests/unit/legal-server.test.ts`로 본다)
- [ ] T110 frontend/에서 `npm run format`, `npm run check`. 사용자 화면 두 모드·두 폭(1440, 375) 화면 갈무리를 PR에 붙인다(사람이 본다)

---

## Dependencies & Execution Order

### 단계

- PR 1: Phase 1 → Phase 2 → US1(Phase 3) → US2(Phase 4) → US3·US6·US7(Phase 5~7) → Phase 8 테스트 → Phase 9
- PR 2: PR 1 병합 → Phase 10(US9) → Phase 11(US4) → Phase 12 → Phase 13 테스트 → Phase 14
- PR 3 (2026-12-10 다시 디자인): T093~T098 → T099~T103 → T104~T107 → T108~T110
- Phase 2 안: T007 → T008 → T009, T010 → T011 (T009의 `(account)`도 T010을 쓴다)
- US2 안: T021~T028 → T029, T030은 T029와 함께

### 스토리 사이

| 스토리 | 기대는 것 | 이유 |
|---|---|---|
| US1 | Foundational | 토큰·범위가 있어야 검사 대상이 정해진다 |
| US2 | Foundational, US1(T019) | 셸을 만들기 전에 지금 화면이 각진 규칙을 통과해야 한다 |
| US3 | US2 | 셸 화면에서 대비를 잰다 |
| US6 | US2 | 셸의 영역·툴팁 |
| US7 | Foundational | 셸과 따로 할 수 있다 |
| US9 | PR 1 전체 | `UserFrame`, `ThemeArea`, 세션 표시 쓰기(T011)를 쓴다 |
| US4 | US9(T066을 랜딩이 쓴다) | 소셜 단추를 랜딩·로그인이 함께 쓴다. T066을 먼저 만들어도 된다 |

## Parallel Example

```text
Phase 2: T003(layout.tsx), T004(theme.css), T006(layout-tokens.css), T010(session-hint.ts), T012~T015는 모두 다른 파일이다
US2: T021~T025, T027은 shell/moa/ 아래 서로 다른 파일이다. T026(use-menu)과 T028(legal-footer)도 따로
Phase 8: T045~T053은 모두 다른 테스트 파일이다
PR 2: T061(landing), T063(about), T066(social-buttons), T069(theme-mode-field)는 서로 다른 파일이다
```

## Phase 16: 본문 폭 하나, 메뉴 띠 정리 (2026-12-27)

**Goal**: 사용자 셸의 본문 폭을 하나로 두고, 메뉴 띠를 찾는 곳(고정 메뉴)과 내 모임(크루 목록 자리의 내 파티·내 길드)으로 나눈다 (spec.md Session 2026-12-27)

**Independent Test**: 홈·모집·파티 화면·길드 화면·공지 본문을 차례로 열어 본문 폭이 모두 같은지 본다. 메뉴 띠의 "내 길드" 칸에서 길드를 눌러 바로 길드 화면으로 간다

- [x] T111 `layout-tokens.css`에 `--content-max-width`. `MoaShell`에서 `wide`를 없애고 본문 열을 이 폭 하나로, `UserShell`의 `WIDE_PATHS`·`WIDE_PATTERNS`를 없앤다
- [x] T112 메뉴 띠 크루 목록 자리 `components/shell/moa/my-spaces.tsx`: 내 파티·내 길드 칸. 고정 메뉴에서 `/my-party`·`/my-guilds`를 뺀다(메뉴 띠, 서랍, 아래 탭 줄)
- [x] T113 프로필 카드에 내 숏폼·고객센터. 홈 머리 줄은 "올리기"만
- [x] T114 파티 화면: 멤버면 1024px 이상 두 단(왼쪽 멤버·신청·초대, 오른쪽 채팅)
- [x] T115 채팅 묶음 조각 `components/chat/chat-lines.tsx`(같은 사람 5분 안이면 한 묶음). 길드·파티 채팅이 함께 쓰고, 채팅 칸은 화면 높이에 맞춘다
- [x] T116 테스트: 묶음 나누기 단위 테스트, 셸 단위·e2e에서 바뀐 곳(메뉴 띠 줄, 홈 단추, 채팅 이름 줄)

## Implementation Strategy

### MVP

Phase 1~2 → US1 → US2 (T001~T032)까지가 MVP다. 사용자 화면이 새 테마·각진 모양·새 셸로 보이고 관리 셸은 그대로다. 여기서 quickstart.md 2·4로 확인한다.

### 이어서

1. US3·US6·US7: 대비·키보드·상태 기준을 맞춘다
2. Phase 8 테스트, Phase 9 마무리 → PR 1
3. PR 2: 랜딩(US9) → 로그인 화면(US4) → 화면 모드 칸 → 테스트 → PR 2

### 사람이 할 일

- T057, T081: 화면 확인 (시험 계정 비밀번호)
- T062: 대표 그림 png
- T065: 제공자 공식 로고 파일 (Google·네이버는 들어갔다, 2026-12-14)
- T103: 네이버 로그인 버튼 사용 가이드 확인 (알약 모양, 여백, 어두운 바탕)
- FR-028: 도메인이 정해지면 사이트 주소 환경 변수, Google Search Console·네이버 서치어드바이저 등록과 확인 값
- 001 담당(haily)에게 알림 메뉴와 공지 순서를 알린다
