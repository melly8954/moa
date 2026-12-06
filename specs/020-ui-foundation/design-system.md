# moa 디자인 시스템

`spec.md`(020-ui-foundation)의 구체 값이다. 색 코드, 글꼴, 크기, 배치, 컴포넌트 규칙은 이 문서가 정본이다.
적용 범위는 사용자 화면(사용자 셸, 로그인 등 공개 화면, 회원의 계정 화면)이다. 관리 셸 화면은 지금 모양·테마를 그대로 두고 이 문서를 적용하지 않는다(spec FR-022, 2026-11-28).
화면을 만드는 사람과 AI 도구는 이 문서를 처음부터 끝까지 따른다. 이 문서에 없는 값이 필요하면 값을 지어내지 않고 이 문서에 먼저 더한다.

- 단어: MUST는 반드시, MUST NOT은 절대 하지 않음, SHOULD는 이유가 없으면 따름
- 코드 예시는 지금 프론트 구조(Next, Tailwind v4, 테마 변수 클래스, lucide, base-ui 기반 `components/ui`)에 맞춘 것이다
- 맨 아래 "AI 도구에게 주는 규칙"은 팀원이 자기 AI 도구에 그대로 붙여 넣는 요약이다

## 1. 성격

moa는 "게임 대기실의 전광판"이다. 어두운 흑연색 바탕 위에 선으로 나뉜 촘촘한 줄이 있고, 지금 중요한 것 하나만 형광 라임으로 켜진다. 숫자는 각진 표시 글꼴로 크게, 나머지는 단정한 한글 고딕으로 조용하게 둔다.

- 촘촘하다: 한 화면에 많이 보인다. 여백으로 고급스러움을 내지 않는다. 줄 높이 32~40px의 목록이 기본이다
- 선으로 나눈다: 덩어리는 1px 선과 바탕색 단계로 나눈다. 그림자와 둥근 카드로 띄우지 않는다
- 각지다: 모서리는 0~2px이다. 요즘 흔한 동글동글한 화면 대신 단말기 화면처럼 반듯한 칸으로 나눈다. 둥근 것은 사람 아바타와 상태 점뿐이다 (2026-12-05 사용자 결정)
- 고정폭이 말한다: 수, 시각, 태그, 코드처럼 영문·숫자인 값은 고정폭 글꼴로 둔다. 도스창 맛은 여기까지다. 도트(픽셀) 글꼴, `>`·`[ ]` 같은 꾸밈 기호, 깜빡이는 커서는 쓰지 않는다 (2026-12-05 사용자 결정)
- 강조는 하나다: 시그널(라임)은 한 영역에 하나. 나머지는 흑백이다
- 숫자가 말한다: 팔로워, 인원, 티어, 조회수 같은 수는 표시 글꼴로 눈에 띄게 둔다
- 꾸밈이 없다: 그라디언트, 유리 효과, 일러스트, 이모지, 반짝이 아이콘이 없다

## 2. 글꼴

세 벌만 쓴다(MUST). 모두 SIL Open Font License라 상업 서비스에서 무료로 쓰고 함께 내려 줄 수 있다. 셋 다 Google Fonts에 있어 `next/font/google`로 빌드 때 받아 우리 서버가 내려 준다(브라우저가 Google에 따로 요청하지 않는다).

| 토큰 (클래스) | 글꼴 | 굵기 | 쓰는 곳 | 대체 글꼴 |
|---|---|---|---|---|
| `--font-sans` (`font-sans`), `--font-heading` (`font-heading`) | IBM Plex Sans KR | 400, 500, 700 | 본문, 제목, 단추, 입력, 메뉴. 한글이 들어가는 모든 곳 | `"Apple SD Gothic Neo", "Malgun Gothic", "Noto Sans KR", system-ui, sans-serif` |
| `--font-display` (`font-display`, 새 토큰) | Chakra Petch | 600, 700 | 워드마크 `moa`, 프로필 수 줄의 숫자, 티어·점수처럼 크게 보이는 수, 로그인 화면의 큰 영문 표어. 영문·숫자만 | `var(--font-sans)` |
| `--font-mono` (`font-mono`) | IBM Plex Mono | 400, 500 | 영문·숫자 값: 닉네임 태그 `#0421`, 수(안 읽은 수, 좋아요·댓글·조회수, 인원), 숫자만인 시각·날짜(`14:32`, `2026.12.05`), 글자 수 `12/100`, 초대 코드, 문의 번호, 코드 블록. 한글 글자가 없으므로 한글이 섞인 글(`3분 전`)에는 쓰지 않는다 | `ui-monospace, "SF Mono", Menlo, monospace` |

고른 이유:

- IBM Plex Sans KR: Pretendard·Noto Sans KR보다 획 끝이 각지고 공학적인 인상이라 "흔한 한국 서비스 글꼴" 느낌이 덜하다. 한글 자형을 따로 설계한 글꼴이라 15px 촘촘한 본문에서도 또렷하고, 같은 집안의 Plex Mono와 숫자·영문 모양이 맞는다
- Chakra Petch: 모서리를 깎은 사각 글자라 e스포츠 점수판·HUD 느낌을 준다. 흔한 "게임 글꼴"처럼 장식이 과하지 않아 숫자와 짧은 영문에만 쓰면 성격이 산다. 한글 글자가 없으므로 한글 문장에 쓰지 않는다(MUST NOT)
- IBM Plex Mono: 태그·코드처럼 한 글자씩 읽어야 하는 값을 본문과 구별한다. 수와 시각도 고정폭으로 두어 각진 화면에 단말기 느낌을 살짝 더한다(2026-12-05). 글자 폭이 같아 수가 바뀌어도 옆 글자가 흔들리지 않는다

규칙:

- 화면 코드에 글꼴 이름을 적지 않는다(MUST NOT). `font-sans`, `font-heading`, `font-display`, `font-mono` 클래스만 쓴다
- 굵기는 표의 것만 쓴다. Plex Sans KR은 `font-normal`(400), `font-medium`(500), `font-bold`(700). `font-semibold`(600)는 쓰지 않는다(받지 않는 굵기라 브라우저가 흉내 낸다)
- 수(실시간 인원, 안 읽은 수, 좋아요·조회수)는 `font-mono`로 쓴다. 한글 단위가 붙는 줄임 수(`1.2만`)는 `font-sans tabular-nums`다. Chakra Petch는 큰 고정 수(프로필 수 줄, 카드의 인원)에만 쓴다
- IBM Plex Mono는 400·500만 받는다. 고정폭 글자에 `font-bold`를 쓰지 않고 `font-medium`까지 쓴다
- 한글 글꼴은 preload하지 않고 `display: "swap"`으로 기기 글꼴부터 보인다. 영문 표시 글꼴(Chakra Petch)만 preload한다

`app/layout.tsx`에서 세 벌을 더 받는다. 관리 셸이 쓰는 지금의 Geist 두 벌은 그대로 둔다. 옵션은 plan research.md R4에서 Next 문서로 확인했다(`subsets`는 preload 범위만 정하고, IBM Plex Sans KR에는 한글 subset 값이 없어 `preload: false`로 쓰이는 조각만 받는다):

```tsx
import { Chakra_Petch, IBM_Plex_Mono, IBM_Plex_Sans_KR } from "next/font/google"

const plexKr = IBM_Plex_Sans_KR({ variable: "--font-plex-kr", weight: ["400", "500", "700"], display: "swap", preload: false })
const display = Chakra_Petch({ variable: "--font-chakra", weight: ["600", "700"], subsets: ["latin"], display: "swap" })
const mono = IBM_Plex_Mono({ variable: "--font-plex-mono", weight: ["400", "500"], subsets: ["latin"], display: "swap" })
```

사용자 화면 범위(4.1절의 `[data-ui="moa"]`) 안에서만 `--font-sans: var(--font-plex-kr), <대체 글꼴>`, `--font-mono: var(--font-plex-mono), <대체 글꼴>`로 바꾸고, `@theme inline`에 `--font-display: var(--font-chakra), var(--font-sans)`를 더한다. 범위 밖(관리 셸)은 지금처럼 Geist다. `font-family`는 상속될 때 다시 계산되지 않으므로 범위를 붙인 요소에도 `font-sans`를 함께 단다. 대체 글꼴 목록은 `next/font`가 만드는 대체 글꼴 뒤에 위 표의 것을 붙인다.

## 3. 글자 크기

아래 단계만 쓴다(MUST). 기준은 `rem`이라 브라우저 글자 크기를 따라 커진다. 새 단계(`text-meta`, `text-body`, `text-title`, `text-display`)는 `globals.css`의 `@theme`에 더한다.

| 클래스 | 크기/줄 높이 | 굵기 | 쓰는 곳 |
|---|---|---|---|
| `text-xs` | 12/16 | 400·500 | 배지, 보조 설명, 아래 탭 줄 글자. 이보다 작게 쓰지 않는다 |
| `text-meta` | 13/18 | 400 | 시각, 수, 태그, 크루 목록 제목 |
| `text-sm` | 14/20 | 400·500 | 단추, 입력, 메뉴, 표, 곁줄 목록 |
| `text-body` | 15/22 | 400 | 피드 글, 채팅, 자기소개. 기본 읽기 글자 |
| `text-base` | 16/26 | 400 | 긴 글(공지 본문, 약관) |
| `text-title-sm` | 17/24 | 700 | 본문 열 머리 제목, 곁줄 묶음 제목, 창 제목 |
| `text-xl` | 20/28 | 700 | 화면 제목(h1) |
| `text-2xl` | 24/32 | 700 | 프로필 닉네임 |
| `text-display` | 32/36 | 700, `font-display` | 프로필 수, 큰 점수 |
| `text-hero` | 72/72 | 700, `font-display` | 로그인·랜딩 화면 워드마크만 |

- 한글 줄바꿈: 제목·단추·짧은 글은 `break-keep`(낱말 단위), 닉네임·주소·긴 영문은 `wrap-anywhere`(칸 안에서 끊음)를 함께 둔다
- 말줄임: 한 줄은 `truncate`, 여러 줄은 `line-clamp-2`·`line-clamp-3`. 말줄임한 전체 값은 `title` 대신 툴팁이나 펼치기로 준다
- 수: 1만 이상은 한국어 줄임(`Intl.NumberFormat("ko", { notation: "compact" })`, 예 1.2만). 정확한 수는 툴팁과 `aria-label`로 준다. 수 포맷은 `lib/format.ts`에 함수로 더해 쓴다
- 시각: 목록은 상대 시각(`formatRelative`), 마우스를 올리면 절대 시각(`formatDateTime`, 서비스 시간대). `<time dateTime>`으로 감싼다
- 자간은 기본값 그대로 둔다. 한글 제목에 음수 자간(`tracking-tight`)을 넣지 않는다

## 4. 색

### 4.1 토큰 값

`app/theme.css`에 적되, 지금의 `:root`·`.dark` 값은 관리 셸용으로 그대로 두고 사용자 화면 범위 아래에 적는다(spec FR-022):

```css
/* moa 020: 사용자 화면 범위. 관리 셸은 위의 :root·.dark 값 그대로 */
:root:has([data-ui="moa"]) { /* 밝게 값 */ }
:root.dark:has([data-ui="moa"]) { /* 어둡게 값 */ }
```

- 범위 표시는 사용자 화면의 레이아웃이 그리는 `<div data-ui="moa" class="contents">` 요소다. 값은 `:root:has(...)`로 문서 뿌리(`<html>`)에 두므로, `body` 바로 아래로 떠서 그려지는 창·메뉴·토스트도 같은 값을 쓴다. 셸 안쪽 요소에만 값을 두면 떠 있는 층이 관리 셸 값으로 보인다 (plan research.md R1)
- 어느 화면이 범위 안인지는 "관리 셸이 그리는가"로 정한다. `/admin/...`은 밖, 그 밖의 사용자 셸·공개 화면은 안, 계정 화면은 회원이면 안·관리자 계정이면 밖이다. 묶음별 목록은 `contracts/areas-and-routes.md`
- 새 토큰(시그널, 레일 등)은 범위 밖에도 있어야 클래스가 깨지지 않으므로 `:root`에도 같은 값을 두되, 관리 화면 코드는 쓰지 않는다

