# Implementation Plan: UI 기반 (ui-foundation)

**Branch**: `docs/020-plan` (설계), `feat/020-ui-foundation` (구현) | **Date**: 2026-12-05 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/020-ui-foundation/spec.md`. 값은 [design-system.md](./design-system.md)가 정본이다

## Summary

사용자 화면(사용자 셸, 랜딩·로그인 같은 공개 화면, 회원의 계정 화면)에 moa 테마(흑연 어둡게 기본, 라임 시그널, 0~2px 각진 모서리, IBM Plex Sans KR·Chakra Petch·IBM Plex Mono, 수·시각은 고정폭)와 새 셸(메뉴 띠, 남은 공간 가운데의 본문 열, 넓을 때 곁줄, 좁을 때 아래 탭 줄과 서랍)을 들인다. 로그인하지 않은 `/`에는 랜딩을, 모든 사용자 화면 아래에는 같은 푸터 줄을 둔다. 관리 셸은 모양·테마·화면 모드가 하나도 바뀌지 않는다(FR-022).

방법은 셋이다.
- 사용자 화면의 레이아웃이 범위 표시 요소(`data-ui="moa"`)를 그리고, 테마 파일은 `:root:has([data-ui="moa"])` 아래에 새 값을 둔다. 떠 있는 층까지 같은 값을 쓴다 (research.md R1)
- 화면 모드 공급자를 셸 영역마다 나눠, 사용자 화면은 기본 어둡게(`moa-theme`), 관리 셸은 지금 그대로(`theme`, 기기 설정)다 (R2)
- 서버가 읽을 수 있는 세션 표시 쿠키(`moa_session`)로 `/`에서 랜딩과 홈을 서버에서 고른다. 로그인한 회원에게 랜딩이 잠깐도 보이지 않는다 (R3)

대부분 프론트 일이다. 백엔드는 "알림" 사용자 메뉴 행과 연결 화면 하나만 더한다 (R7).

## Technical Context

**Language/Version**: TypeScript 5 (Next 16.3, React 19.2), Java 21 (Spring Boot 4.1.2, 메뉴 한 줄)

**Primary Dependencies**
- 프론트: 기존(next-themes 0.4, Tailwind 4, shadcn `ui`, `kit`, next-intl, TanStack Query, lucide-react, sonner). 더하는 의존성은 없다. 글꼴은 `next/font/google`
- 백엔드: 기존. 더하는 의존성은 없다

**Storage**
- DB: 새 테이블 없음. `tb_menu`에 사용자 메뉴 행 하나(알림)를 넣는 마이그레이션 `V<다음 번호>__ui_foundation.sql`. 번호는 PR 직전에 정한다(지금 마지막 V16)
- 브라우저: `localStorage` `moa-theme`(사용자 화면 모드), 쿠키 `moa_session`(화면 고르기 표시). 자세한 것은 [data-model.md](./data-model.md)

**Testing**
- 테스트는 기능 코드를 모두 만든 뒤 PR 직전에 쓴다 (`CLAUDE.md`). tasks.md도 테스트 작업을 맨 끝에 모은다
- 로컬에서는 `npm run check`, `./gradlew build`만 돌린다. e2e와 `dbTest`는 PR CI로 본다
- e2e(Playwright, 백엔드 없이): 셸 폭별 배치, 랜딩·홈 나누기, 화면 모드, 관리 셸 불변(계산된 값 비교, R13), 두 모드 접근성 검사
- 단위(Vitest): 세션 표시 쿠키, 새 검사 스크립트
- 백엔드: 사용자 메뉴 인수 테스트에 알림 행
- 자세한 배치는 research.md R17

**Target Platform**: 웹 (데스크톱·휴대폰 브라우저, 375px부터). `:has()`가 되는 브라우저(Chrome 105, Safari 15.4, Firefox 121 이상)

**Project Type**: 웹 서비스 (모노레포 `backend/`, `frontend/`)

**Performance Goals**
- 글꼴 때문에 글자가 안 보이는 시간 0(`display: swap`), 화면 밀림 점수 0.1 미만 (SC-006)
- 한글 글꼴은 preload하지 않고 쓰이는 조각만 받는다. 관리 화면은 한글 글꼴을 받지 않는다 (R4)

**Constraints**
- 관리 셸 화면의 색·글꼴·모서리·포커스 표시·배치·화면 모드가 그대로다 (FR-022, SC-008)
- 화면 코드에 색 값·한글·글꼴 이름·그라디언트·흐림·큰 그림자·이모지가 없다 (FR-001, FR-016, FR-020)
- 첫 그림부터 고른 화면 모드와 맞는 화면(랜딩 또는 홈)이다. 깜빡임이 없다 (FR-025, FR-026)

**Scale/Scope**
- 사용자 스토리 9개, AC 46개. 이번 구현은 US1·US2·US3·US4(AC1~AC4)·US6·US7·US9(AC 36개). US4-AC5·AC6(계정 설정 소셜 칸)은 010 연결·해제 화면 때, US5(프로필)는 014·015 구현 때, US8은 지금 화면이 이미 따른다 (research.md R16)
- 새 화면 2개(랜딩, 소개), 바뀌는 화면: 사용자 셸 전체, 로그인, 닉네임 정하기, 설정

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| 원칙 | 판정 | 근거 |
|---|---|---|
| I. 스펙이 먼저다 | 통과 | spec.md에 `[NEEDS CLARIFICATION]`이 없다. plan에서 정한 것(범위 표시 방법, 화면 모드 저장 이름, 세션 표시 쿠키, 알림 메뉴 순서 35)은 스펙이 plan으로 넘긴 "방법"이고 동작을 새로 만들지 않는다. 곁줄 묶음이 없으면 곁줄을 그리지 않는 것(R8)은 FR-007 "어떤 묶음을 둘지는 각 기능 스펙"을 따른 결과다 |
| II. AC마다 테스트 하나 | 통과 | 이번 범위 AC 36개마다 테스트를 하나씩 둔다. 이름에 AC 번호를 적는다. US4-AC5·AC6은 010 연결·해제 화면 PR이, US5 AC는 014·015 PR이, US8 AC는 그 화면의 기존 e2e가 맡는다 (R16, R17) |
| III. 키트를 따른다 | 통과 | 토큰 방식(테마 파일의 CSS 변수 → 테마 변수 클래스, 색·문구 검사)은 키트 그대로다. 공용 컴포넌트(`ui`, `kit`)의 기존 종류는 바꾸지 않고 `signal` 단추 종류만 더한다(키트로 옮길 것 주석). 사용자 셸은 키트 `SidebarShell`을 고치지 않고 따로 만든다 (R6) |
| IV. 기존 기능은 제자리에서 고친다 | 통과 | 012 푸터 줄은 `legal-footer.tsx`를 넓힌다. 010 로그인 화면, 007 설정 화면은 그 화면 파일을 고친다. 새 기능 폴더는 없다 |
| V. 테스트를 고쳐서 통과시키지 않는다 | 통과 | `screens.spec.ts`의 "`/` → 로그인 화면" 기대는 스펙(FR-025)이 먼저 바뀐 뒤 그에 맞춰 고친다. e2e `signedIn()`에 세션 표시 쿠키를 넣는 것은 새 로그인 상태를 흉내 내는 것이다 |
| VI. 시크릿을 다루지 않는다 | 통과 | 세션 표시 쿠키는 비밀값이 아니다(`member`/`admin`, 화면 고르기용). 토큰을 담지 않고 권한 판단에 쓰지 않는다. 새 환경 변수가 없다 |

Phase 1 설계 뒤 다시 확인했다. 위반이 없다.

## Project Structure

### Documentation (this feature)

```text
specs/020-ui-foundation/
├── spec.md
├── design-system.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── areas-and-routes.md   # 범위·화면 모드 영역, `/` 나누기, 세션 표시 쿠키
│   └── user-shell.md         # 사용자 셸 조각, 폭별 배치, 영역 이름, 곁줄 묶음
├── checklists/requirements.md
└── tasks.md                  # /speckit-tasks가 만든다
```

함께 고치는 문서:
- `specs/020-ui-foundation/design-system.md`: 4.1절 범위 선택자를 `:root:has([data-ui="moa"])`로, 14절 구현 메모의 "plan에서 정한다" 줄을 이 plan의 결정으로 고친다
- `specs/001-admin-menus/spec.md`: FR-007 사용자 메뉴 표와 US2-AC4 목록에 "알림"(모집과 내 파티 사이)을, FR-008 연결 화면 표에 알림(`/notifications`)을 더했다. 001 담당(haily)에게 알린다. 공지 자리 옮기기는 001 담당이 정한다
- `specs/012-terms-privacy/spec.md`: FR-004에 랜딩과 소개·고객센터·공지사항 링크·저작권 줄을 더했다 (spec.md "다른 스펙에 반영할 곳")

### Source Code (repository root)

```text
backend/
├── src/main/java/com/moa/api/screen/NotificationScreens.java   # 연결 화면 NOTIFICATIONS (/notifications, 로그인 필요) (R7)
├── src/main/resources/db/migration/V<다음 번호>__ui_foundation.sql  # 사용자 메뉴 "알림" 행 (bell, 35, MEMBER)
└── src/test/java/com/moa/api/                                   # 사용자 메뉴 인수 테스트에 알림 행

