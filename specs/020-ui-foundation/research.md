# Research: UI 기반 (ui-foundation)

spec.md와 design-system.md가 plan으로 넘긴 질문에 답한다. 값(색·크기·와이어프레임)은 design-system.md가 정본이고, 여기는 "어떻게 붙이는가"만 정한다.

## R1. 사용자 화면 범위 표시를 붙이는 방법

**Decision**: 사용자 화면의 라우트 묶음 레이아웃이 `<div data-ui="moa" class="contents">` 표시 요소를 그리고, 테마 파일은 `:root:has([data-ui="moa"])`(밝게)와 `:root.dark:has([data-ui="moa"])`(어둡게) 아래에 사용자 값을 둔다. 값은 문서 뿌리(`<html>`)의 변수가 되므로 `body` 바로 아래로 떠서 그려지는 창·메뉴·토스트도 같은 값을 쓴다.

- 붙이는 곳: `(user)`, `(public)`, `(legal)`, `(home)`(R3), 회원의 `(account)`(R2), 견본 `(sample)`. `(admin)`, 관리자 계정의 `(account)`, `(dev)`에는 붙이지 않는다
- 선택자 무게: `:root:has([data-ui])`는 (0,2,0), 어둡게는 (0,3,0)이라 지금의 `:root`·`.dark` 값과 `next/font` 변수 클래스를 이긴다
- 클라이언트 이동으로 관리 셸에서 사용자 화면으로(또는 반대로) 옮겨도 표시 요소가 생기고 없어지는 것만으로 값이 바뀐다. 스크립트가 필요 없다

**Rationale**: App Router의 루트 레이아웃은 클라이언트 이동 때 다시 그려지지 않는다. 그래서 루트 레이아웃이 `<html data-ui>`를 붙이면 로그인 화면에서 `/admin`으로 옮긴 뒤에도 값이 남는다. 표시 요소는 그 화면을 그리는 레이아웃이 함께 그리고 함께 치우므로, 서버의 첫 그림과 클라이언트 이동 모두에서 맞다. `:has()`는 Chrome 105, Safari 15.4, Firefox 121부터 된다.

**Alternatives considered**:
- 루트 레이아웃에서 주소(프록시가 넣은 요청 머리)로 `<html data-ui>`를 정한다: 첫 그림은 맞지만 클라이언트 이동 뒤에 틀린다
- 클라이언트 효과로 `<html>`에 속성을 붙인다: 서버 그림에 없어 첫 그림에 관리 셸 값이 잠깐 보인다
- 셸 안쪽 요소에만 범위를 둔다(`[data-ui] { ... }`): 떠 있는 층이 범위 밖에서 그려진다(design-system.md 4.1)

## R2. 화면 모드를 두 셸이 따로 두는 방법

**Decision**: 루트 `AppProviders`에서 `ThemeProvider`와 `Toaster`를 빼고, 셸 영역마다 `ThemeArea` 하나를 둔다.

| 영역 | 저장 이름 (localStorage) | 기본값 | 고르는 곳 |
|---|---|---|---|
| 사용자 (`area="moa"`) | `moa-theme` | `dark` | 설정 화면의 화면 모드 칸 (FR-026) |
| 관리 (`area="admin"`) | `theme` (지금 이름 그대로) | `system` | 계정 줄 톱니 메뉴 (지금 그대로) |

- `ThemeArea`는 `ThemeProvider`(`attribute="class"`, `enableSystem`, `disableTransitionOnChange`)와 그 영역의 `Toaster`를 함께 그린다. 사용자 영역은 R1의 표시 요소도 그린다
- 관리 셸은 지금 저장 이름을 그대로 쓰므로 관리자가 이미 고른 값이 남는다. 사용자 화면은 새 이름이라 처음에는 모두 어둡게다(FR-026 "처음 온 사람")
- next-themes는 안쪽에 공급자를 또 두면 안쪽을 무시한다(`useContext`가 있으면 자식만 그린다). 그래서 루트에 공급자를 남겨 두고 겹쳐 둘 수 없다. 영역 공급자는 서로 겹치지 않는 레이아웃에만 둔다
- 첫 그림: next-themes가 그리는 머리 스크립트가 페인트 전에 `<html>`에 `dark` 클래스를 붙인다. 서버에서 그린 첫 화면은 고른 모드로 보인다(FR-026 깜빡임 없음)
- 영역을 건너는 이동(관리자 로그인 → `/admin`, 관리 셸 로그아웃 → `/sign-in`)은 문서 이동(`window.location.assign`)으로 한다. 클라이언트 이동이면 새 공급자의 효과가 돌기 전 한 장면이 앞 영역 모드로 보일 수 있다. 회원은 영역을 건너지 않는다
- 루트의 `not-found`·`error`는 사용자 영역으로 감싼다(관리자가 볼 일이 거의 없고, 처음 온 사람이 가장 많이 본다)