기본 화면 모드는 어둡게다(spec FR-026, 2026-12-04). 어둡게 값을 먼저 정하고 밝게를 맞춘다. 어둡게는 순수 검정을 쓰지 않는 중립 흑연색이고, 면의 밝기는 다음 차례다(어두운 것부터): `rail`(로그인·랜딩 판) `#0D0D0F` → `sidebar`(메뉴 띠) `#151518` → `background`(본문) `#1A1A1E` → `card` `#202025` → `popover`(떠 있는 층) `#24242A` → `muted` `#26262C` → `accent`(올림) `#2C2C33`. 높이 있는 층일수록 밝아서 그림자 없이 층이 보인다. 글자는 순수 흰색이 아닌 `#ECECEF`로 눈부심을 줄인다.

테마 파일은 색 검사가 보지 않으므로 hex로 적는다. 화면 코드는 `bg-*`, `text-*`, `border-*` 테마 변수 클래스로만 쓴다(MUST).

이름에 "새"가 붙은 줄은 지금 없는 토큰이라 `theme.css`에 값을, `globals.css`의 `@theme inline`에 `--color-<이름>: var(--<이름>)`을 더한다.

중립·면

| 토큰 | 밝게 | 어둡게 | 쓰는 곳 |
|---|---|---|---|
| `background` | `#FFFFFF` | `#1A1A1E` | 본문 열, 화면 바탕 |
| `foreground` | `#17171A` | `#ECECEF` | 기본 글자 |
| `card` / `card-foreground` | `#FFFFFF` / `#17171A` | `#202025` / `#ECECEF` | 곁줄 묶음, 모집 카드, 입력 바탕 |
| `popover` / `popover-foreground` | `#FFFFFF` / `#17171A` | `#24242A` / `#ECECEF` | 메뉴, 팝오버, 창, 토스트 |
| `muted` / `muted-foreground` | `#F0F0F3` / `#5E5E6A` | `#26262C` / `#A1A1AB` | 자리 표시, 흐린 바탕 / 보조 글자 |
| `secondary` / `secondary-foreground` | `#F0F0F3` / `#17171A` | `#26262C` / `#ECECEF` | 보조 단추 |
| `accent` / `accent-foreground` | `#EBEBEF` / `#17171A` | `#2C2C33` / `#ECECEF` | 마우스 올림·눌림 바탕 (강조 색이 아니다) |
| `border` | `#E2E2E8` | `#2E2E35` | 나눔 선, 카드 테두리 (꾸밈 선) |
| `input` | `#8A8A96` | `#6E6E7A` | 입력칸·체크 상자 테두리 (3:1 이상) |
| `rail` (새) / `rail-foreground` (새) | `#E8E8ED` / `#5E5E6A` | `#0D0D0F` / `#A1A1AB` | 로그인·랜딩의 왼쪽 판 |
| `sidebar` / `sidebar-foreground` | `#F4F4F6` / `#17171A` | `#151518` / `#ECECEF` | 메뉴 띠 바탕(프로필 줄 포함) |
| `sidebar-accent` / `sidebar-accent-foreground` | `#E8E8ED` / `#17171A` | `#24242A` / `#ECECEF` | 메뉴 띠 항목에 올림 |
| `sidebar-primary` / `sidebar-primary-foreground` | `#17171A` / `#FFFFFF` | `#ECECEF` / `#17171A` | 메뉴 띠 안 주 단추 |
| `sidebar-border` / `sidebar-ring` | `#E2E2E8` / `#4D6B00` | `#2E2E35` / `#C6F135` | 메뉴 띠 오른쪽 선, 메뉴 띠 포커스 |

주 색·강조

| 토큰 | 밝게 | 어둡게 | 쓰는 곳 |
|---|---|---|---|
| `primary` / `primary-foreground` | `#17171A` / `#FFFFFF` | `#ECECEF` / `#17171A` | 주 단추(잉크). 대부분의 "저장", "만들기" |
| `signal` (새) / `signal-foreground` (새) | `#C6F135` / `#17171A` | `#C6F135` / `#17171A` | 시그널 채움: 영역의 가장 중요한 단추 하나, 안 읽은 수 배지, 라이브 표시 |
| `signal-strong` (새) | `#4D6B00` | `#C6F135` | 시그널을 글자·선으로 쓸 때: 링크, 고른 탭 밑줄, 아래 탭 줄 선택 선, 좋아요 켜짐 |
| `ring` | `#4D6B00` | `#C6F135` | 포커스 표시 |

의미 색 (기본 색은 아이콘·점·테두리, `-strong`은 글자. 의미 색 글자는 늘 `-strong`을 쓴다)

| 토큰 | 밝게 | 어둡게 | 뜻 |
|---|---|---|---|
| `success` / `success-strong` (새) | `#079455` / `#067647` | `#32D583` / `#32D583` | 완료, 연결됨, 모집 중 |
| `warning` (새) / `warning-strong` (새) | `#DC6803` / `#B54708` | `#FDB022` / `#FDB022` | 주의, 곧 마감, 처리 중 |
| `destructive` / `destructive-strong` | `#D92D20` / `#B42318` | `#F97066` / `#FDA29B` | 오류, 되돌릴 수 없는 행동 |
| `info` (새) / `info-strong` (새) | `#2E6FE0` / `#1D5FD1` | `#5BA3FF` / `#5BA3FF` | 안내, 도움말 |

연한 바탕은 `bg-<의미>/10`(밝게)·`bg-<의미>/20`(어둡게) 위에 `text-<의미>-strong`이다. 지금 위험 단추가 쓰는 방식과 같다.

차트

| 토큰 | 밝게 | 어둡게 |
|---|---|---|
| `chart-1` | `#4D6B00` | `#C6F135` |
| `chart-2` | `#2E6FE0` | `#5BA3FF` |
| `chart-3` | `#DC6803` | `#FDB022` |
| `chart-4` | `#079455` | `#32D583` |
| `chart-5` | `#5E5E6A` | `#A1A1AB` |

제공자 단추 (각 제공자 브랜드 지침 값, 2026-11-28 기준)

| 토큰 | 밝게 | 어둡게 | 근거 |
|---|---|---|---|
| `discord` (새) / `discord-foreground` (새) | `#5865F2` / `#FFFFFF` | `#5865F2` / `#FFFFFF` | Discord 브랜드 Blurple, 흰 로고 |
| `google` (새) / `google-foreground` (새) / `google-border` (새) | `#FFFFFF` / `#1F1F1F` / `#747775` | `#131314` / `#E3E3E3` / `#8E918F` | Google Identity 로그인 단추 Light·Dark 테마 |

- 지금 `.dark`의 `--sidebar-primary: oklch(0.488 0.243 264.376)`(보라빛 파랑)은 사용자 화면 범위에서 위 값으로 덮는다. 관리 셸 값은 건드리지 않는다
- `--radius`는 사용자 화면 범위에서만 5절 값(2px)으로 덮는다

### 4.2 대비 (계산값, WCAG 2.x 상대 휘도)

글자는 4.5:1, 큰 글자·아이콘·테두리·포커스는 3:1 이상이어야 한다. 새 짝을 쓰면 이 표에 더한다. 값은 `frontend/scripts/contrast.mjs`로 theme.css에서 다시 잰다(연한 바탕은 의미 색을 바탕에 밝게 10%·어둡게 20% 섞은 값).

| 짝 | 밝게 | 어둡게 |
|---|---|---|
| `foreground` / `background` | 17.89 | 14.71 |
| `muted-foreground` / `background` | 6.39 | 6.78 |
| `muted-foreground` / `muted` | 5.62 | 5.87 |
| `muted-foreground` / `accent` | 5.38 | 5.41 |
| `foreground` / `card` | 17.89 | 13.76 |
| `muted-foreground` / `card` | 6.39 | 6.33 |
| `muted-foreground` / `popover` | 6.39 | 6.03 |
| `sidebar-foreground` / `sidebar` | 16.29 | 15.46 |
| `muted-foreground` / `sidebar` | 5.82 | 7.12 |
| `rail-foreground` / `rail` | 5.23 | 7.58 |
| `primary-foreground` / `primary` | 17.89 | 15.17 |
| `signal-foreground` / `signal` | 13.66 | 13.66 |
| `signal-strong` / `background` | 6.14 | 13.25 |
| `signal-strong` / `sidebar` | 5.59 | 13.91 |
| `signal-strong` / `rail` | 5.03 | 14.83 |
| `ring` / `background` (3:1) | 6.14 | 13.25 |
| `input` / `background` (3:1) | 3.41 | 3.45 |
| `input` / `card` (3:1) | 3.41 | 3.22 |
| `destructive-strong` / `background` | 6.57 | 8.94 |
| `destructive-strong` / `destructive` 연한 바탕 | 5.65 | 6.56 |
| `success-strong` / `background` | 5.69 | 9.07 |
| `success-strong` / 연한 바탕 | 5.02 | 6.05 |
| `warning-strong` / `background` | 5.43 | 9.43 |
| `warning-strong` / 연한 바탕 | 4.84 | 6.16 |
| `info-strong` / `background` | 5.82 | 6.71 |
| `info-strong` / 연한 바탕 | 5.12 | 4.79 |
| `success`·`warning` 아이콘 / `background` (3:1) | 3.91 · 3.49 | 9.07 · 9.43 |
| `discord-foreground` / `discord` | 4.61 | 4.61 |
| `google-foreground` / `google` | 16.48 | 14.47 |
| `google-border` / `google` (3:1) | 4.53 | 5.83 |

`border`(꾸밈 선, 밝게 1.29 · 어둡게 1.29)는 3:1이 아니다. 그래서 입력칸·체크 상자·선택 상자처럼 테두리로 모양을 알아보는 것에는 `border`가 아니라 `input`을 쓴다(MUST).

### 4.3 색 쓰는 규칙

- 시그널 채움(`bg-signal`)은 한 영역(본문 열, 곁줄, 창 하나)에 단추 하나까지다. 나머지 주 행동은 `primary`(잉크)다
- 시그널을 밝게 모드에서 글자로 쓰지 않는다(`#C6F135`는 흰 바탕과 1.31:1). 글자·선은 늘 `signal-strong`이다
- 빨강(`destructive`)은 오류와 지우기·나가기·끊기에만 쓴다. 안 읽은 수, 알림 점, 좋아요에 빨강을 쓰지 않는다(시그널을 쓴다)
- 링크: 본문 안 링크는 `text-signal-strong underline underline-offset-2`. 메뉴·목록처럼 링크인 것이 뻔한 곳은 밑줄 없이 `hover:underline`
- 선택됨: 탭은 `signal-strong` 밑줄 3px, 메뉴 띠 항목은 `font-bold` + 채운 아이콘(바탕색으로 고름을 나타내지 않는다), 아래 탭 줄은 위쪽 2px `bg-signal-strong`
- 투명도 섞기는 테마 변수에만 한다(`bg-signal/15`, `bg-destructive/10`). 팔레트 색에 섞지 않는다

## 5. 간격·모서리·그림자·움직임

### 간격

4px 눈금이다. Tailwind 기본 간격(`1` = 4px)을 그대로 쓰고 아래 값만 쓴다(SHOULD).

| 쓰는 곳 | 값 |
|---|---|
| 아이콘과 글자 사이 | `gap-1.5`(6px) ~ `gap-2`(8px) |
| 목록 줄 안쪽 | `px-3 py-2.5`(메뉴 띠 항목), `px-4 py-3`(피드 항목) |
| 덩어리 사이 | `gap-4`(16px). 화면 안쪽 여백은 `p-(--page-padding)` |
| 곁줄 묶음 사이 | `gap-4` |
| 폼 칸 사이 | `FieldGroup` 기본값 |

