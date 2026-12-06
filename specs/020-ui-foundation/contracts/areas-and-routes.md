# 계약: 영역과 주소

어느 화면이 사용자 화면 범위(moa 테마, 기본 어둡게)이고 어느 화면이 관리 셸(지금 그대로)인지, `/`가 무엇을 그리는지 정한다. 근거는 research.md R1~R3.

## 영역

| 라우트 묶음 | 주소 예 | 영역 | 범위 표시 `data-ui="moa"` | 화면 모드 저장 이름 · 기본값 |
|---|---|---|---|---|
| `(home)` | `/` | 사용자 | 있음 | `moa-theme` · `dark` |
| `(user)` | `/recruit`, `/notices`, `/parties/1`, `/my-party`, `/support` (모두 로그인 필요, 2026-12-06) | 사용자 | 있음 | `moa-theme` · `dark` |
| `(public)` | `/sign-up`, `/sign-in/find`, `/sign-in/link`, `/sign-in/recover`, `/auth/oauth/done` (`/sign-in`은 `/`로 보냄) | 사용자 | 있음 | `moa-theme` · `dark` |
| `(legal)` | `/about`, `/help`, `/cookies`, `/terms`, `/privacy` | 사용자 | 있음 | `moa-theme` · `dark` |
| `(account)`, 세션 표시 `member` 또는 없음 | `/settings`, `/notifications`, `/account/profile` | 사용자 | 있음 | `moa-theme` · `dark` |
| `(account)`, 세션 표시 `admin` | 같은 주소 | 관리 | 없음 | `theme` · `system` |
| `(admin)` | `/admin/...` | 관리 | 없음 | `theme` · `system` |
| `(dev)` | `/dev/components`, `/dev/list`, `/dev/rich-text` | 관리 (지금 그대로) | 없음 | `theme` · `system` |
| `(sample)` | `/dev/ui` (셸·상태 견본) | 사용자 | 있음 | `moa-theme` · `dark` |
| 루트 `not-found`, `error` | 없는 주소 | 사용자 | 있음 | `moa-theme` · `dark` |

규칙:
- 영역마다 `ThemeArea`가 하나다. 한 화면에 둘이 겹치지 않는다(next-themes는 안쪽 공급자를 무시한다). 그래서 견본(`/dev/ui`)은 `(dev)` 안이 아니라 `(sample)` 묶음에 둔다
- 범위 표시는 `ThemeArea area="moa"`가 그린다. 관리 영역은 그리지 않는다
- `(account)`에서 세션 표시가 `admin`인데 내 정보가 회원이면(또는 그 반대) 내 정보를 따르고 세션 표시를 고친다. `AccountShell`이 셸을 고르는 지금 규칙(계정 종류)은 그대로다
- 영역을 건너는 이동(관리자 로그인 마침 → `/admin`, 관리 셸 로그아웃 → `/sign-in`)은 문서 이동이다

## `/` 고르기

| 세션 표시 | 서버가 그리는 것 | 그다음 |
|---|---|---|
| 없음 | 랜딩 (메뉴 띠 없음, 검색 엔진에 올림) | 없음 |
| `member` | 홈 = 사용자 셸 + 홈 내용. 로그인 확인 동안 홈 자리 표시 | 재발급 성공 → 홈. 실패 → 표시 지움, 서버 다시 그림 → 랜딩 |
| `admin` | `/admin`으로 보냄 | 관리 셸 첫 화면 규칙(001 FR-006) |

- 로그인하지 않은 사람이 사용자 셸 주소(`(user)`, `(account)`)를 열면 랜딩 `/?next=<주소>`로 간다. 랜딩 폼으로 로그인하면 그 주소로 돌아온다 (spec FR-025, 2026-12-06. 예전에는 `/sign-in?next=`)
- `/sign-in`(쿼리 포함)은 같은 쿼리로 `/`에 보낸다. 로그인한 회원이 열면 홈이다
- 로그인 없이 여는 주소: `/`(랜딩), `(legal)`, `(public)`의 가입·찾기·연동·복구·소셜 돌아옴

## 메타

| 화면 | 제목 | 검색 엔진 | 미리보기 |
|---|---|---|---|
| 랜딩 (`/`, 표시 없음) | `moa` | 올림 | 설명(`landing.meta.description`), 대표 그림(`(home)/opengraph-image.png`) |
| 홈 (`/`, 표시 있음) | `홈 \| moa` | 올리지 않음 | 없음 |
| 소개 (`/about`) | `소개 \| moa` | 올림 | 설명 |
| 로그인, 계정, 설정 | 지금 그대로 | 올리지 않음 | 없음 |

## 세션 표시 쿠키를 쓰고 지우는 곳

| 때 | 파일 | 하는 일 |
|---|---|---|
| 아이디·비밀번호 로그인 마침 | `components/auth/sign-in-form.tsx` (랜딩) | 첫 화면으로 가기 전에 내 정보 역할로 쓴다 |
| 소셜 로그인 돌아옴 | `(public)/auth/oauth/done/page.tsx` | 같다 |
| 소셜 가입(닉네임) 마침 | `(public)/sign-up/nickname/page.tsx` | 같다 |
| 재발급 성공 + 내 정보 읽음 | `lib/me.ts`의 내 정보 쿼리 성공 | 같은 값으로 다시 쓴다 (수명 늘림, 역할 바뀜 반영) |
| 로그아웃 | `components/shell/use-sign-out.ts` | 지운다 |
| 재발급 실패 | `stores/auth.ts` `signOut`·`expire` | 지운다 |
| 탈퇴 | 탈퇴 마침(`withdraw-dialog.tsx`) | 지운다 (로그아웃과 같은 길이면 따로 두지 않는다) |
