# Data Model: UI 기반 (ui-foundation)

새 테이블이 없다. DB에는 사용자 메뉴 행 하나만 더하고, 나머지는 브라우저에 두는 값과 화면의 이름 붙은 값이다.

## 1. 사용자 메뉴 행 "알림" (`tb_menu`, 기존 테이블)

마이그레이션 `V<다음 번호>__ui_foundation.sql`. 기존 행은 고치지 않는다(`docs/db.md`). 이미 같은 `screen_key` 행이 있으면 넣지 않는다(V14·V15와 같은 `WHERE NOT EXISTS`).

| 열 | 값 | 근거 |
|---|---|---|
| `parent_id` | NULL (1단계) | FR-006 |
| `name` | 알림 | FR-006 고정 메뉴 |
| `screen_key` | `NOTIFICATIONS` | 연결 화면 (research.md R7) |
| `icon` | `bell` | |
| `sort_order` | 35 (모집 30과 내 파티 40 사이) | FR-006 처음 차례 |
| `enabled` | TRUE | |
| `audience` | `USER` | 사용자 메뉴 |
| `visibility` | `MEMBER` | 로그인한 회원에게만 보인다 (알림은 회원 화면) |

연결 화면 `NOTIFICATIONS`: 이름 "알림", 주소 `/notifications`, 로그인 필요(`ScreenDefinition.user(..., true)`).

## 2. 세션 표시 쿠키 `moa_session` (브라우저)

`/`를 그리는 서버가 랜딩과 홈을 고르는 데만 쓴다(research.md R3). 권한 판단에 쓰지 않는다.

| 속성 | 값 |
|---|---|
| 값 | `member` 또는 `admin` (내 정보의 `role`이 `ADMIN`이면 `admin`) |
| Path | `/` |
| Max-Age | 14일 (리프레시 토큰 수명 기본값) |
| SameSite | `Lax` |
| Secure | https에서만 |
| HttpOnly | 아니다 (프론트가 쓴다) |

상태 바뀜:

```text
(없음) ──로그인·소셜 로그인·가입 마침, 내 정보 읽음──▶ member | admin
member | admin ──재발급 성공, 내 정보 읽음──▶ 같은 값 (Max-Age 다시 14일)
member | admin ──로그아웃·재발급 실패·탈퇴──▶ (없음)
```

## 3. 화면 모드 고른 값 (브라우저 `localStorage`)

| 저장 이름 | 영역 | 값 | 없을 때 |
|---|---|---|---|
| `moa-theme` | 사용자 화면 | `dark`, `light`, `system` | `dark` (FR-026) |
| `theme` | 관리 셸 (지금 그대로) | `dark`, `light`, `system` | `system` |

계정에 저장하지 않는다. 다른 기기는 그 기기의 값이다(spec.md 엣지 케이스).

## 4. 디자인 토큰 (테마 파일)

값은 design-system.md 4절이 정본이다. 여기서는 어디에 두는지만 적는다.

| 자리 | 선택자 | 내용 |
|---|---|---|
| 관리 셸 (지금 그대로) | `:root`, `.dark` | shadcn neutral 값. 새 토큰도 같은 이름으로 두되(클래스가 깨지지 않게) 관리 화면 코드는 쓰지 않는다 |
| 사용자 화면 밝게 | `:root:has([data-ui="moa"])` | 4절 밝게 값 |
| 사용자 화면 어둡게 | `:root.dark:has([data-ui="moa"])` | 4절 어둡게 값 (흑연 단계, 순수 검정 없음) |

새 토큰: `signal`, `signal-foreground`, `signal-strong`, `rail`, `rail-foreground`, `success-strong`(있음), `warning`, `warning-strong`, `info`, `info-strong`, `scrim`, `scrim-foreground`, `discord`, `discord-foreground`, `google`, `google-foreground`, `google-border`. 각각 `globals.css` `@theme inline`에 `--color-<이름>`을 둔다.

## 5. 배치 상수 (`layout-tokens.css`)

값은 design-system.md 6.1절. 새 이름: `--nav-width`, `--nav-width-compact`, `--content-gap`, `--aside-width`, `--feed-max-width`, `--wide-max-width`, `--tabbar-height`, `--landing-column`. `--header-height`는 사용자 범위 안에서만 `3rem`으로 덮는다(research.md R5).

## 6. 곁줄 묶음 (`AsideModule`, 화면 코드의 값)

기능이 곁줄에 꽂는 단위. 저장하지 않는다. 모양은 [contracts/user-shell.md](./contracts/user-shell.md).

| 필드 | 뜻 | 규칙 |
|---|---|---|
| `key` | 고유 이름 | |
| `title` | 묶음 제목 (문구 키로 번역한 글자) | |
| `items` | 짧은 목록 | 최대 5줄 (FR-007) |
| `moreHref` | "더 보기" 주소 | 곁줄에만 있는 정보는 두지 않는다. 이 주소가 같은 내용을 보인다 |