### 모서리

각진 화면이다(1장, 2026-12-05). 사용자 화면 범위에서 `--radius`를 `0.125rem`(2px)으로 덮는다. 지금 `globals.css`의 배율이 그대로 따라 바뀌어 `rounded-sm`~`rounded-lg`는 1~2px, `components/ui` 안의 `rounded-xl`·`rounded-2xl`(창, 카드 기본값)도 3~4px 안팎이 된다. 관리 셸은 지금 `0.625rem` 그대로다.

| 클래스 | 값 | 쓰는 곳 |
|---|---|---|
| `rounded-none` | 0 | 피드 항목, 본문 열 머리, 띠, 탭 밑줄, 격자 칸 |
| `rounded-sm` | 약 1px | 수 배지, 상태 배지, 칩 |
| `rounded-lg` | 2px | 단추, 입력칸, 메뉴 항목, 카드, 곁줄 묶음, 피드 안 미디어, 모임(파티·크루) 아바타 |
| `rounded-full` | 원 | 사람 아바타, 상태 점만 |

- 화면 코드는 위 넷만 쓴다. `rounded-md`, `rounded-xl` 이상은 쓰지 않는다(MUST NOT). 창·서랍·메뉴처럼 `components/ui`가 정한 모서리는 그대로 둔다(값이 함께 작아진다)
- 사람은 원, 모임은 각진 사각형이라 모양으로 둘을 구별한다(7장 아바타)

### 그림자

- 카드, 피드 항목, 곁줄 묶음, 단추에는 그림자가 없다(MUST NOT). 테두리와 바탕색 단계로 나눈다
- 그림자는 떠 있는 층(메뉴, 팝오버, 툴팁, 창, 서랍, 토스트)에만 쓰고, 그 컴포넌트(`components/ui`) 안에 이미 있는 것만 쓴다. 화면 코드에서 `shadow-*`를 더하지 않는다
- 어둡게에서는 그림자 대신 `ring-1 ring-foreground/10`(지금 팝오버 방식)으로 층을 나눈다

### 움직임

| 토큰 (새, `layout-tokens.css`) | 값 | 쓰는 곳 |
|---|---|---|
| `--duration-fast` | 120ms | 마우스 올림, 눌림, 토글 |
| `--duration-base` | 180ms | 메뉴·팝오버·툴팁 열기 |
| `--duration-slow` | 240ms | 서랍, 창 |
| `--ease-out` | `cubic-bezier(0.2, 0, 0, 1)` | 나타남 |
| `--ease-in` | `cubic-bezier(0.4, 0, 1, 1)` | 사라짐 |

- 240ms를 넘는 움직임은 쓰지 않는다. 튕김(bounce, spring), 흔들림, 반복 장식 움직임은 쓰지 않는다
- `motion-reduce:` 아래에서는 `transform` 움직임(미끄러짐·커짐)을 끄고 `opacity`만 120ms 이하로 남긴다. `tw-animate-css`의 `slide-in-*`, `zoom-in-*`에는 `motion-reduce:animate-none`이나 같은 효과를 둔다
- 눌림은 지금 단추의 `active:translate-y-px` 하나다. 커지기(`scale`)는 쓰지 않는다

## 6. 배치

### 6.1 폭 기준과 배치 상수

폭 기준은 Tailwind 기본값을 쓴다: `md` 768px, `lg` 1024px, `xl` 1280px. 좁은 화면 기준(767px 이하)은 지금 `use-mobile.ts`(768 미만)와 같다.

`layout-tokens.css`에 더한다. 머리 줄 높이(`--header-height`)는 관리 셸(사이드바 셸 좁은 화면 머리 줄)과 문서 화면 머리 줄이 쓰므로 사용자 화면 범위(`:root:has([data-ui="moa"])`) 안에서만 덮는다. 나머지는 새 이름이다 (research.md R5).

| 상수 | 값 | 지금 값 | 쓰는 곳 |
|---|---|---|---|
| `--nav-width` (새) | `16.25rem` (260px) | - | 메뉴 띠, 1024px 이상(아이콘과 이름) |
| `--nav-width-compact` (새) | `4.5rem` (72px) | - | 메뉴 띠, 768~1023px(아이콘만) |
| `--content-gap` (새) | `1.5rem` (24px) | - | 본문 열과 곁줄 사이 |
| `--aside-width` (새) | `20rem` (320px) | - | 곁줄 |
| `--feed-max-width` (새) | `37.5rem` (600px) | - | 본문 열 최대 폭 (피드·채팅·상세) |
| `--wide-max-width` (새) | `72rem` (1152px) | - | 프로필, 탐색 격자, 목록·표 화면(모집, 공지 목록, 고객센터·문의 목록), 홈, 알림, 내 파티, 설정, 마이페이지. 2026-12-05: 936px이 목록에 좁아 넓혔다. 2026-12-06: 홈·알림·내 파티·설정·마이페이지를 더했고, 이 화면들의 카드·목록·폼은 따로 폭 상한 없이 본문 폭을 채운다 |
| `--header-height` | `3rem` (48px) | 3.5rem | 본문 열 머리 줄, 좁은 화면 머리 줄 |
| `--tabbar-height` (새) | `3.5rem` (56px) | - | 좁은 화면 아래 탭 줄 (기기 아래 안전 여백은 더한다) |
| `--landing-panel` (새) | `32rem` (512px) | - | 랜딩 왼쪽 로그인 판 폭 (6.6, 2026-12-06에 `--landing-column` 18.75rem을 바꿈. 같은 날 26rem(416px)에서 32rem으로 넓힘, 사용자 결정) |
| `--page-padding` | `1rem` | 1rem | 그대로 |

관리 셸은 이 배치를 쓰지 않고 지금 사이드바 한 겹과 그 상수(`--rail-width`, `--panel-width`)를 그대로 쓴다(spec FR-022).

### 6.2 메인 셸 (사용자 셸, 한 줄 메뉴 띠 + 가운데 본문)

2026-12-04에 아이콘 띠와 세부 목록 띠를 나란히 두던 두 겹(레일·패널)을, 아이콘과 이름이 한 줄씩 세로로 쌓이는 메뉴 띠 하나로 바꿨다. 디스코드 맛은 메뉴 띠의 크루 목록(서버 자리)과 모임 아바타 모양에 남긴다.

1280px 이상

```text
┌──────────────────┬───────────────────────────────────────────────────────────────────┐
│ NAV 260px        │            (남은 공간 가운데에 본문 열 + 곁줄을 함께 놓는다)        │
│ bg-sidebar       │      ┌──────────────────────────────┐   ┌──────────────────────┐   │
│ moa          48  │      │ 홈            [추천|팔로잉] 48│   │ [검색 칸]             │   │
│                  │      ├──────────────────────────────┤   ├──────────────────────┤   │
│ ⌂ 홈  (굵게)      │      │ ┌──┐ 닉네임 #0421 · 3분 전  ⋯ │   │ 모집 중 파티          │   │
│ ◎ 탐색           │      │ │av│ 본문 ...                 │   │  ...                 │   │
│ ⚑ 모집           │      │ └──┘ [미디어]                 │   │ 더 보기               │   │
│ ◉ 알림       3   │      │      ○ 12  ♡ 340  ↗          │   └──────────────────────┘   │
│ ✉ 메시지         │      │ ──────────────────────────── │   ┌ 인기 숏폼 ───────────┐   │
│ ⚇ 내 파티        │      │ ...                          │   │ ...                  │   │
│ ▤ 공지           │      │                              │   └──────────────────────┘   │
│                  │      │──────────────────────────────│                              │
│ 크루  ─ 이 칸만 ─ │      │ 소개 · 이용약관 · 개인정보처리방침 │  ← 푸터 줄은 본문 열 맨 아래  │
│ [C] 크루 이름  ● │      │ · 고객센터 · 공지사항 · © moa  │                              │
│ [C] 크루 이름    │      └──────────────────────────────┘                              │
│ [C] ... (스크롤)  │         본문 열 최대 600px      24px     곁줄 320px                 │
│                  │                                                                   │
│ (av) 닉네임  ⚙   │  ← 프로필 줄. 위와 선·바탕 차이 없음                                 │
│      #0421       │                                                                   │
└──────────────────┴───────────────────────────────────────────────────────────────────┘
```

(그림의 기호는 자리 표시다. 실제 화면에는 lucide 아이콘을 쓰고 이모지를 쓰지 않는다)

- 셸 틀: `flex min-h-svh`. 메뉴 띠는 `sticky top-0 h-svh shrink-0`, 나머지는 `flex-1 flex justify-center`이고 그 안에 본문 열과 곁줄을 `gap-(--content-gap)`로 나란히 둔다. 넓어지면 양쪽 여백만 는다(본문 열을 늘리지 않는다)
- 메뉴 띠(`<nav aria-label>` "주 메뉴"): 폭 `w-(--nav-width)`, 바탕 `bg-sidebar`, 오른쪽 `border-r border-sidebar-border`, 안쪽 `px-3 py-2`, `flex flex-col`
  - 위: moa 표지 줄 48px(`font-display` 워드마크, `text-xl`) → 홈 `/`. `shrink-0`
  - 고정 메뉴(`shrink-0`, 스크롤 안 됨): 항목은 링크, 높이 48px, `rounded-lg px-3 gap-4`, 아이콘 24px + `text-base` 이름(고르지 않은 항목은 굵기 400). 올림 `hover:bg-sidebar-accent`. 고름은 `font-bold` + 채운 아이콘(lucide에 채운 꼴이 없으면 `strokeWidth` 2.5)과 `aria-current="page"`. 바탕색으로 고름을 나타내지 않는다
  - 알림 항목: 아이콘 오른쪽 위에 안 읽은 수 배지(`bg-signal text-signal-foreground text-xs`, 99 넘으면 "99+"). 화면 읽기 도구에는 "알림, 안 읽음 3개"
  - 크루 목록(`flex-1 min-h-0 overflow-y-auto`, 스크롤 막대는 올렸을 때만): 위 여백 `mt-4`, 제목 `text-meta font-medium text-muted-foreground px-3 pb-1`("크루"). 줄은 높이 40px, 모임 아바타 32px `rounded-lg` + `text-sm` 이름 + 안 읽음 점(크루 스펙이 정하면). 크루가 없으면 "크루 찾기" 링크 한 줄. 크루 기능 전에는 칸을 두지 않는다
  - 프로필 줄(맨 아래, `shrink-0`): 높이 64px, `rounded-lg px-3 gap-3 hover:bg-sidebar-accent`, 아바타 40px 원 + 두 줄(닉네임 `text-sm font-bold`, 태그 `text-meta text-muted-foreground`) + 오른쪽 설정 톱니 단추. 위에 선(`border-t`)·바탕 차이를 두지 않는다(MUST NOT). 아바타·이름 부분이 `Popover` 단추이고 위쪽으로 작은 프로필 카드를 연다: 폭 16rem(256px), 안쪽 `p-4 gap-4`, 아바타 56px(`size-14`) + 닉네임 `text-base font-bold` + 태그 `font-mono text-meta`, 맨 아래 "프로필 편집" `outline` 단추 폭 가득(`/account/profile`, 마이페이지를 쓸 수 있는 계정만). 카드에는 그 밖의 항목을 두지 않는다. 톱니(`Settings` 20px, `size-10` 아이콘 링크, 이름 "설정 열기")는 카드 단추와 나란히 설정 화면(`/settings`)에 간다. 768~1023px(아바타만)에서는 톱니가 아바타 아래에 놓인다. 비밀번호 변경·로그아웃은 설정 화면 계정 칸(6.10)에 있다 (2026-12-06)
  - 높이가 모자라 크루 칸이 0이 되면 메뉴 띠 전체를 `overflow-y-auto`로 바꿔 한 덩어리로 스크롤한다(spec Edge Cases)
  - 큰 "게시하기" 단추는 두지 않는다