**Rationale**: 저장 이름을 나누면 한쪽에서 고른 값이 다른 쪽을 덮어쓰지 않는다(FR-026). 기본값을 영역마다 둘 수 있는 것은 공급자를 나누는 것뿐이다.

**Alternatives considered**:
- 공급자 하나 + 저장 이름 하나: 기본값을 둘로 둘 수 없고, 관리자가 고른 값이 사용자 화면에 따라온다
- 공급자 하나 + `forcedTheme`: 사용자 화면에서 회원이 고를 수 없게 된다
- 루트 공급자의 옵션을 주소로 바꾼다: 루트 레이아웃이 클라이언트 이동 때 다시 그려지지 않는다(R1)

## R3. `/` 한 주소에서 랜딩과 홈을 나누는 방법

**Decision**: 로그인 여부를 서버가 읽을 수 있게 "세션 표시 쿠키" `moa_session`을 둔다. `/` 페이지(서버 컴포넌트)가 그 값으로 무엇을 그릴지 고른다.

- 값: `member` 또는 `admin`. 비밀값이 아니라 어느 화면을 그릴지 고르는 표시일 뿐이다. 권한은 지금처럼 액세스 토큰으로 API가 막는다
- 속성: `Path=/`, `SameSite=Lax`, `Max-Age` 14일(리프레시 토큰 수명 `jwt.refresh-token-ttl` 기본값과 같다), https면 `Secure`. 프론트가 쓰므로 `HttpOnly`가 아니다
- 쓰는 때: 로그인·소셜 로그인·가입을 마치고 내 정보를 읽은 뒤(첫 화면으로 가기 전), 재발급이 성공해 내 정보를 읽을 때마다(수명을 늘린다). 쓰는 곳은 `lib/session-hint.ts` 한 곳이다
- 지우는 때: 로그아웃, 재발급 실패, 탈퇴
- `/` 페이지
  - 표시 없음 → 랜딩(사용자 영역, 메뉴 띠 없음). 검색 엔진과 처음 온 사람은 늘 여기다
  - `member` → 홈(사용자 영역 + 사용자 셸 + 로그인 확인). 랜딩을 그리지 않는다(US9-AC2)
  - `admin` → 서버에서 `/admin`으로 보낸다
  - 표시가 낡았다(쿠키는 있는데 재발급 실패): 로그인 확인이 실패하면 표시를 지우고 `router.refresh()` → 서버가 랜딩을 그린다. 이때만 홈 자리 표시가 잠깐 보였다가 랜딩이 된다. 로그인 화면으로 보내지 않는다
- 홈 화면 내용은 `(user)/(signed-in)/page.tsx`에서 컴포넌트로 옮기고, `(user)/(signed-in)/page.tsx`는 지운다(같은 주소의 페이지가 둘이면 빌드가 실패한다)
- `(user)` 레이아웃이 감싸던 것(로그인 확인, 관리자 막기, 사용자 셸)은 `UserFrame` 컴포넌트로 묶어 `(user)` 레이아웃과 홈이 같이 쓴다

**Rationale**: 리프레시 토큰 쿠키는 경로가 `/api/v1/auth`라 `/`를 그리는 서버 요청에 붙지 않는다(`proxy.ts` 주석). 액세스 토큰은 메모리에만 있다. 서버가 로그인 여부를 알 길이 없으니, 화면 고르기용 표시만 따로 둔다.

