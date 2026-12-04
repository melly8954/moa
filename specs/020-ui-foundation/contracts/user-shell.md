# 계약: 사용자 셸

사용자 셸 조각이 무엇을 받고 어떻게 보이는지 정한다. 모양(색·크기·와이어프레임)은 design-system.md 6.2절이 정본이다. 근거는 research.md R6~R8.

## 틀

```tsx
<UserShell>          // components/shell/user-shell.tsx. 메뉴 데이터를 읽어 MoaShell에 넘긴다
  {children}         // 각 화면. h1은 화면이 둔다
</UserShell>

<MoaShell
  menu={MenuItem[]}            // useUserMenu() 그대로 (서버 /menus/user). 1단계 = 고정 메뉴, children = 본문 머리 줄 탭
  aside={AsideModule[]}        // 비면 곁줄을 그리지 않는다
  footer={<LegalFooter />}     // 본문 열 맨 아래
>
```

## 폭별 배치

| 폭 | 메뉴 띠 | 본문 열 | 곁줄 | 머리 줄 · 탭 줄 |
|---|---|---|---|---|
| 1280px 이상 (`xl`) | `--nav-width`, 아이콘과 이름 | 최대 `--feed-max-width`, 남은 공간 가운데 | `--aside-width` (묶음 있을 때) | 본문 머리 줄 |
| 1024~1279px (`lg`) | `--nav-width`, 아이콘과 이름 | 같다 | 없음 | 본문 머리 줄 |
| 768~1023px (`md`) | `--nav-width-compact`, 아이콘만 | 같다 | 없음 | 본문 머리 줄 |
| 767px 이하 | 없음 | 폭 가득 | 없음 | 위 머리 줄 + 아래 탭 줄(`--tabbar-height` + 안전 여백) + 서랍 |

- 보이고 숨기는 것은 CSS 폭 기준 클래스로만 정한다. 서버 그림과 첫 클라이언트 그림이 같다
- 본문 열(곁줄이 있으면 곁줄까지)은 메뉴 띠를 뺀 남은 공간에서 `mx-auto`로 가운데다. 넓어져도 폭은 그대로다
- 넓은 화면을 쓰는 화면(프로필, 탐색 격자, 모집 카드 격자)은 본문 열 대신 `--wide-max-width`를 쓰고 곁줄이 없다. 화면이 `MoaShell`에 `wide` 표시를 넘긴다

## 영역 이름 (화면 읽기 도구)

| 요소 | 이름 (문구 키) |
|---|---|
| 메뉴 띠 `<nav>` | `shell.nav` "메뉴" |
| 본문 `<main id="main">` | 화면 h1 |
| 곁줄 `<aside>` | `shell.aside` "추천" |
| 아래 탭 줄 `<nav>` | `shell.tabbar` "빠른 메뉴" |
| 푸터 줄 `<footer><nav>` | `legal.footer` "사이트 정보" |
| 첫 포커스 링크 | `shell.skipToMain` "본문으로 건너뛰기" → `#main` |

## 메뉴 띠

위에서부터 차례로 둔다.

1. 표지 `moa`(`font-display`): `/`로 간다
2. 고정 메뉴: 1단계 메뉴마다 한 줄(아이콘 + 이름). 지금 화면이면 `aria-current="page"`, 굵은 글자, 채운 아이콘
   - 배지: 공지 새 글 점(006, 지금 그대로), 알림 안 읽은 수(007의 안 읽은 수, 0이면 없음, 99 넘으면 `99+`)
   - 잠긴 메뉴(`locked`)는 지금 규칙 그대로(흐리게, 누르면 토스트)
   - 768~1023px: 이름을 숨기고 `aria-label`과 툴팁으로 준다
3. 크루 목록: 이번에는 두지 않는다(크루 기능 없음). 자리를 둘 때 이 칸만 `overflow-y-auto`
4. 프로필 줄(`ProfileRow`): 위 메뉴와 선·바탕 차이 없음
   - 로그인함: 아바타, 닉네임, 태그, 더보기 표시. 누르면 메뉴: 내 프로필(`/account/profile`), 설정(`/settings`), 로그아웃
   - 로그인 안 함: 로그인 단추(`/sign-in?next=<지금 주소>`)
   - 768~1023px: 아바타만

화면 높이가 모자라면 크루 목록이 먼저 줄고, 그래도 넘치면 메뉴 띠 전체가 스크롤된다.

## 767px 이하

- 머리 줄: 표지, 지금 화면 이름(`screenTitle`), 내 아바타(프로필 줄과 같은 메뉴). 로그인 안 함이면 로그인 단추
- 아래 탭 줄: 고정 메뉴 앞 넷 + "더보기". 배지는 메뉴 띠와 같다. 지금 화면 칸은 `aria-current`
- 서랍: "더보기"를 누르면 왼쪽에서 열린다. 메뉴 띠 전체(표지, 고정 메뉴, 크루 목록, 프로필 줄). 포커스 가둠, Esc로 닫힘, 메뉴를 고르면 닫힘

## 본문 머리 줄

- 지금 1단계 메뉴에 `children`이 있으면 그 아래에 같은 폭으로 나뉜 탭(`<nav>` 안의 링크, 지금 탭은 시그널 밑줄과 `aria-current`)
- 없으면 탭이 없다
- 화면 제목(h1)은 각 화면의 `PageHeader`가 둔다. 머리 줄은 h1을 두지 않는다(화면마다 h1 하나, FR-014)

## 곁줄 묶음

```ts
type AsideModule = {
  key: string
  title: string                       // 번역한 글자
  items: { key: string; label: string; href: string; meta?: string }[]  // 최대 5줄
  moreHref: string                    // 같은 내용을 보이는 화면
}
```

- 이번 구현은 묶음을 꽂지 않는다. `/dev/ui` 견본에만 시험 묶음이 있다
- 각 기능 스펙(008 모집 중 파티, 015 인기 숏폼 등)이 묶음을 정하면 그 기능 PR이 꽂는다