- 본문 열(`<main id="main">`): 바탕 `bg-background`, 폭 `w-full max-w-(--feed-max-width)`, 좌우 `border-x border-border`(1024px 이상), `flex flex-col min-h-svh`
  - 머리 줄 48px, `sticky top-0 z-10 bg-background border-b`. 제목은 화면 h1(`text-title-sm`). 2단계 메뉴가 있으면 머리 줄 아래 줄에 같은 폭으로 나뉜 탭(고른 탭 `signal-strong` 밑줄)
  - 머리 줄은 불투명이다. 흐림(`backdrop-blur`)을 쓰지 않는다
  - 맨 아래 푸터 줄(6.7절). 본문 내용 칸이 `flex-1`이라 짧으면 푸터 줄이 화면 맨 아래에 붙는다
- 곁줄(`<aside aria-label>` "추천", 1280px 이상만): 폭 `w-(--aside-width) shrink-0`, `sticky top-0 h-svh overflow-y-auto py-3 gap-4`
  - 맨 위 검색 칸(검색 기능이 생기면). 그 아래 기능 묶음들. 푸터 줄은 두지 않는다(본문 열 맨 아래에 있다)
  - 묶음: `rounded-lg border bg-card`, 제목 `text-title-sm px-4 pt-3 pb-2`, 줄 `px-4 py-2.5 hover:bg-accent`(최대 5줄), 아래 "더 보기" `text-sm text-signal-strong px-4 py-3`
- 넓은 화면(`--wide-max-width`)을 쓰는 화면(프로필, 탐색, 목록·표 화면)은 본문 열과 곁줄 자리를 합친 폭을 남은 공간 가운데에 두고 곁줄을 두지 않는다

1024~1279px: 곁줄이 없다. 메뉴 띠는 그대로(아이콘과 이름), 본문 열은 남은 공간 가운데.

768~1023px

```text
┌──────┬──────────────────────────────────────────┐
│ NAV  │        ┌──────────────────────────┐       │
│ 72px │        │ 홈       [추천|팔로잉] 48 │       │
│  m   │        │──────────────────────────│       │
│  ⌂   │        │ 본문 열 (가운데, 최대 600) │       │
│  ◎   │        │                          │       │
│  ⚑   │        │                          │       │
│  ◉3  │        │                          │       │
│  ... │        │                          │       │
│ ──── │        │                          │       │
│ [C]  │  ← 크루 아바타만 (이름은 툴팁)     │       │
│ [C]  │        │                          │       │
│ (av) │  ← 프로필 줄은 아바타만            │       │
└──────┴────────┴──────────────────────────┴───────┘
```

- 메뉴 띠 폭 `w-(--nav-width-compact)`, 항목은 48px 정사각 `rounded-lg` 아이콘 단추, 이름은 오른쪽 툴팁과 `aria-label`. 크루 제목 대신 `h-px w-8 bg-border` 구분선. 겹쳐 여는 패널은 없다

767px 이하

```text
┌──────────────────────────────┐
│ (av)   홈              [m] 48│  ← 머리 줄 (sticky, 불투명). 왼쪽 아바타 = 프로필 메뉴
│──────────────────────────────│
│ 본문 열 (가득, 좌우 여백 없음)│
│ ┌──┐ 닉네임 #0421 · 3분 전   │
│ └──┘ 본문 ...                │
│──────────────────────────────│
│ 소개 · 이용약관 · 개인정보…   │  ← 푸터 줄 (본문 맨 아래, 줄바꿈 허용)
│──────────────────────────────│
│ [⌂]  [◎]  [⚑]  [◉3] [⋯]   56│  ← 아래 탭 줄: 고정 메뉴 앞 넷 + 더보기
└──────────────────────────────┘
  더보기 → 왼쪽 서랍: 메뉴 띠 전체(표지, 고정 메뉴, 크루 목록, 프로필 줄)
```

- 아래 탭 줄: `fixed bottom-0 h-(--tabbar-height) pb-[env(safe-area-inset-bottom)] border-t bg-background`, 칸마다 아이콘 24px + `text-xs` 글자, 고름은 `text-foreground` + 위쪽 2px `bg-signal-strong`, 안 고름은 `text-muted-foreground`. `<nav aria-label>` "아래 메뉴" 안의 링크들이다
- 본문 아래 여백은 탭 줄 높이만큼 둔다(마지막 항목과 푸터 줄이 가려지지 않게)
- 서랍은 지금 셸의 Sheet 방식(왼쪽)을 쓴다. 안은 1024px 이상의 메뉴 띠와 같은 구성이고 폭은 `--nav-width`다
- 토스트는 탭 줄 위에 뜬다

### 6.3 프로필 (인스타그램식)

넓은 화면 (폭 `max-w-(--wide-max-width)`, 곁줄 없음)

```text
┌──────────────────────────────────────────────────────────────┐
│ [←] 닉네임                                              48  │ ← 본문 머리 줄
├──────────────────────────────────────────────────────────────┤
│                                                              │
│   ┌────────┐   닉네임 #0421 [자물쇠]  [친구 추가] [팔로우] [⋯]│
│   │ 아바타  │                                                │
│   │ 128px  │   128      2.4만     310                        │
│   │ (원)   │   친구     팔로워    팔로잉                      │
│   └────────┘                                                 │
│               자기소개 3줄까지, 더보기                         │
│               [리그 오브 레전드 · 미드 · 다이아 2] [저녁 9~12시]│ ← 009 공개 항목 (테두리 칩)
│                                                              │
├──────────────────────────────────────────────────────────────┤
│        [▦ 숏폼]          [다른 탭]          [다른 탭]          │ ← 탭: 아이콘 16 + 글자, 고름 = 아래 3px signal-strong
├──────────────────────────────────────────────────────────────┤
│ ┌────────┐┌────────┐┌────────┐                               │
│ │  3:4   ││  3:4   ││  3:4   │   3열, 간격 2px (gap-0.5)      │
│ │▷ 1.2만 ││▷ 980   ││▷ 45    │   조회수: 왼쪽 아래, 흰 글자 + │
│ └────────┘└────────┘└────────┘   아래쪽 어둡게 깔기(검정 40%)  │
└──────────────────────────────────────────────────────────────┘
```

- 머리: `grid grid-cols-[auto_1fr] gap-x-10 px-6 py-8`. 아바타 `size-32 rounded-full`
- 이름 줄: 닉네임 `text-2xl font-bold`, 태그 `font-mono text-meta text-muted-foreground`, 비공개면 lucide `Lock` 16px + 화면 읽기 글자
- 수 줄: 숫자 `font-display text-display`, 이름 `text-meta text-muted-foreground`. 셋 다 링크(볼 수 없으면 링크가 아닌 글자, `014` FR-018)
- 관계 단추: `014` "화면"의 표대로. 주 행동 하나(친구 추가 또는 팔로우)만 `primary`, 나머지 `secondary`. 시그널은 쓰지 않는다(프로필에서 가장 중요한 행동이 사람마다 다르다)
- 009 공개 항목: 테두리 칩(`rounded-sm border px-2 py-0.5 text-meta`)
- 탭: `role="tablist"`, 탭 값은 주소 검색 값(`?tab=shortform`). 고른 탭 `aria-selected="true"`, 아래 3px `bg-signal-strong`(본문 머리 줄 탭과 같은 밑줄), 글자 `text-foreground font-medium`. 안 고른 탭 `text-muted-foreground`
- 격자: `grid grid-cols-3 gap-0.5`, 칸 `aspect-[3/4] overflow-hidden bg-muted`, 모서리 없음. 칸은 링크(세로 뷰어 주소)이고 이름은 "올린 사람의 숏폼, 조회수 N"
- 조회수 깔기: 그림 위 아래쪽 1/3에 `bg-black/40`은 색 검사에 걸리므로 새 토큰 `--scrim: oklch(0 0 0 / 0.6)`(두 모드 같음. 흰 그림 위에서도 흰 글자가 4.5:1을 넘는 진하기)를 더해 `bg-scrim`으로 쓴다. 글자는 `text-scrim-foreground`(`#FFFFFF`)
- 비공개로 볼 수 없으면 탭과 격자 자리에 `Lock` 아이콘 + "비공개 계정입니다" + 한 줄 설명(가운데, `py-16`)

좁은 화면

```text
┌──────────────────────────────┐
│ [←] 닉네임              [⋯] │
├──────────────────────────────┤
│ ┌─────┐   128   2.4만   310 │ ← 아바타 80px + 수 줄 한 줄
│ │ 80  │   친구  팔로워 팔로잉│
│ └─────┘                     │
│ 닉네임 #0421 [자물쇠]         │
│ 자기소개 ...                  │
│ [칩] [칩]                     │
│ [  친구 추가  ][  팔로우   ]  │ ← 폭을 나눠 가득, 높이 40px
├──────────────────────────────┤
│   [▦]        [ ]        [ ]  │ ← 탭은 아이콘만 + aria-label
├──────────────────────────────┤
│ 3열 격자 (gap 2px)            │
└──────────────────────────────┘
```

### 6.4 로그인 폼 (소셜 우선)

로그인 화면(`/sign-in`)은 랜딩으로 합쳤다(2026-12-06, spec FR-025). 로그인 폼은 랜딩 왼쪽 판(6.6)에 있고, 한 컴포넌트(`components/auth/sign-in-form.tsx`)다.

```text
moa 로그인                                (h1은 랜딩의 한 줄 소개)
[안내·실패 문구]                           Alert (탈퇴 기한, 재설정 마침, 소셜 실패, 잠김)
[D]   Discord로 계속하기                   40px, bg-discord
[G]   Google로 계속하기                    40px, bg-google + border
──────── 또는 ────────
아이디   [               ]
비밀번호 [               ]
[           로그인          ]              primary
아이디·비밀번호 찾기
```

- 카드 상자로 감싸지 않는다. 폼 열이 곧 화면이다
- 실패 안내(`OAuthErrorAlert`, 탈퇴 안내 등)는 소셜 단추 위에 `Alert`로 둔다
- `/sign-in`(쿼리 포함)을 열면 같은 쿼리로 `/`에 간다. 찾기·연동·복구(`/sign-in/find`, `/sign-in/link`, `/sign-in/recover`)는 그대로 `(public)` 화면이다

소셜 단추 규칙 (MUST)

- 순서: Discord, Google. 설정된 제공자만 보인다(`010` FR-001). 하나만 있으면 그 하나만, 빈자리 없음
- 모양: 높이 40px(`h-10`), 폭 가득, `rounded-lg`(2px), 로고 20px을 왼쪽 12px 자리에, 글자 `text-sm font-medium` 가운데. 두 단추의 로고 자리·글자 자리가 같다. 제공자 지침이 로고 크기·여백·모서리를 다르게 정하면 지침이 먼저이고, 두 단추를 그 값에 함께 맞춘다(구현할 때 두 지침 원문을 확인한다, research.md R14)
- Discord: `bg-discord text-discord-foreground`, 흰 Discord 로고(Clyde). 올림 `hover:bg-discord/90`
- Google: `bg-google text-google-foreground border border-google-border`, 여러 색 "G" 로고. 밝게·어둡게는 Google의 Light·Dark 단추를 따른다
- 로고는 제공자가 낸 공식 SVG를 `public/brands/discord.svg`, `public/brands/google.svg`로 두고 `<img alt="">`(글자가 이름을 말하므로 꾸밈)로 쓴다. 색을 바꾸거나 다시 그리거나 lucide 아이콘으로 대신하지 않는다. 화면 코드에 SVG의 색 값을 적으면 색 검사에 걸리므로 파일로 둔다
- 글자: "Discord로 계속하기", "Google로 계속하기"(지금 `signIn.continueWith.google`과 같은 꼴). 제공자 이름은 영문 그대로
- 누르면 `aria-busy`와 `disabled`, 로고 자리에 `Spinner`. 제공자 화면으로 넘어가는 동안 다시 눌리지 않는다
- 포커스 표시는 다른 단추와 같은 `ring`이다