**Alternatives considered**:
- 리프레시 토큰 쿠키 경로를 `/`로 넓힌다: 모든 화면 요청에 리프레시 토큰이 실려 노출 범위가 넓어진다
- 백엔드가 표시 쿠키를 같이 내린다: 소셜 로그인 돌아오기까지 백엔드 세 곳을 고쳐야 하고, 프론트만으로 같은 일을 할 수 있다
- 클라이언트에서 재발급 결과를 보고 고른다: 서버 그림이 없어 검색 엔진이 랜딩을 못 읽고(US9-AC6), 로그인한 회원에게 랜딩이나 빈 화면이 잠깐 보인다
- 홈을 `/home`으로 옮기고 `/`는 랜딩만: 메뉴 "홈"의 주소(`/`)와 001 연결 화면을 바꿔야 하고, 로그인한 회원의 `/`에서 한 번 더 이동한다

## R4. 글꼴 세 벌을 받는 방법

**Decision**: `app/layout.tsx`에서 `next/font/google`로 받는다. 관리 셸의 Geist 두 벌은 그대로 둔다.

| 글꼴 | 변수 | 굵기 | 옵션 |
|---|---|---|---|
| IBM Plex Sans KR | `--font-plex-kr` | 400, 500, 700 | `display: "swap"`, `preload: false`, `subsets` 없음 |
| Chakra Petch | `--font-chakra` | 600, 700 | `subsets: ["latin"]`, `display: "swap"` (preload) |
| IBM Plex Mono | `--font-plex-mono` | 400, 500 | `subsets: ["latin"]`, `display: "swap"`, `preload: false` |

- Next 문서(`node_modules/next/dist/docs/01-app/03-api-reference/02-components/font.md`): `subsets`는 미리 받을(preload) 범위만 정한다. 글꼴 파일은 Google CSS의 `unicode-range` 조각 그대로 빌드 때 받아 우리 서버가 내려 준다. IBM Plex Sans KR의 `subsets` 값은 `latin`, `latin-ext`뿐이라(한글 값이 없다), 한글 조각은 preload 없이 쓰이는 조각만 브라우저가 받는다
- `preload: false`면 `subsets`가 없어도 된다. 한글 글꼴은 관리 화면에서 쓰이지 않으므로 관리 화면에서는 받지 않는다(범위 밖에서 `font-family`에 없다)
- 범위 안에서 `--font-sans`, `--font-heading`, `--font-mono`를 새 변수와 대체 글꼴로 덮고, `@theme inline`에 `--font-display`를 더한다(design-system.md 2절)

**Rationale**: FR-003(직접 내려 줌)·FR-019(쓰는 굵기만, 기기 글꼴부터)를 그대로 만족한다.

**Alternatives considered**: 글꼴 파일을 저장소에 두고 `next/font/local`: 한글 조각 나누기를 손으로 해야 한다.

## R5. 배치 상수

**Decision**: design-system.md 6.1절의 새 상수는 `layout-tokens.css` `:root`에 새 이름으로 더한다. 관리 셸이 쓰는 `--header-height`(사이드바 셸 좁은 화면 머리 줄, 문서 화면 머리 줄)는 범위 안(`:root:has([data-ui="moa"])`)에서만 `3rem`으로 덮는다. `--rail-width`·`--panel-width`는 관리 셸용으로 그대로 둔다. `--landing-column`(`18.75rem`)을 더한다.

**Rationale**: 관리 셸 상수를 바꾸지 않는다(FR-022).

## R6. 사용자 셸을 만드는 방법

**Decision**: shadcn `Sidebar`(관리 셸이 쓰는 `SidebarShell`)를 쓰지 않고 `components/shell/moa/` 아래에 사용자 셸을 새로 만든다. `user-shell.tsx`는 새 셸을 그리도록 바꾸고, `SidebarShell`·`account-bar.tsx`·`theme-menu.tsx`는 관리 셸 전용으로 남긴다.

| 조각 | 하는 일 |
|---|---|
| `MoaShell` | 격자 틀. 메뉴 띠 + 남은 공간 가운데의 본문 열(+곁줄). 폭 기준은 CSS(`md`·`lg`·`xl`)로만 바꾼다 |
| `NavBand` | 표지, 고정 메뉴, 크루 목록 자리, 프로필 줄. 768~1023px은 아이콘만(이름은 툴팁과 `aria-label`) |
| `ProfileRow` | 줄 전체가 메뉴 단추. 내 프로필(`/account/profile`), 설정(`/settings`), 로그아웃. 로그인하지 않았으면 로그인 단추 |
| `BodyHeader` | 본문 열 머리 줄. 화면 제목(h1은 각 화면이 둔다)과 2단계 메뉴 탭(그 1단계 메뉴의 `children`) |
| `MobileHeader`·`TabBar`·`NavDrawer` | 767px 이하. 머리 줄(표지, 화면 제목, 내 아바타), 아래 탭 줄(고정 메뉴 앞 넷 + 더보기), 서랍(`Sheet`, 메뉴 띠 전체) |
| `Aside` | 곁줄. R8 |

