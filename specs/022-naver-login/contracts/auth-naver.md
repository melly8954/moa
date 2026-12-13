# Contract: 네이버 로그인 API (022-naver-login)

010 `contracts/auth-oauth.md`의 API에 더하거나 바뀌는 것만 적는다. 경로의 `{provider}`에 `naver`가 더해진다. 오류 응답 모양은 지금과 같다(`code`, `message`, `details`).

## GET `/api/v1/auth/oauth/providers` (기존)

- 켜진 제공자에 `"naver"`가 더해진다. 순서는 enum 순서(`google`, `naver`)

## GET `/api/v1/auth/oauth/naver/authorize` (기존 경로, 값 더함)

| 쿼리 | 뜻 |
|---|---|
| `next` | 지금과 같음 |
| `mode` | `login`(기본) 또는 `link`. 지금과 같음 |
| `reprompt` (새) | `true`면 네이버에 이메일 제공 재동의를 요청한다(`auth_type=reprompt`, spec US4-AC2). 다른 제공자는 무시 |

- 302 네이버 인가 주소. 설정이 없으면 `/sign-in?oauthError=disabled`

## GET `/api/v1/auth/oauth/naver/callback` (기존 경로, 갈 곳이 늘어남)

| 상황 | 이동 | 접속 이력 |
|---|---|---|
| 취소(`error=access_denied`) | `/sign-in` | 없음 |
| state·제공자 불일치, 토큰·프로필 실패 | `/sign-in?oauthError=failed` | 실패 A009 |
| 연결된 회원 | 010·018·021과 같다 (`/auth/oauth/done`, `locked`, 복구, `purgePending`, `suspended`) | 같다 |
| 연결된 회원을 관리자가 지움(30일 안) | `/sign-in?oauthError=deletedByAdmin` | 실패 A404 |
| 연결 없음, 이메일 없음·형식 아님 | `/sign-in?oauthError=emailConsent&provider=naver` (US4-AC1) | 실패 A014 |
| 연결 없음, 이메일 있음 | `oauth_email` 쿠키 → `/sign-in/verify-email` (`next` 이어 붙임) | 없음(아직 로그인 시도 아님) |
| `mode=link`(계정 관리 탭) | 010과 같다. 네이버는 미리 보기에서 `emailUnverified`·`emailInUse`가 나오지 않는다 | 없음 |

## GET `/api/v1/auth/oauth/email-code` (새)

이메일 확인 화면의 첫 요청. 로그인하지 않은 사람만. `oauth_email`이 필요하다.

- 200 `{ "email": "kim@example.com", "provider": "NAVER", "next": null }`
  - 같은 제공자·식별자로 코드를 맞힌 `oauth_signup`이 아직 있으면 `{ "next": "SIGN_UP" }`(US1-AC8)
- 400 A009 `oauth_email`이 없거나 만료·위조

## POST `/api/v1/auth/oauth/email-code` (새)

코드 보내기와 다시 받기. 본문 없음. `oauth_email`이 필요하다.

- 202 `{ "expiresInSeconds": 600, "resendAfterSeconds": 60 }`. 그 이메일을 쓰는 회원이 있든 없든 같다(spec FR-003)
- 400 A009 쿠키 없음 / 404 A504 메일 꺼짐 / 429 B504 `details.retryAfterSeconds` / 429 B505 1시간 한도 (019와 같은 코드)
- 메일: `SOCIAL_EMAIL_CODE` (아래)

## POST `/api/v1/auth/oauth/email-code/verify` (새)

```json
{ "code": "042195" }
```

- 200 `{ "next": "SIGN_UP" }`: 점유 없음. `oauth_email`을 지우고 `oauth_signup`(vid)을 심는다 → `/sign-up/nickname`
- 200 `{ "next": "LINK" }`: 연동할 수 있는 회원이 점유. `oauth_email`을 지우고 `oauth_link`(vid, CODE)를 심는다 → `/sign-in/link`
- 400 V001 코드 모양 / 400 B501 코드 틀림(`details.remainingAttempts`) / 400 B502 만료 / 400 B503 시도 다 씀 (019 가입 확인과 같은 코드)
- 409 A015 점유 주인이 연동할 수 없음(관리자·운영자, 관리자 잠금, 탈퇴 유예, 관리자 삭제 유예, 이미 네이버 연결) (US3-AC6). 사유를 가리지 않는다
- 401 A405 / 403 A406 `details.until` 점유 주인이 정지 중 (US3-AC7, 021 `requireLinkable`과 같은 코드·상태. 2026-12-13 구현 확인: A406은 403)
- 400 A009 쿠키 없음
- 접속 이력: 남기지 않는다. 연동 불가·정지는 응답만(로그인 시도는 연동을 고를 때다)

## POST `/api/v1/auth/oauth/sign-up` (기존)

- 네이버 `oauth_signup`은 `vid`가 있어야 한다. 저장 트랜잭션에서 `SOCIAL_EMAIL` 확인을 한 번 쓴다(`consume`). 없거나 이미 썼으면 400 A009
- 저장 직전 점유를 다시 본다. 그사이 점유되었으면 409 A015(지금과 같음)
- 연결 행 `email_verified = true`, 이메일 점유

## GET `/api/v1/auth/oauth/link` (기존, 응답이 늘어남)

```json
{ "provider": "NAVER", "method": "CODE", "nickname": "모아킴", "tag": "0421", "loginId": null }
```

- `method`: `PASSWORD`(010 US6, 지금 모양 그대로 `loginId`) 또는 `CODE`(022, `nickname`·`tag`, `loginId`는 null)
- 대상이 그사이 연동할 수 없게 되었으면 409 A015(지금과 같음)

## POST `/api/v1/auth/oauth/link/verified` (새)

코드로 확인한 연동. 본문 없음. `oauth_link`(method=CODE, vid)가 필요하다.

- 200 토큰(로그인 응답과 같은 모양, 리프레시 쿠키). 연결 행 `email_verified = true`. 접속 이력 성공(그 회원 아이디). `oauth_link`를 지운다
- 400 A009 쿠키 없음·만료·method가 PASSWORD·vid를 이미 씀
- 409 A015 그사이 연동할 수 없게 됨, 409 A012 그 네이버 계정이 그사이 다른 회원에 연결됨 (US3-AC8)
- 401 A405·403 A406 그사이 정지됨
- `POST /link`(비밀번호)는 method=CODE 쿠키를 받지 않는다(400 A009)

## DELETE `/api/v1/auth/oauth/link` (기존)

- CODE 쿠키도 지운다("내 계정이 아니에요", US3-AC5). 204

## 계정 관리 탭 연결 (`/api/v1/users/me/social-accounts`, 기존)

- 010과 같다. 네이버는 이메일 확인·중복을 보지 않고 점유하지 않는다. 응답 목록의 각 줄에 칸을 더하지 않는다(확인 여부는 화면에 보이지 않는다)

## 메일

| 종류 | 제목 | 본문 |
|---|---|---|
| `SOCIAL_EMAIL_CODE` (새) | [moa] 네이버 로그인 이메일 확인 코드 | 6자리 코드, "10분 안에 입력해 주세요", "네이버로 moa에 처음 로그인해 이 이메일이 내 것인지 확인해요", "요청하지 않았다면 이 메일을 무시해 주세요" |