### 6.5 계정 설정의 소셜 계정 칸

```text
소셜 계정
┌────────────────────────────────────────────────────────────┐
│ [D]  Discord        ● 연결됨                       [해제]   │
│ [G]  Google           연결 안 됨                    [연결]   │
│      유일한 로그인 수단이라 해제할 수 없어요.                 │ ← 해제할 수 없을 때만
└────────────────────────────────────────────────────────────┘
```

- 줄: `flex items-center gap-3 px-4 py-3`, 줄 사이 `divide-y`, 바깥 `rounded-lg border`
- 로고 20px(로그인 단추와 같은 파일), 제공자 이름 `text-sm font-medium`
- 연결됨: `size-2 rounded-full bg-success` 점 + `text-meta text-success-strong` "연결됨". 연결 안 됨: `text-meta text-muted-foreground` "연결 안 됨"
- 단추: 연결은 `outline`, 해제는 `ghost`(누르면 `ConfirmDialog`로 한 번 묻는다. 되돌릴 수 있으므로 위험 색은 쓰지 않는다)
- 해제할 수 없는 줄은 해제 단추를 그대로 두고, 줄 아래 `text-meta text-muted-foreground`로 이유를 미리 보인다. 눌렀을 때의 안내는 `010` US5-AC6대로다

### 6.6 랜딩 (로그인 전 첫 화면, 두 판)

로그인하지 않은 사람이 보는 유일한 사용자 화면이다(spec FR-025, 2026-12-06). 사용자 셸 밖이고 메뉴 띠가 없다.

1024px 이상 (예: 1440px)

```text
 ←── 45fr ────────────────────────→│←──── 55fr ─────────────────────────→
                                    │ (선 없음. 경계 = 화면 폭의 45%)
              ┌───────────────────┐ ┊ ┌────────────────────────────────┐
              │ moa      (표지)    │ ┊ │ moa                (text-hero) │
              │ 같이 할 사람, (h1) │ ┊ │ 게임 친구를 찾고, 같이 놀고…    │
              │ 지금 모여요        │ ┊ │                                │
              │ [D] Discord로 …   │ ┊ │ 01 파티 모집         (h2)      │
              │ [G] Google로 …    │ ┊ │ 02 크루                        │
              │ ──── 또는 ────     │ ┊ │ 03 피드·숏폼                    │
              │ 아이디 / 비밀번호  │ ┊ │ 04 메시지                       │
              │ [    로그인     ]  │ ┊ │                                │
              │ 아이디·비밀번호 찾기│ ┊ │ 이렇게 시작해요 (STEP 1~3)      │
              │ 처음이세요?        │ ┊ │                                │
              │ [ 계정 만들기   ]  │ ┊ │      (이 판만 따로 스크롤)      │
              │                   │ ┊ │                                │
              │ 소개·이용약관·     │ ┊ │                                │
              │ 개인정보처리방침·© │ ┊ │  ← 푸터 줄은 로그인 판 맨 아래 가운데, 선 없음
              └───────────────────┘ ┊ └────────────────────────────────┘
               최대 32rem(512px)   3rem    글 최대 42rem(672px)
               높이 100svh, 제자리  (48px)  높이 100svh, overflow-y-auto
```

- 틀: 바깥 `flex min-h-svh flex-col`(바탕 하나 `bg-background`), 1024px 이상은 `lg:h-svh lg:overflow-hidden`(창은 스크롤하지 않는다). 위 칸 `lg:grid lg:grid-cols-[minmax(0,45fr)_minmax(0,55fr)] lg:gap-x-12 lg:pl-(--page-padding)`. 두 판 사이 간격은 3rem(48px)이고 간격의 가운데가 화면 폭의 45%다(1440px에서 약 652px). 두 판 사이에 선·바탕 차이를 두지 않는다(MUST NOT) (2026-12-06)
- 로그인 판: 왼쪽 칸의 오른쪽 끝에 붙는다(`lg:justify-self-end`), 폭 `w-full lg:max-w-(--landing-panel)`(32rem, 512px. 칸이 더 좁으면 칸 폭), `lg:h-svh`. 내용은 세로 가운데이고 맨 아래에 푸터 줄(가운데, 선 없음)이 붙는다. 표지(`font-display text-display`), h1(`landing.title`, `text-display`, 좁으면 `text-xl`), 로그인 폼(6.4), "처음이세요?"(`text-title-sm`) + 계정 만들기(`variant="signal"`, 폭 가득, 40px). 시그널 채움 단추는 이 화면에서 계정 만들기 하나다
- 소개 판: 오른쪽 칸 전체가 스크롤 칸이다(`lg:h-svh lg:overflow-y-auto lg:pr-(--page-padding)`, 키보드 스크롤을 위해 `tabIndex={0}`과 포커스 표시). 글은 칸의 왼쪽 끝에 붙고 최대 폭 42rem(672px, `max-w-2xl`), 위아래 여백 `py-16 lg:py-24`. 소개가 길어져도 이 칸만 스크롤하고 로그인 판은 움직이지 않는다(MUST, 2026-12-06)
  - 머리: 워드마크(`text-hero`)와 한 줄 소개(`text-xl`)
  - 기능 소개 줄: 번호(`font-mono text-meta text-muted-foreground`, "01"), 제목 h3(`text-xl`), 설명(`text-base text-muted-foreground`). 줄 사이 `border-t`(판 안의 줄 구분이다. 두 판 사이 선이 아니다)
  - "이렇게 시작해요"(`text-display`)와 세 단계 칸(`STEP 1~3`, `font-mono text-meta text-signal-strong`)
- 푸터 줄(6.7, 랜딩은 공개 링크만): 1024px 이상은 로그인 판 맨 아래 가운데, 1023px 이하는 화면 맨 아래. 선 없음
- 그림·사진·그라디언트·움직임·떠다니는 카드·실제 게시물 미리보기 없음(13장)
- 1023px 이하: 한 열. 로그인 판 → 소개 → 푸터 줄 차례로 쌓이고 창이 스크롤한다(소개 판이 따로 스크롤하지 않는다). 판 사이 선은 없다
- 문구는 문구 파일(`landing.*`)에 두고 해요체·느낌표 없음을 지킨다(9장). 기능 소개는 아직 없는 기능(크루·피드·메시지)도 moa가 무엇을 하는 곳인지로 적는다
- 메타: 제목 "moa", 설명과 대표 그림(`opengraph-image`)을 준다. 검색 엔진에 올린다(10장)
- 로그인한 회원이 열면 서버에서 세션 표시를 보고 홈을 그린다. 랜딩이 잠깐 보였다가 바뀌는 깜빡임이 없어야 한다(MUST)

### 6.7 푸터 줄

랜딩과 회원의 설정 화면에만 둔다(spec FR-024, 2026-12-06). 두 곳의 링크는 똑같다. 사용자 셸의 다른 화면, 로그인 흐름 화면, 문서 화면, 관리 셸에는 없다.

```text
소개   도움말   이용약관   개인정보 처리방침   쿠키
```

- `<footer>` 안의 `<nav aria-label>`, 링크는 `<ul>` 목록. `flex flex-wrap justify-center gap-x-4 gap-y-1 px-4 py-3 text-xs text-muted-foreground`. 가운뎃점을 두지 않는다(좁은 폭에서 줄 머리에 점만 남지 않게)
- "개인정보 처리방침"만 `font-bold text-foreground`(`012` FR-004). 올림·포커스는 밑줄
- 이 다섯 밖의 링크(고객센터, 공지사항 등)와 저작권 줄은 두지 않는다(MUST NOT, 2026-12-06)
- 설정 화면에서는 본문 맨 아래(`mt-12`, 선 없음). 랜딩에서는 로그인 판 맨 아래 가운데(1023px 이하는 화면 맨 아래)에 선 없이 둔다
- 컴포넌트는 `components/legal/legal-footer.tsx` 하나다(새로 만들지 않는다)

### 6.8 설정 화면의 줄

설정 화면은 칸(`SettingsSection`: 제목 h2 `text-title-sm`, 설명 한 줄, 그 아래 `rounded-lg border divide-y` 목록)과 줄(`SettingsRow`)로 짠다(spec FR-026, 2026-12-06). 컴포넌트는 `components/settings/settings-row.tsx`다.

```text
화면
┌──────────────────────────────────────────────────────────────┐
│ 화면 모드                                  [어둡게][밝게][기기 설정] │
│ 누르면 바로 바뀌어요. 이 브라우저에만 저장돼요.                       │
└──────────────────────────────────────────────────────────────┘
알림     브라우저 알림 ........................................ (스위치)
계정     비밀번호 변경 ............................................. >   (줄 전체가 링크)
         디스코드 계정 / 구글 계정 (늘 두 줄) ............... [연결]/[해제]
         로그아웃                                                  (줄 전체가 단추)
고객센터  자주 묻는 질문 / 내 문의 ....................................... >
탈퇴     탈퇴하기 (위험 글자색)                                     (줄 전체가 단추)
                 소개  도움말  이용약관  개인정보 처리방침  쿠키
```

- 옵션 줄(`SettingsRow`): 높이 최소 64px(`min-h-16`), `px-4 py-3`. 왼쪽 이름(`text-sm font-medium`)과 설명(`text-sm text-muted-foreground`), 오른쪽 조작. 칸 사이 `gap-10`
- 이동 줄(`SettingsLinkRow`)과 동작 줄(`SettingsButtonRow`): 오른쪽 단추가 없고 줄 전체가 링크·단추다(올림 `bg-muted`). 이동 줄은 오른쪽에 꺾쇠(`ChevronRight` 16px)만, 동작 줄은 아무것도 두지 않는다. 이름은 제목만이고 설명은 `aria-describedby` (2026-12-06 사용자 결정: 옵션만 오른쪽에 조작을 둔다)
- 좁은 화면: 왼쪽 글이 192px(`basis-48`)보다 좁아지면 오른쪽 조작이 아래 줄로 넘어간다. 375px에서 단추 하나짜리 줄은 오른쪽에 그대로 있고, 화면 모드의 세 단추는 아래 줄로 넘어간다
- 화면 모드: 오른쪽에 `ChoiceButtons` 셋(어둡게 기본, 밝게, 기기 설정). 누르면 바로 적용하고 저장 단추·토스트가 없다. 관리자 계정에는 두지 않는다
- 관리자 계정의 설정 화면(관리 셸)은 알림 칸만 있다

### 6.10 설정의 계정 칸과 탈퇴 칸

비밀번호 변경·로그아웃(프로필 줄 메뉴에서)과 계정 관리 항목·탈퇴(마이페이지 "계정 관리" 탭에서)의 자리다(spec FR-023·FR-026, 2026-12-06).