- 넓이에 따라 무엇을 보일지는 CSS 클래스(`hidden md:flex` 등)로만 정한다. `useIsMobile` 같은 JS 판정은 서버 그림과 달라 첫 그림이 흔들리므로, 서랍 열림 상태에만 쓴다
- 크루 목록 칸은 크루 기능이 없으므로 두지 않는다(FR-006). 자리만 남기고 크루 스펙이 채운다
- 메뉴 데이터는 지금 `useUserMenu()`(서버 `/menus/user`)를 그대로 쓴다. 새 공지 점(006)은 그대로, 알림 배지(R7)를 더한다

**Rationale**: shadcn `Sidebar`는 접힘 쿠키·오프캔버스 동작이 있고 한 줄 메뉴 띠·아이콘만 폭·아래 탭 줄과 맞지 않는다. 관리 셸과 나누면 관리 셸이 바뀌지 않는다(FR-022).

**Alternatives considered**: `SidebarShell`에 옵션을 더한다: 관리 셸 코드가 함께 바뀌어 SC-008 위험이 커진다.

## R7. "알림" 메뉴 항목

**Decision**: 백엔드에 연결 화면 `NOTIFICATIONS`(`/notifications`, 로그인 필요)를 더하고, 마이그레이션 `V<다음 번호>__ui_foundation.sql`로 사용자 메뉴 행 하나(이름 "알림", 아이콘 `bell`, 순서 35, 보이기 `MEMBER`)를 넣는다. 번호는 PR 직전에 정한다(지금 마지막은 V16). 프론트는 `/notifications`인 메뉴 항목에 안 읽은 수 배지를 단다(007의 안 읽은 수 쿼리를 그대로 쓴다).

- 순서 35는 모집(30)과 내 파티(40) 사이다(FR-006 차례). 공지(20)를 내 파티 뒤로 옮기는 것은 001 담당이 정한다(spec.md "다른 스펙에 반영할 곳"). 이 PR은 기존 메뉴 행을 고치지 않는다(`docs/db.md`)
- 아이콘 이름 `bell`이 프론트 `components/menu/icons.ts`에 없으면 더한다

**Rationale**: 사용자 메뉴는 모두 서버 메뉴다(`menu.ts` 주석). 코드로 끼워 넣으면 메뉴 관리에서 순서를 바꿀 수 없다(FR-006 "차례는 메뉴 관리에서 바꿀 수 있다").

## R8. 곁줄

**Decision**: 곁줄은 기능이 꽂는 묶음 목록(`AsideModule[]`)을 받는 자리로만 만든다. 꽂힌 묶음이 없으면 곁줄을 그리지 않고 본문 열만 가운데에 둔다. 이 스펙은 묶음을 꽂지 않는다(어떤 묶음을 둘지는 각 기능 스펙, FR-007). 검색 칸도 검색 기능이 생길 때 묶음으로 꽂는다.

**Rationale**: 빈 `complementary` 영역은 화면 읽기 도구에 빈 영역으로 읽힌다. 1280px 이상의 3열 배치(US2-AC1·AC2)는 `/dev/ui` 견본 화면에서 시험 묶음으로 확인한다.

## R9. 푸터 줄과 소개 화면

**Decision**: `components/legal/legal-footer.tsx`를 넓혀 소개·이용약관·개인정보처리방침(굵게)·고객센터·공지사항과 저작권 줄을 둔다(design-system.md 6.7). 쓰는 곳은 그대로(사용자 셸 본문 아래, 문서 화면, 가입 화면)이고 랜딩을 더한다. 소개는 `(legal)/about/page.tsx`로 문서 화면 틀을 쓰고 글은 `messages/ko.json`의 `about.*`에 둔다. 저작권 해는 그릴 때의 해다.

- `font-semibold`는 쓰지 않는 굵기라 개인정보처리방침은 `font-bold`로 바꾼다(design-system.md 2절)

## R10. 설정의 화면 모드 칸