frontend/
├── messages/ko.json                         # landing, about, shell(메뉴 띠·탭 줄·프로필 줄), settings.themeMode, legal.footer 링크
├── public/brands/{discord,google}.svg       # 제공자 공식 로고 (사람이 받아 넣는다, R14)
├── scripts/check-style.mjs                  # 새. 그라디언트·흐림·큰 그림자·글꼴 이름·코드 이모지 (R12)
├── scripts/check-i18n.mjs                   # 문구 파일 이모지 검사 더함
├── package.json                             # check:style을 check에 더함
├── src/
│   ├── app/
│   │   ├── layout.tsx                       # 글꼴 세 벌 더 받음 (R4). 화면 모드 공급자는 여기서 뺀다
│   │   ├── theme.css                        # :root:has([data-ui="moa"]) 밝게·어둡게 값, 새 토큰 (design-system.md 4절)
│   │   ├── globals.css                      # @theme inline 새 토큰·글꼴·글자 크기, 범위 포커스 규칙 (R11)
│   │   ├── layout-tokens.css                # 새 배치 상수, 범위 안 --header-height (R5)
│   │   ├── not-found.tsx, error.tsx         # 사용자 영역으로 감싼다 (R2)
│   │   ├── (home)/page.tsx                  # 새. `/`: 세션 표시로 랜딩·홈·/admin 고르기 (R3)
│   │   ├── (home)/opengraph-image.png       # 랜딩 대표 그림
│   │   ├── (user)/layout.tsx                # UserFrame으로
│   │   ├── (user)/(signed-in)/page.tsx      # 지운다 (홈은 (home)으로)
│   │   ├── (public)/layout.tsx              # 사용자 영역 + 두 판 틀
│   │   ├── (public)/sign-in/page.tsx        # 6.4절 배치, 소셜 단추 위로
│   │   ├── (legal)/layout.tsx               # 사용자 영역
│   │   ├── (legal)/about/page.tsx           # 새. 소개
│   │   ├── (account)/layout.tsx             # 세션 표시로 영역 고르기 (R2)
│   │   ├── (account)/settings/page.tsx      # 회원이면 화면 모드 칸
│   │   ├── (admin)/layout.tsx               # 관리 영역 (지금 화면 모드 그대로)
│   │   ├── (dev)/layout.tsx                 # 새. 관리 영역 (지금 개발 화면 모양 그대로)
│   │   └── (sample)/dev/ui/                 # 새. 사용자 영역의 셸·상태 견본, 곁줄 시험 묶음 (R16)
│   ├── providers/
│   │   ├── app-providers.tsx                # ThemeProvider·Toaster를 뺀다
│   │   ├── theme-area.tsx                   # 새. 영역별 ThemeProvider + Toaster (+ 범위 표시) (R2)
│   │   └── auth-gate.tsx                    # `/`에서 실패하면 표시 지우고 랜딩으로 (R3)
│   ├── lib/session-hint.ts                  # 새. moa_session 쓰기·지우기·읽기 (R3)
│   ├── components/
│   │   ├── shell/user-shell.tsx             # MoaShell을 그린다
│   │   ├── shell/user-frame.tsx             # 새. SilentAuth + MemberOnly + UserShell
│   │   ├── shell/moa/                       # 새. moa-shell, nav-band, profile-row, body-header, mobile-header, tab-bar, nav-drawer, aside
│   │   ├── shell/use-menu.ts                # 알림 배지
│   │   ├── home/home-page.tsx               # 지금 홈 내용 (옮김)
│   │   ├── landing/landing.tsx              # 새. 랜딩 두 판
│   │   ├── auth/social-buttons.tsx          # 새. 로그인·랜딩 공용 소셜 단추 (R14)
│   │   ├── legal/legal-footer.tsx           # 푸터 줄 링크 넓힘 (R9)
│   │   ├── settings/theme-mode-field.tsx    # 새. 화면 모드 칸 (R10)
│   │   ├── menu/icons.ts                    # bell 아이콘 (없으면)
│   │   └── ui/button.tsx                    # signal 종류 더함 (기존 종류 그대로)
│   └── (로그인·가입 마침, 로그아웃이 있는 곳)  # sign-in, auth/oauth/done, sign-up/nickname, use-sign-out: 세션 표시 쓰기·지우기
├── tests/unit/                              # session-hint, check-style
└── e2e/                                     # ui-shell, landing, theme-mode, admin-unchanged (+ support/api.ts signedIn 쿠키)
```

**Structure Decision**: 사용자 셸은 `components/shell/moa/`에 새로 만들고, 관리 셸(`SidebarShell`, 계정 줄, 톱니 메뉴)은 고치지 않는다. 화면 모드 공급자와 범위 표시는 루트가 아니라 영역 레이아웃이 그린다(R1, R2). `/`는 `(home)` 묶음 하나가 서버에서 랜딩·홈을 고른다(R3).

## 구현 순서 (PR 나누기)

PR 하나가 지나치게 커지지 않게 둘로 나눈다. 첫 PR은 `feat/020-ui-foundation`, 둘째 PR은 첫 PR을 병합한 뒤 dev에서 `feat/020-landing`으로 딴다.

1. **PR 1: 토대와 셸** (US1, US2, US3, US6, US7의 셸 부분)
   - 글꼴, 토큰, 범위 표시, 영역별 화면 모드, 배치 상수, 포커스 규칙, `signal` 단추
   - 사용자 셸(메뉴 띠, 본문 열, 곁줄 자리, 아래 탭 줄, 서랍, 프로필 줄), 푸터 줄, 알림 메뉴(백엔드)
   - 검사 스크립트, 관리 셸 불변 e2e
2. **PR 2: 랜딩과 공개 화면** (US4, US9, FR-026 설정 칸)
   - 세션 표시 쿠키와 `(home)`, 랜딩, 소개, 로그인 화면 두 판, 소셜 단추·로고, 설정의 화면 모드 칸
   - 지금 사용자 화면(모집, 파티, 공지, 고객센터, 내 파티)이 새 셸 폭·토큰에서 깨지는 곳 고치기

PR 1만 들어간 사이에는 사용자 화면이 어둡게 기본·새 셸이지만 `/`는 지금처럼 로그인 화면으로 간다. 동작이 빠지는 것은 없다.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| 화면 모드 공급자를 영역마다 둔다 (지금은 루트에 하나) | 사용자 화면 기본 어둡게, 관리 셸 기본 기기 설정을 서로 덮어쓰지 않게 둔다 (FR-026, FR-022) | 공급자 하나로는 기본값을 둘로 둘 수 없고, next-themes는 겹친 공급자를 무시한다 (R2) |
| 로그인 여부를 알리는 쿠키를 하나 더 둔다 | `/`에서 서버가 랜딩과 홈을 골라야 깜빡임이 없고 검색 엔진이 랜딩을 읽는다 (FR-025, US9-AC2·AC6) | 리프레시 토큰 쿠키는 경로가 `/api/v1/auth`라 화면 요청에 붙지 않고, 경로를 넓히면 토큰 노출이 커진다 (R3) |
| 사용자 셸을 키트 `SidebarShell` 밖에 새로 만든다 | 한 줄 메뉴 띠, 가운데 본문 열, 아래 탭 줄은 shadcn Sidebar 동작과 맞지 않는다 (FR-005, FR-006) | `SidebarShell`에 옵션을 더하면 관리 셸 코드가 함께 바뀐다 (R6) |