- 계정 칸(6.8): 비밀번호 변경(이동 줄, 비밀번호가 있는 계정만) → 계정 관리 항목(`components/account-management/items.ts` 순서, 지금은 소셜 계정: "디스코드 계정"·"구글 계정" 두 줄이 서버 설정과 관계없이 늘 보인다. 설명은 연결된 이메일, "연결 안 됨", 꺼진 제공자는 "지금은 연결할 수 없어요." 옵션 줄이라 오른쪽에 "연결"(`default`)·"해제"(`outline`), 꺼진 제공자는 조작 없음) → 로그아웃(동작 줄. 되돌릴 수 있으므로 위험 색을 쓰지 않는다)
- 탈퇴 칸: 설정 맨 아래(고객센터 칸 아래). 강조한다(2026-12-06): 칸 제목 "탈퇴"가 `text-destructive-strong`, 목록 테두리 `border-destructive/50`, 바탕 `bg-destructive/5`, 누르면 `bg-destructive/10`. 동작 줄 하나: 왼쪽 아이콘 `UserX`(20px, 위험 색), "탈퇴하기"(`font-bold text-destructive-strong`), 설명 "탈퇴한 뒤 30일 안에 다시 로그인하면 복구할 수 있지만, 30일이 지나면 계정과 개인정보가 완전히 삭제돼요." 누르면 `018`의 확인 창(지금 비밀번호 + 확인 문구 "탈퇴하겠습니다")
- 로그아웃 줄은 조금만 강조한다(2026-12-06): 아이콘 없이 이름 "로그아웃"만 `text-destructive-strong`(굵기는 보통 `font-medium`). 설명과 바탕은 다른 줄과 같다

### 6.9 설정의 고객센터 칸

메뉴 띠에서 뺀 고객센터의 자리다(spec FR-026, 2026-12-06). 회원의 설정 화면에만 둔다.

- 칸 설명 "이용이 제한된 계정도 고객센터는 쓸 수 있어요." 이동 줄 둘(6.8): 자주 묻는 질문(`/support`), 내 문의(`/support/inquiries`)
- 계정 칸 아래, 탈퇴 칸 위에 둔다(2026-12-06)

## 7. 컴포넌트 규칙

기준 컴포넌트는 `components/ui`(키트 골격)와 `components/kit`이다. 같은 일을 하는 것을 새로 만들지 않는다(MUST NOT). 모자라면 그 컴포넌트에 종류(variant)를 더한다.

### 단추

| 종류 | 모양 | 쓰는 곳 |
|---|---|---|
| `default` | `bg-primary`(잉크) | 대부분의 주 행동: 저장, 만들기, 보내기 |
| `signal` (새 종류) | `bg-signal text-signal-foreground hover:bg-signal/85` | 영역마다 하나: 파티 참가, 올리기 같은 그 화면의 목적 |
| `outline` | 테두리 `border-input` | 보조 행동, 연결 |
| `secondary` | `bg-secondary` | 관계 단추의 두 번째, 거르기 |
| `ghost` | 바탕 없음 | 아이콘 단추, 줄 안 행동, 취소 |
| `destructive` | 연한 빨강 바탕 + `destructive-strong` 글자 | 지우기, 나가기, 끊기 |
| `link` | `text-signal-strong` 밑줄 | 글 안 행동 |

- 크기: 기본 `h-8`(32px). 좁은 화면의 주 행동과 폼 보내기, 소셜 단추는 `lg` 또는 `h-10`(40px). 아이콘 단추는 `icon`(32px), 좁은 화면 머리 줄은 `icon-lg`(36px)

### 고르기 (2026-12-06)

사용자 화면에서 선택지가 정해진 칸은 드롭다운을 쓰지 않는다(MUST NOT, spec FR-027). 선택지를 모두 단추로 늘어놓고 한 번 눌러 고른다.

- 컴포넌트: `components/form/choice-buttons.tsx`의 `ChoiceButtons`. 공통코드 칸은 `CodeSelect`가 이것을 그린다
- 모양: 단추 높이 36px(`h-9`), `px-3 text-sm`, 테두리 `border-input`, 사이 `gap-2`, 넘치면 다음 줄(`flex-wrap`). 고른 단추는 `bg-primary text-primary-foreground`와 `aria-pressed="true"`. 오류는 고르지 않은 단추의 테두리가 `border-destructive`
- 이름: 칸 이름(`FieldLabel`)에 `id="<칸 id>-label"`을 주면 묶음(`role="group"`)이 `aria-labelledby`로 그 이름을 얻는다
- 비울 수 있는 칸은 맨 앞에 빈 값 단추("선택 안 함", "상관없음", "모든 게임")를 둔다. 꼭 골라야 하는 칸은 빈 값 단추가 없다
- 관리 셸의 거르기(`SearchPanel`의 5개 이상 선택 상자)는 그대로다

### 여러 줄 글 상자

- `Textarea`는 `resize-none`이다. 마우스로 크기를 바꾸는 손잡이가 없고, 높이는 글에 맞춰 늘어난다(`field-sizing-content`) (spec FR-027, 2026-12-06)
- 단추 글자는 하는 일이다(9절). 아이콘과 함께면 아이콘은 왼쪽, 16px
- 진행 중: `disabled` + `aria-busy="true"` + 아이콘 자리에 `Spinner`. 글자는 바꾸지 않는다(폭이 흔들리지 않게)
- 한 줄에 단추가 여럿이면 주 행동이 오른쪽 끝(창, 폼 아래 줄), 프로필 관계 단추는 왼쪽부터

### 입력

- `Field` + `FieldLabel` + `Input` + `FieldError`(지금 로그인 화면 방식). 칸 이름은 늘 보인다. 자리 표시 글자(placeholder)는 예시에만 쓰고 이름 대신 쓰지 않는다
- 테두리 `border-input`, 높이 32px(폼은 36px SHOULD), `rounded-lg`, 바탕 `bg-background`(어둡게 `bg-card`)
- 오류: 칸에 `aria-invalid`, 칸 아래 `FieldError`(`text-destructive-strong`, `id`를 `aria-describedby`로 잇는다)
- 선택 칸 이름 끝에 "(선택)". 필수 칸에 별표를 쓰지 않는다
- 글자 수 제한이 있으면 칸 오른쪽 아래 `font-mono text-meta text-muted-foreground` "12/100"

### 피드 항목 (선으로 나뉜 글 줄)

```text
┌──┐ 닉네임 #0421 · 3분 전                          [⋯]
│av│ 본문 text-body, 4줄 넘으면 "더 보기"
└──┘ ┌──────────────────────────────┐
     │ 미디어 rounded-lg border      │ 최대 높이 32rem, 비율 유지
     └──────────────────────────────┘
     [○ 12]   [♡ 340]   [↗]                         ← ghost 아이콘 단추, 18px, 수 font-mono text-meta
```

- `<article aria-labelledby>`, 줄 사이 `border-b`, 안쪽 `px-4 py-3`, `grid grid-cols-[2.5rem_1fr] gap-3`. 카드·그림자·둥근 상자로 감싸지 않는다
- 아바타 40px 원. 닉네임 `text-body font-bold`, 태그 `font-mono text-meta text-muted-foreground`, 시각 `<time>` `text-meta text-muted-foreground`
- 항목 전체를 누르면 상세로 간다면, 제목 링크를 늘린 덮개(`after:absolute after:inset-0`)로 만들고 안의 단추는 그 위(`relative z-10`)에 둔다. `div onClick`으로 만들지 않는다
- 켜짐 상태(좋아요 등)는 `aria-pressed`, 켜지면 아이콘 채움 + `text-signal-strong`
- 무슨 행동이 있는지는 각 기능 스펙이 정한다. 이 모양은 자리만 정한다

### 모집 카드·격자 카드

- `rounded-lg border bg-card p-4`, 그림자 없음. 올림 `hover:border-input`
- 위: 게임 이름(`text-meta text-muted-foreground`) + 상태 배지, 가운데: 제목 `text-title-sm line-clamp-2`, 아래: 인원 `font-display` "3/5" + 빈 포지션 칩 + 방장 아바타 24px
- 카드 전체가 링크(늘린 덮개 방식)

### 메뉴 띠·메뉴 목록

- 6.2절의 메뉴 띠 항목 규칙. 메뉴는 `DropdownMenu`, 오른쪽 누름 메뉴는 `ContextMenu`, 명령 찾기는 `Command`

### 창·서랍·시트

- 확인(되돌릴 수 없는 것): `AlertDialog`(`kit/confirm-dialog`). 제목은 질문 "파티에서 나갈까요?", 설명 한 줄, 단추는 "취소"와 그 행동("나가기", 위험이면 `destructive`)
- 입력이 있는 창: 넓은 화면 `Dialog`(최대 폭 28rem, 폼은 `--form-max-width`), 좁은 화면 `Drawer`(아래에서 올라옴)
- 옆 서랍: `Sheet`(지금 `kit/side-drawer`)
- 창 바깥 어둡게는 컴포넌트 기본값을 쓴다. 흐림을 더하지 않는다

### 토스트·알림

- 토스트(`sonner`): 끝난 일 알림 한 줄("저장했어요"), 4초. 넓은 화면 오른쪽 아래, 좁은 화면 탭 줄 위 가운데. 되돌리기가 있으면 "되돌리기" 단추 하나
- 화면 안 알림(`Alert`): 화면을 떠나도 남아야 하는 안내, 폼 전체 오류. 의미 색 연한 바탕 + 아이콘 + 글자
- 오류를 토스트로만 알리지 않는다. 폼 오류는 칸 아래·폼 위, 불러오기 오류는 그 자리에

### 배지·칩

| 종류 | 모양 |
|---|---|
| 수 배지 (안 읽음) | `min-w-5 h-5 rounded-sm bg-signal text-signal-foreground font-mono text-xs font-medium px-1`. 100 이상은 "99+" |
| 상태 배지 | `rounded-sm px-1.5 py-0.5 text-xs font-medium bg-<의미>/10 text-<의미>-strong` + 앞에 점이나 아이콘. 글자로 상태를 말한다 |
| 칩 (게임·포지션·티어) | `rounded-sm border px-2 py-0.5 text-meta`. 고를 수 있으면 `Toggle`, 고르면 `bg-primary text-primary-foreground` |
| 라이브·새것 | `bg-signal text-signal-foreground text-xs font-bold` 영문 대문자 "LIVE", "NEW"는 쓰지 않고 한글 "진행 중", "새 글"로 쓴다 |

### 아바타

| 크기 | 쓰는 곳 |
|---|---|
| 24px | 카드 안 작은 사람, 겹친 멤버 |
| 32px | 크루 목록 아바타, 곁줄 줄 |
| 40px | 피드 항목, 채팅 |
| 80px / 128px | 프로필 머리 (좁은 / 넓은) |

- 사람은 `rounded-full`(원), 모임(파티·크루)은 `rounded-lg`(각진 사각형)다(MUST). 모양으로 사람과 모임을 구별한다
- 그림은 `avatar-image.tsx`(기본 아바타 키 → `/avatars/<키>.svg`)를 쓴다. `alt`는 닉네임, 옆에 닉네임 글자가 있으면 `alt=""`
- 테두리·빛나는 고리·그라디언트 고리를 두르지 않는다

### 탭

- 본문 머리 줄 탭: 같은 폭, 높이 48px, 고름 `font-bold text-foreground` + 글자 폭만큼 아래 3px `bg-signal-strong`(모서리 없음)
- 프로필 탭(인스타그램식): 6.3절
- 탭 값은 주소에 둔다(10절). `Tabs` 컴포넌트를 쓴다

### 표

관리 화면과 업무 목록은 `kit/data-table`과 `011-list-screen` 규칙 그대로다. 사용자 화면에서는 표보다 목록 줄을 먼저 쓴다(SHOULD).

## 8. 상태

| 상태 | 모양 | 컴포넌트 |
|---|---|---|
| 처음 불러오기 | 내용과 같은 모양·크기의 자리 표시(`Skeleton`, `bg-muted`). 피드는 항목 3개, 격자는 칸 9개, 곁줄 묶음은 줄 3개 | `Skeleton`, `kit/query-state` |
| 다시 불러오기 | 있던 내용 그대로 + 머리 줄 아래 2px 진행 막대 또는 단추 `Spinner` | React Query `placeholderData: keepPreviousData` |
| 다음 묶음 (피드) | 목록 끝에 항목 1개 자리 표시. 끝이면 "끝까지 봤어요" 한 줄 `text-meta text-muted-foreground` | |
| 빈 결과 | 가운데 `py-16`: lucide 아이콘 32px `text-muted-foreground`, 한 줄 설명 `text-sm`, 할 일 단추 하나(있으면) | `Empty` |
| 오류 | 그 자리에: 오류 코드 문구(`errors.*`), "다시 시도" `outline` 단추, 문의 번호 `font-mono text-meta`(`common.traceId`) | `kit/error-view` |
| 화면 전체 오류·없음 | `error.tsx`, `not-found.tsx` 지금 것 | |