**Decision**: `components/settings/theme-mode-field.tsx`를 만들어 회원의 설정 화면에만 둔다(관리자 계정은 지금 톱니 메뉴). 사용자 영역의 `useTheme()`로 `dark`·`light`·`system`을 바로 바꾼다. `RadioGroup` 세 줄, `<fieldset>`·`<legend>`.

## R11. 포커스 표시

**Decision**: `globals.css`에 범위 규칙 하나를 둔다: `:root:has([data-ui="moa"]) :focus-visible { outline: 2px solid var(--ring); outline-offset: 2px; }`. 컴포넌트의 기존 `ring-3 ring-ring/50` 클래스는 고치지 않는다(관리 셸이 쓴다). 사용자 범위의 `--ring` 값은 design-system.md 4절 값으로, 두 모드에서 3:1 이상이다.

**Rationale**: 컴포넌트 클래스를 바꾸지 않고 범위 안에서만 기준을 맞춘다(FR-022, design-system.md 14절).

## R12. "AI 느낌" 검사

**Decision**: `scripts/check-style.mjs`를 새로 두고 `npm run check`에 `check:style`로 더한다. 문구 파일의 이모지는 `check-i18n.mjs`에 더한다.

| 검사 | 찾는 것 | 보지 않는 곳 |
|---|---|---|
| 그라디언트 | `bg-(gradient\|linear\|radial\|conic)-`, `from-`·`via-`·`to-` 색 클래스, `bg-clip-text` | `components/ui` |
| 유리 효과 | `backdrop-` | `components/ui` |
| 큰 그림자 | `shadow-(md\|lg\|xl\|2xl)`, `shadow-[` | `components/ui` |
| 큰 모서리 | `rounded-md`, `rounded-(xl\|2xl\|3xl\|4xl)`, `rounded-[` (방향 붙은 꼴 `rounded-t-xl` 등 포함) | `components/ui` |
| 글꼴 이름 | `Inter`, `Pretendard`, `Geist`, `Poppins`, `Roboto` 등 따옴표 안의 글꼴 이름, `font-[` | `app/layout.tsx`(글꼴 받는 곳) |
| 이모지 (코드) | `\p{Extended_Pictographic}` (주석 제외) | 생성 코드 |
| 이모지 (문구) | `messages/*.json` 값의 `\p{Extended_Pictographic}` | 없음 |

- 관리 화면 코드(`app/(admin)`, `components/shell/{admin-shell,sidebar-shell,account-bar,theme-menu}.tsx`, `components/kit`)는 지금 모양을 두므로 그라디언트·그림자·모서리·글꼴 검사에서 뺀다. 빼는 목록은 스크립트 머리에 둔다
- 검사 스크립트 자체의 시험은 `tests/unit/check-style.test.ts`에서 시험용 문자열로 본다(SC-007)

## R13. 관리 셸이 바뀌지 않았는지 보는 방법 (SC-008)

**Decision**: e2e에서 관리 화면(사용자 관리, 메뉴 관리, 관리자 설정)을 두 모드로 열고, 문서 뿌리와 대표 요소의 계산된 값(`--background`, `--primary`, `--radius`, `font-family`에 Geist, `--header-height`)이 변경 전 값과 같은지 본다. 기대값은 지금 `theme.css`의 `:root`·`.dark` 값에서 옮긴다. 범위 표시 요소(`[data-ui="moa"]`)가 없는지도 본다.

**Rationale**: 화면 사진 비교는 CI의 글꼴·렌더링 차이로 흔들린다. 바뀌면 안 되는 것은 값이므로 값을 비교한다.

**Alternatives considered**: Playwright `toHaveScreenshot`: 기준 사진을 운영체제마다 둬야 하고, 데이터가 바뀌면 깨진다.

## R14. 로그인 화면과 제공자 로고

**Decision**: 로그인 화면(`(public)/sign-in`)을 design-system.md 6.4절 두 판으로 바꾸고, 소셜 단추를 `components/auth/social-buttons.tsx` 하나로 모아 로그인·랜딩이 같이 쓴다(Discord, Google 순, 서버 `/auth/oauth/providers`가 준 제공자만, 진행 중 표시). 지금 로그인 화면의 제공자 목록(`SOCIAL_PROVIDERS = ["google"]`)에 `discord`를 앞에 더한다. 백엔드에 Discord 설정이 없으면 서버가 주지 않으므로 단추가 보이지 않는다(US4-AC2). 동작은 `010`의 것을 그대로 쓴다.
- 계정 설정의 소셜 칸(FR-010, US4-AC5·AC6)은 이번에 만들지 않는다. 연결·해제 화면(`010` FR-006)이 프론트에 아직 없다. 그 화면을 만드는 PR이 6.5절 모양을 따르고 두 AC의 테스트를 쓴다

- 로고는 각 제공자가 낸 공식 그림 파일을 `public/brands/discord.svg`, `public/brands/google.svg`로 둔다. 파일은 제공자 브랜드 페이지에서 사람이 받아 넣는다(그림을 지어 그리지 않는다). 받기 전에는 글자만으로 단추가 보인다(spec.md 엣지 케이스)
- 제공자 단추의 로고 크기·여백·모서리는 구현할 때 Discord·Google 브랜드 지침 원문을 열어 맞춘다(design-system.md 6.4절 "지침이 먼저")
- `(public)/layout.tsx`의 가운데 상자 틀은 두 판 틀로 바꾸고, 닉네임 정하기 화면(`sign-up/nickname`)도 같은 틀을 쓴다

## R15. 계정 만들기 단추 (019)

**Decision**: 랜딩과 로그인 화면은 계정 만들기 주소(`SIGN_UP_PATH`)가 정의되어 있을 때만 그 단추와 "또는" 구분선을 그린다. 지금 dev에는 019의 백엔드(이메일 가입 API)만 있고 가입 화면이 없으므로 020은 이 값을 두지 않는다. 019가 가입 화면을 만들 때 `lib/next-path.ts`에 값을 더하면 단추가 나타난다(FR-025 "계정 만들기 화면이 아직 없으면 그 단추를 두지 않는다").

## R16. 이번 구현 범위 밖

- US4-AC5·AC6 계정 설정 소셜 칸: `010` 연결·해제 화면을 만들 때 (R14)
- US5 프로필 배치: 프로필 화면은 `014`·`015` 구현 때 만든다. 020은 토큰·배치 상수(`--wide-max-width`)와 아바타 모양(사람 원, 모임 각진 사각형)만 준비한다. US5 AC의 테스트는 그 기능 PR이 쓴다
- US8 주소·뒤로 가기: 규칙(FR-017)은 지금 화면(모집 거르기, 공지 목록 쪽)이 이미 따른다. 새로 만드는 것은 없고, 지금 화면의 e2e가 확인한다. 공유 미리보기는 랜딩(US9-AC6)만 이번에 더한다
- FR-021 견본 파일: 셸·상태 견본만 `(sample)/dev/ui`에 둔다(R8의 곁줄 시험 묶음 포함). `(dev)`는 관리 영역이라 사용자 영역 공급자를 겹쳐 둘 수 없어 묶음을 나눈다(R2). 견본도 문구 파일을 쓴다. 프로필·피드 항목 견본은 그 기능이 생길 때 더한다
- 크루 목록 칸: 크루 스펙이 생길 때

## R17. 테스트 배치

- 원칙 II: AC마다 테스트 하나. 이번 범위의 AC(US1, US2, US3, US4-AC1~AC4, US6, US7, US9)를 e2e와 단위 테스트로 나눈다. 이름에 AC 번호를 적는다
- e2e(Playwright, 백엔드 없이 `page.route`): 셸 폭별 배치(US2), 랜딩·홈 나누기(US9), 화면 모드(FR-026), 관리 셸 불변(US1-AC4, R13), 접근성 검사(US3, US6, 기존 `expectNoSeriousA11yViolations`)
  - `e2e/support/api.ts`의 `signedIn()`이 세션 표시 쿠키도 넣게 고친다. 넣지 않으면 `/`가 랜딩이 된다
  - `screens.spec.ts`의 "로그인하지 않고 `/` → 로그인 화면" 기대는 랜딩으로 바뀐다. 스펙(FR-025)이 먼저 바뀌었으므로 원칙 V 위반이 아니다
- 단위(Vitest): 세션 표시 쿠키 읽기·쓰기, 검사 스크립트(US1-AC1·AC2, SC-007)
- 백엔드: 알림 메뉴 행과 연결 화면은 기존 사용자 메뉴 인수 테스트(`/menus/user` 응답)에 한 줄을 더해 본다