- 회전 표시(`Spinner`)만 화면 가운데에 두지 않는다. 단추 안과 300ms 안에 끝나는 짧은 일에만 쓴다
- 빈 결과에 일러스트, 이모지, 큰 장식 그림을 두지 않는다
- 오류 문구는 `role="alert"`(폼 전체 오류, 실패), 완료·진행 안내는 `role="status"`로 읽힌다. 토스트는 `sonner`가 읽힌다

## 9. 문구

모든 글자는 `messages/ko.json`에 키로 둔다(MUST). 화면 읽기 도구 이름(`aria-label`), 툴팁, `alt`, 화면 제목(metadata)도 같다. 키는 기능 이름 묶음 아래(`party.create.submit`), 함께 쓰는 것은 `common.*`.

- 해요체다: "저장했어요", "다시 시도해 주세요". "~습니다", "~함", "~하세요!"를 섞지 않는다
- 느낌표, 이모지, 물결표(~), "앗!", "짠!", "야호" 같은 감탄을 쓰지 않는다(MUST NOT)
- 단추·메뉴·탭·칸 이름은 마침표 없이 짧게(8자 안팎). 단추는 하는 일: "파티 만들기", "참가", "저장", "나가기". "확인"은 정보만 보이는 창의 닫기에만 쓴다
- 확인 창: 제목은 질문("이 숏폼을 지울까요?"), 설명은 결과("지우면 되돌릴 수 없어요."), 단추는 행동("지우기")
- 오류: 무슨 일인지 + 무엇을 하면 되는지 한두 문장. 사용자를 탓하지 않는다("잘못 입력했습니다" 대신 "아이디를 입력해 주세요")
- 빈 결과: 상황 한 문장 + 할 일("아직 파티가 없어요. 첫 파티를 만들어 보세요." 단추 "파티 만들기")
- 숫자와 단위는 붙인다: "3명", "5분 전", "1.2만". 날짜는 `formatDate`·`formatRelative`로만
- 브랜드 이름은 원래 표기: Discord, Google, moa(늘 소문자)
- 용어는 기존 스펙을 따른다: 회원, 닉네임, 태그, 파티, 방장, 숏폼, 팔로우, 친구, 탈퇴, 완전 삭제

## 10. 주소·메타·성능

주소

- 탭, 거르기, 검색어, 쪽은 주소 검색 값이다(`lib/list-search.ts` 방식). 다시 열거나 나누면 같은 화면이다
- 주소가 있는 겹침 화면(세로 뷰어, 상세 패널)은 열면 주소가 바뀌고 뒤로 가기로 닫힌다. 확인 창·메뉴·토스트는 주소를 바꾸지 않는다
- 이동은 `next/link`의 `<Link>`, 동작은 `<button>`. `router.push`는 폼을 보낸 뒤처럼 동작 끝의 이동에만
- 피드는 React Query 캐시로 뒤로 가기 때 다시 불러오지 않고 스크롤 자리를 되살린다
- 로그인이 필요하면 `signInPath(현재 주소)`로 보내고 로그인 뒤 돌아온다(지금 규칙)
- 프로필 주소는 회원 순번을 드러내지 않는다(`014` FR-003)

메타

- 화면마다 `metadata.title`을 준다. 바깥 틀 `"%s | moa"`는 지금 `layout.tsx`에 있다. 제목 글자도 문구 파일에서 온다(`generateMetadata` + `getTranslations`)
- 누구나 볼 수 있고 나눌 만한 화면(공지 상세, 공개·승인 파티, 공개 숏폼, 탐색, 모집)은 `description`과 `openGraph`(제목, 설명, 대표 그림 1200×630 또는 숏폼 썸네일)를 준다
- 로그인해야 보는 화면, 계정·설정·마이페이지, 로그인·가입 화면은 `robots: { index: false }`
- `<html lang>`은 지금처럼 언어 설정에서 온다

성능

- 글꼴은 2절대로 쓰는 굵기만 받는다. 새 굵기·새 글꼴을 더하지 않는다
- 그림은 `next/image`. `sizes`를 실제 보이는 폭으로 준다(격자 칸 `"(max-width: 767px) 33vw, 312px"`, 피드 미디어 `"(max-width: 767px) 100vw, 568px"`, 아바타는 그 px). 첫 화면의 큰 그림 하나만 `priority`, 나머지는 기본 지연 받기
- 그림·영상 자리는 비율(`aspect-*`)이나 크기로 미리 잡는다. 자리 표시도 같은 비율이다
- 목록은 커서 무한 스크롤(피드 목록, 원칙 문서 "목록")이고, 화면 밖으로 많이 내려가면 지난 항목을 가상화할지는 그 기능 plan에서 정한다
- 실시간 갱신(파티 채팅 등)은 바뀐 항목만 다시 그린다

## 11. 아이콘

- lucide(`lucide-react`)만 쓴다(MUST). 메뉴 아이콘은 `components/menu/icons.ts` 목록에서 고르고, 없으면 거기에 더한다
- 크기: 줄 안·단추 16px, 피드 행동 18px, 메뉴 띠 24px, 아래 탭 줄 24px, 빈 결과 32px. `strokeWidth`는 기본(2)을 쓰고 메뉴 띠·탭 줄처럼 큰 곳만 1.75(고른 메뉴 띠 항목은 2.5)
- 색은 글자를 따른다(`currentColor`). 아이콘에만 다른 색을 칠하지 않는다(의미 색 아이콘은 예외)
- 아이콘만 있는 단추는 `aria-label`(문구 파일) + `Tooltip`. 글자 옆 아이콘은 `aria-hidden`(lucide 기본)
- 쓰지 않는 아이콘: `Sparkles`, `Wand`·`WandSparkles`, `Bot`, `Stars`, `BrainCircuit`, `Rocket`(꾸밈용), `PartyPopper`. 기능이 실제로 그 뜻일 때만 예외로 리뷰에서 묻는다
- 브랜드 로고(Discord, Google 등)는 lucide에 없고 그려 넣지도 않는다. 6.4절대로 공식 파일을 쓴다

## 12. 접근성

- 영역: 메뉴 띠·아래 탭 줄·푸터 줄 `<nav aria-label>`(이름은 "주 메뉴", "아래 메뉴", "사이트 정보"로 다르게), 본문 `<main id="main">`, 곁줄 `<aside aria-label>`, 머리 줄 `<header>`, 푸터 `<footer>`
- 화면마다 `<h1>` 하나(본문 열 머리 줄 제목). 그 아래 제목 순서를 건너뛰지 않는다. 곁줄 묶음 제목은 `<h2>`
- 첫 Tab에 "본문으로 건너뛰기"(`sr-only focus:not-sr-only`, `#main`으로)
- 포커스: 사용자 화면에서는 `focus-visible:ring-3 ring-ring/50`(지금 단추 방식)보다 또렷하게 `focus-visible:ring-2 ring-ring ring-offset-2 ring-offset-background`를 기준으로 한다(관리 셸은 지금 그대로). `outline-none`만 두고 대체 표시를 빼지 않는다(MUST NOT)
- 키보드: 모든 행동은 Tab·Enter·Space·Esc로 된다. 메뉴·탭·라디오 같은 묶음 안은 방향키(`components/ui`가 해 준다). 세로 뷰어의 키는 `015` "세로 뷰어"대로
- ARIA는 HTML로 안 될 때만: 토글 `aria-pressed`, 펼침 `aria-expanded`, 선택된 메뉴 `aria-current="page"`, 진행 중 `aria-busy`. `div role="button"`을 만들지 않는다
- 색만으로 뜻을 말하지 않는다: 상태 배지에 글자, 연결됨에 글자, 오류 칸에 글자
- 누르는 자리: 24×24px 이상. 작은 아이콘(16px)도 단추 자리는 32px. 좁은 화면 주 행동은 40px 이상
- 확대 200%, 폭 320px에서 가로 스크롤·잘림이 없다
- 움직임 줄이기: 5절
- 숏폼·영상: 소리 처음 꺼짐(`015`), 멈춤·이어짐을 키보드로. 설명 글은 영상 위 글자이면서 화면 읽기 도구가 읽는다
- 자동 접근성 검사: e2e에서 `@axe-core/playwright`로 주요 화면을 두 모드로 돌린다(심각·치명 0건)

## 13. AI 느낌 금지 목록

AI가 만든 듯한 흔한 화면을 만드는 것들이다. 아래는 하지 않는다(MUST NOT). 기계로 찾을 수 있는 것(표시 ◆)은 프론트 검사가 막는다(spec FR-020).

- ◆ 그라디언트: `bg-gradient-*`, `bg-linear-*`, `bg-radial-*`, `bg-conic-*`, `from-*`/`via-*`/`to-*`, 글자 그라디언트(`bg-clip-text text-transparent`)
- ◆ 유리 효과: `backdrop-blur-*`, `backdrop-*`, 반투명 흰 판 위 흐림
- ◆ 큰 흐린 그림자: 화면 코드의 `shadow-md` 이상, `shadow-[...]`, 색 그림자, 빛 번짐(glow). 떠 있는 층의 그림자는 `components/ui` 안에만 있다
- ◆ 이모지: 문구 파일과 화면 코드의 이모지(제목·단추·빈 결과·토스트 어디든)
- ◆ 정해진 세 벌 밖의 글꼴 이름(`Inter`, `Pretendard`, `Geist`, `Poppins` 등)
- 보라·파랑 위주의 색, 보라→분홍·파랑→보라 섞임. moa의 강조는 라임 하나다
- ◆ 화면 코드의 `rounded-md`, `rounded-xl` 이상(5장 모서리 표 밖). 동글동글한 알약 단추·둥근 카드
- 둥근 카드에 흐린 그림자를 두고 넉넉한 여백으로 띄운 "카드 더미" 화면
- 도스창 흉내를 넘는 꾸밈: 도트(픽셀) 글꼴, `>`·`[ ]`·`_` 꾸밈 기호, 깜빡이는 커서, 주사선(스캔라인) 무늬 (2026-12-05)
- 반짝이(`Sparkles`) 같은 마법 아이콘, 로봇 아이콘, 꾸밈용 3D 그림·일러스트, 흐릿한 빛 덩어리 배경
- 가운데 큰 제목 + 작은 설명 + 단추 둘의 "랜딩 페이지 히어로"를 앱 화면에 두는 것
- 모든 덩어리를 같은 카드 틀로 찍어 낸 화면(목록은 줄, 덩어리는 선으로 나눈다)
- 숫자·아이콘·제목을 3개씩 나란히 둔 "기능 소개 칸"
- 장식 움직임: 떠다니기, 반짝임, 계속 도는 테두리, 튕기며 나타나기, 글자 한 자씩 나타나기
- "~해 보세요!", "멋진", "강력한", "손쉽게" 같은 광고 말투, 느낌표
- 회색 위 회색(대비 모자람)으로 "세련돼 보이게" 하는 흐린 글자
- 의미 없는 배지("NEW", "BETA", "AI")와 영문 대문자 눈썹 제목

## 14. 구현 메모 (plan에서 할 것)

토큰 방식(테마 파일 한 개)은 그대로이고, 값과 토큰을 더한다. 새로 필요한 것은 사용자 화면 범위 하나다(spec FR-022). 관리 셸 화면은 아무것도 바뀌지 않아야 하고, 바뀌지 않았는지는 변경 전후 관리 화면 비교(spec SC-008)로 본다. 이 절은 무엇을 바꾸는지만 적는다.

- `app/theme.css`: 지금 `:root`·`.dark`는 관리 셸용으로 그대로 두고, 4.1절의 사용자 화면 범위 선택자 아래에 4절 값을 적는다. 새 토큰(`signal`, `signal-foreground`, `signal-strong`, `rail`, `rail-foreground`, `success-strong`, `warning`, `warning-strong`, `info`, `info-strong`, `scrim`, `scrim-foreground`, `discord`, `discord-foreground`, `google`, `google-foreground`, `google-border`)을 더한다. 파일 머리 주석에 "관리 셸은 shadcn/ui neutral 기본값, 사용자 화면은 moa 테마(020)"를 적는다
- 범위 표시를 붙이는 곳: 사용자 영역의 `ThemeArea`(`providers/theme-area.tsx`)가 표시 요소를 그린다. 값은 `:root:has(...)`로 문서 뿌리에 둔다(4.1절, research.md R1)
- `app/globals.css` `@theme inline`: 새 색 토큰의 `--color-*`, `--font-display`, `--font-mono`를 새 변수로, 글자 크기 `--text-meta`·`--text-body`·`--text-title-sm`·`--text-display`·`--text-hero`(각 `--line-height`와 함께)
- `app/layout-tokens.css`: 6.1절 배치 상수(관리 셸이 쓰는 이름은 범위 안에서만 덮는다), 5절 움직임 토큰
- `app/layout.tsx`: 2절 글꼴 세 벌을 더 받는다. Geist는 관리 셸용으로 남긴다. 한글 글꼴은 관리 화면에서도 내려받지 않게(preload 없음, 범위 안에서만 쓰임) 한다
- `components/ui/button.tsx`: `signal` 종류를 더한다(관리 화면은 쓰지 않으므로 관리 셸에 영향이 없다). 키트로 옮길 것으로 주석을 단다(지금 moa 주석 방식). 기존 종류의 클래스는 바꾸지 않는다
- 화면 모드: `ThemeProvider`를 루트에서 빼고 영역마다 둔다. 사용자 화면은 저장 이름 `moa-theme`·기본 어둡게, 관리 셸은 지금 이름 `theme`·기기 설정 그대로다(research.md R2). 설정 화면의 화면 모드 칸(6.8절)을 더하고, 사용자 셸에서는 `theme-menu.tsx`를 쓰지 않는다
- 사용자 셸: `components/shell/user-shell.tsx`가 지금 `SidebarShell`을 쓴다. 메뉴 띠·곁줄·아래 탭 줄을 가진 사용자 셸을 따로 만들고 관리 셸은 `SidebarShell`을 그대로 쓴다. 사용자 셸은 계정 줄(`account-bar.tsx`) 대신 프로필 줄을 쓰고, 관리 셸의 계정 줄은 그대로다
- 랜딩: `/`는 `(home)` 묶음의 서버 페이지가 세션 표시 쿠키 `moa_session`으로 랜딩·홈·`/admin`을 고른다. 홈 내용은 `(user)/(signed-in)/page.tsx`에서 옮긴다(research.md R3)
- `(public)/layout.tsx`, 로그인 화면: 6.4절 배치. 카드 걷어 내기, 소셜 단추를 폼 위로, Discord 단추 추가(동작은 `010`)
- 포커스 표시: 지금 `components/ui`의 `focus-visible:ring-3 ring-ring/50`은 반투명이라 밝게에서 3:1에 모자랄 수 있다. 컴포넌트 클래스는 고치지 않고, `globals.css`에 범위 규칙 `:root:has([data-ui="moa"]) :focus-visible { outline: 2px solid var(--ring); outline-offset: 2px }`를 둔다(research.md R11)
- 검사(`scripts/`): `check-colors.mjs`에 13절 ◆ 항목을 더하거나 `check-style.mjs`를 새로 둔다. `components/ui`는 그림자 검사에서 뺀다. 관리 화면 코드(`app/(admin)`, 관리 전용 컴포넌트)는 지금 모양을 두므로 빼도 된다. `check-i18n.mjs`에 이모지 검사(`\p{Extended_Pictographic}`)를 더한다
- `public/brands/`: 제공자 공식 로고 파일
- 견본 파일(spec FR-021): 셸·상태 견본을 `(sample)/dev/ui`에 둔다. 프로필·피드 항목 견본은 그 기능이 생길 때 더한다(research.md R16)

## 15. AI 도구에게 주는 규칙

아래를 팀원의 AI 도구(시스템 지시, 규칙 파일)에 그대로 넣는다. 이 문서와 다르면 이 문서가 맞고, 이 절을 고친다.

```text
너는 moa 프론트의 사용자 화면을 만든다. specs/020-ui-foundation/design-system.md가 정본이다. 값을 지어내지 마라.
관리 화면(app/(admin), 관리 셸)은 이 규칙 밖이다. 관리 화면의 모양·테마·공용 컴포넌트의 기존 종류를 바꾸지 마라.

색
- 기본은 어둡게다. 어둡게 화면부터 보고 만들고, 밝게에서도 확인한다. 순수 검정(#000)·순수 흰 글자를 쓰지 마라(토큰이 정한다).
- 색은 테마 변수 클래스로만 쓴다: bg-background, text-foreground, bg-card, text-muted-foreground, border-border,
  border-input, bg-primary, bg-signal, text-signal-strong, bg-rail, bg-sidebar, text-destructive-strong,
  bg-success/10 + text-success-strong 등. 팔레트 색(red-500, zinc-100), bg-white/black, hex, rgb()를 쓰지 마라.
- 시그널(bg-signal, 라임)은 한 영역에 단추 하나와 안 읽은 수·선택 표시에만. 주 행동은 bg-primary(잉크).
- 의미 색 글자는 늘 -strong. 빨강은 오류와 지우기·나가기에만. 안 읽은 수·좋아요는 시그널.
- 입력칸·체크 상자 테두리는 border-input. border-border는 꾸밈 선만.

글꼴·글자
- font-sans(IBM Plex Sans KR), font-display(Chakra Petch, 영문·숫자만), font-mono(IBM Plex Mono)만. 글꼴 이름을 코드에 쓰지 마라.
- 굵기는 font-normal, font-medium, font-bold만. font-semibold 금지.
- 크기는 text-xs, text-meta, text-sm, text-body, text-base, text-title-sm, text-xl, text-2xl, text-display만.
  12px보다 작게 쓰지 마라. 피드 글은 text-body.
- 한글 제목·단추는 break-keep, 닉네임·주소는 wrap-anywhere. 수·숫자 시각·태그·코드는 font-mono(font-bold 금지, font-medium까지).
  큰 수는 1.2만 꼴(font-sans tabular-nums).

모양
- 각진 화면이다. 모서리는 rounded-none, rounded-sm(배지·칩), rounded-lg(단추·입력·카드·메뉴 항목·모임 아바타), rounded-full(사람 아바타·상태 점)만.
  rounded-md, rounded-xl 이상 금지. 알약 모양 단추 금지. 피드 항목·탭 밑줄은 모서리 없음.
- 도트 글꼴, >·[ ]·_ 같은 꾸밈 기호, 깜빡이는 커서 금지.
- 그림자 금지(카드, 피드, 단추). 떠 있는 층은 components/ui의 것을 그대로 쓴다. shadow-* 를 화면 코드에 쓰지 마라.
- 그라디언트, backdrop-blur, glow, 이모지, Sparkles·Wand·Bot 아이콘, 일러스트, 장식 움직임 금지.
- 덩어리는 1px 선(border-b, divide-y)과 바탕 단계(rail < sidebar < background < card < popover)로 나눈다.

배치
- 사용자 화면은 사용자 셸 안: 메뉴 띠 260px(bg-sidebar) | 남은 공간 가운데에 본문 열(max-w-(--feed-max-width)) + 곁줄 320px.
  본문 열을 넓혀 여백을 채우지 마라. 1280 이상 셋, 1024~1279 곁줄 없음, 768~1023 메뉴 띠 아이콘만 72px, 767 이하 머리 줄+아래 탭 줄+서랍.
- 메뉴 띠: 표지 → 고정 메뉴(스크롤 안 됨) → 크루 목록(이 칸만 스크롤) → 프로필 줄(위에 선 금지). 2단계 메뉴는 본문 머리 줄 탭.
- 푸터 줄은 본문 열 맨 아래(곁줄에 두지 마라). 랜딩·로그인·문서 화면도 같은 컴포넌트.
- 프로필·탐색 격자와 목록·표 화면(모집, 공지 목록, 고객센터)은 max-w-(--wide-max-width), 곁줄 없음. 글 읽는 화면(공지 본문, 문의 상세)은 본문 열 폭. 격자는 grid-cols-3 gap-0.5, 칸 aspect-[3/4].
- 본문 열 머리 줄: h-(--header-height) sticky top-0 bg-background border-b, 제목이 h1. 흐림 금지.
- 피드 항목: article, border-b, px-4 py-3, 아바타 40px 원, 카드로 감싸지 마라.
- 가로 스크롤 금지. 크기는 배치 상수(--page-padding 등)를 쓴다.

컴포넌트
- components/ui, components/kit에 있는 것을 쓴다. 같은 것을 새로 만들지 마라.
- 단추 종류: default, signal, outline, secondary, ghost, destructive, link. 진행 중은 disabled + aria-busy + Spinner.
- 폼: zod 스키마 → react-hook-form → Field/FieldLabel/Input/FieldError. 이름은 늘 보이게, 선택 칸은 "(선택)",
  오류는 칸 아래 aria-describedby로, 오류에도 값을 지우지 마라. 떠날 때 저장 안 한 변경은 use-unsaved-changes.
- 확인 창: kit/confirm-dialog. 제목은 질문, 단추는 그 행동("나가기"). "확인" 단추 금지.
- 상태: 처음 불러오기 = 같은 모양 Skeleton, 다시 불러오기 = 있던 내용 유지, 빈 결과 = 아이콘+한 줄+단추 하나(그림·이모지 금지),
  오류 = errors.<코드> 문구 + 다시 시도 + 문의 번호(kit/error-view). 가운데 Spinner만 두지 마라.
- 소셜 단추: Discord 다음 Google, h-10 폭 가득, 로고 20px 왼쪽 같은 자리, bg-discord / bg-google + border-google-border,
  로고는 public/brands/의 공식 파일을 그대로. 제공자 이름은 영문.

접근성
- nav(메뉴 띠·탭 줄·푸터, 이름 다르게), main#main, aside, header, footer. 화면마다 h1 하나. 첫 Tab에 "본문으로 건너뛰기".
- 이동은 Link, 동작은 button. div onClick, div role="button" 금지.
- 포커스 표시를 지우지 마라. 아이콘만 있는 단추는 aria-label + Tooltip.
- 토글 aria-pressed, 펼침 aria-expanded, 현재 메뉴 aria-current="page". 색만으로 상태를 말하지 마라.
- 누르는 자리 24px 이상, 좁은 화면 주 행동 40px. motion-reduce에서 미끄러짐·커짐을 꺼라. 240ms 넘는 움직임 금지.

문구·주소·메타
- 화면에 한글을 쓰지 마라. 모든 글자(aria-label, alt, 툴팁, 제목 포함)는 messages/ko.json 키 + t("키").
- 해요체, 짧게, 느낌표·이모지·물결표 금지. 단추는 하는 일. 브랜드는 Discord, Google, moa.
- 탭·거르기·검색어·쪽은 주소 검색 값. 주소가 있는 겹침 화면은 뒤로 가기로 닫힌다.
- 화면마다 metadata title. 공개 화면은 description·openGraph, 로그인해야 보는 화면은 robots index false.
- 그림은 next/image + 실제 폭 sizes + 비율 자리. 첫 큰 그림만 priority.

끝나면 npm run check를 통과해야 한다(포맷, lint, 타입, 색 검사, 문구 검사, 단위 테스트).
```
