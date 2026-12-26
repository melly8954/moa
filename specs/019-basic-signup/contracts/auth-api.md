# API 계약: 기본 회원가입·로그인 (019)

모두 `/api/v1/auth/` 아래이고 로그인 없이 연다(`@PermitAll`). 로그인한 사람을 막는 것은 화면이 한다(FR-011). 서버는 로그인 여부를 보지 않는다. 로그인한 채 불러도 새 회원이 생길 뿐 남의 정보는 드러나지 않는다.
응답 본문·오류 모양은 기존 API와 같다(`ErrorResponse`). 오류 번호는 구현 직전에 `ErrorCode.java`에서 다시 확인한다 (research R12).

## 가입

### `GET /api/v1/auth/sign-up/availability`

- 200 `{ "emailSignupEnabled": true }`. 메일이 꺼진 환경(`app.mail.sender = off`)이면 `false`이고 화면은 "지금은 이메일 가입을 쓸 수 없어요"를 보인다 (FR-018)

### `POST /api/v1/auth/sign-up/email-codes` — 코드 받기

- 요청 `{ "email": "a@b.com" }`
- 202 `{ "expiresInSeconds": 600, "resendAfterSeconds": 60 }`. 이메일이 새 것이든 이미 쓰이든(회원·소셜·탈퇴 유예) **같은 응답**이다. 메일은 커밋 뒤 보내고 종류는 이메일 점유 주인으로 정한다 (FR-005, US5-AC1·AC2·AC6, research R2 "메일 종류와 연동")
  - 주인 없음 → 코드 메일
  - 연동할 수 있는 소셜 회원(비밀번호 없음, `USER`, 관리자 잠금·탈퇴 유예 아님)의 소셜 이메일 → 코드 메일 (2026-12-04, FR-025)
  - 그 밖(회원 이메일, 탈퇴 유예 회원, 관리자가 잠근 회원·이미 비밀번호가 있는 회원의 소셜 이메일) → 안내 메일
- 오류: 400 `V001`(형식), 429 `B504` `{ retryAfterSeconds }`(60초 안), 429 `B505`(1시간 5번), 404 `A504`(메일 꺼짐)

### `POST /api/v1/auth/sign-up/email-codes/verify` — 코드 확인

- 요청 `{ "email": "a@b.com", "code": "123456" }`
- 200 + `Set-Cookie: email_signup=…; HttpOnly; SameSite=Strict; Path=/api/v1/auth/sign-up; Max-Age=1800`. 본문은 다음 화면에 따라 둘 중 하나다. 어느 쪽인지는 **코드를 맞힌 시점**의 이메일 점유 주인으로 정한다 (2026-12-04)
  - 새 가입: `{ "email": "a@b.com", "next": "ACCOUNT" }` → `/sign-up/account` (US1-AC3)
  - 소셜 계정에 더하기: `{ "email": "a@b.com", "next": "ADD_CREDENTIALS", "nickname": "모아", "nicknameTag": "0421", "providers": ["GOOGLE"], "nicknameChangeableAt": null }` → `/sign-up/add-credentials`. `nicknameChangeableAt`은 그 계정이 다음에 닉네임을 바꿀 수 있는 시각(009 변경 간격, 지금 바꿀 수 있으면 null, 2026-12-12 US5-AC12). 쿠키에 대상 회원 id를 함께 담는다 (FR-025, US5-AC7)
- 오류: 400 `B501`(코드가 맞지 않음, 남은 횟수 `remainingAttempts`), 400 `B502`(만료), 400 `B503`(5번 틀려 못 씀), 409 `B506`(이미 가입된 이메일)·409 `B507`(다른 방식으로 가입된 이메일) — 코드를 보낸 뒤 다른 사람이 먼저 가입했거나 그 주인이 더할 수 없게 된 경우만. 점유 주인의 회원 이메일이 그 이메일이면 B506, 아니면 B507 (US5-AC5)

### `POST /api/v1/auth/sign-up` — 계정 만들기

- 쿠키 `email_signup` 필요. 요청 `{ "loginId": "moa_user", "password": "…", "nickname": "모아", "agreements": [{ "type": "TERMS", "version": "…" }, { "type": "PRIVACY", "version": "…" }] }` (약관 모양은 010 `sign-up`과 같다)
- 201: 010 `POST /api/v1/auth/oauth/sign-up`과 같은 로그인 응답(액세스 토큰 본문 + 리프레시 쿠키). `email_signup` 쿠키를 지운다
- 오류: 401 `A502`(쿠키 없음·만료·이미 씀, US1-AC10·AC11. 쿠키에 대상 회원이 있으면(`ADD_CREDENTIALS`) 이 API는 받지 않고 A502), 400 `V001`(칸 오류, `fieldErrors`), 409 `B508`(이미 쓰는 아이디), 409 `B506`·`B507`(그사이 이메일이 쓰임), 409 `B201`(닉네임 태그가 다 참, 010과 같다), 400 `V001`(약관 버전이 현재와 다름, 010과 같다)

### `POST /api/v1/auth/sign-up/credentials` — 소셜 계정에 아이디·비밀번호 더하기 (2026-12-04)

- 쿠키 `email_signup`(대상 회원 있음, 코드 확인의 `next = ADD_CREDENTIALS`) 필요. 요청 `{ "loginId": "moa_user", "password": "…", "nickname": "모아" }`. `nickname`은 선택이고, 없거나 공백뿐이면 지금 닉네임 그대로다(2026-12-12, US5-AC11·AC12). 약관은 받지 않는다 (FR-025)
- 처리 (research R9 "아이디·비밀번호 더하기"): 한 번 쓰기(R4) → 아이디·비밀번호 규칙(FR-003·FR-004) → 아이디 중복(B508) → 대상 회원 행을 잠그고 다시 확인(`USER`, 비밀번호 없음, 관리자 잠금·탈퇴 아님, 이메일 점유 주인이 그 회원) → 아이디·비밀번호 바꾸기 → 회원 이메일 저장 → (닉네임이 있으면) 009 닉네임 바꾸기(`ProfileService.changeNickname`: 규칙, 태그, 변경 간격 B202, 변경 한 번으로 셈) → 토큰 발급, 성공 이력. 토큰 발급 전까지 한 트랜잭션이라 하나라도 실패하면 모두 되돌아간다. 태그 충돌은 가입과 같이 새 트랜잭션으로 다시 한다
- 200: `POST /sign-up`과 같은 로그인 응답(액세스 토큰 본문 + 리프레시 쿠키). 새 회원을 만들지 않으므로 201이 아니다. `email_signup` 쿠키를 지운다 (US5-AC8)
- 오류: 401 `A502`(쿠키 없음·만료·이미 씀·대상 회원 없음, 또는 그사이 대상이 더할 수 없게 됨 — 비밀번호가 생김, 탈퇴, 관리자 잠금, 점유가 바뀜. US5-AC10), 400 `V001`(칸 오류, 닉네임은 칸 `nickname`), 409 `B508`(이미 쓰는 아이디), 409 `B202`(닉네임 변경 간격이 남음), 409 `B201`(그 닉네임의 태그가 다 참)

### `DELETE /api/v1/auth/sign-up/ticket` — 가입 인증 버리기 (2026-12-05)

- `email_signup` 쿠키를 지운다. 아이디·비밀번호 더하기 화면의 "내 계정이 아니에요"가 부른다. 계정·인증 코드 행은 바꾸지 않는다(코드 행은 정리기가 지운다)
- 204. 쿠키가 없어도 같다

## 비밀번호 재설정

### `POST /api/v1/auth/password-reset/email-codes`

- 요청 `{ "email": "a@b.com" }`
- 202 `{ "expiresInSeconds": 600, "resendAfterSeconds": 60 }`. 계정이 있든 없든 **같은 응답**이다 (FR-014). 메일은 정상 비밀번호 회원일 때만 커밋 뒤 보낸다
- 오류: `V001`, `B504`, `B505`, `A504` (가입과 같다. 발송 제한은 계정 유무와 상관없이 센다)

### `POST /api/v1/auth/password-reset/email-codes/verify`

- 요청 `{ "email": "a@b.com", "code": "123456" }`
- 200 `{ "loginId": "moa_user" }` + `Set-Cookie: password_reset=…; HttpOnly; SameSite=Strict; Path=/api/v1/auth/password-reset; Max-Age=1800`
- 오류: `B501`, `B502`, `B503`. 메일을 받지 않은 이메일도 같은 규칙(행이 있으므로 `B501`→5번이면 `B503`, 10분 뒤 `B502`)이다
- 오류: 401 `A503` — 코드를 맞혔지만 메일을 보낸 뒤 그 회원이 재설정 대상에서 빠졌을 때(탈퇴·지움, 관리자 잠금, 비밀번호 없음. research R10 메일 대상). 아이디를 보이지 않고 쿠키도 심지 않는다. 코드를 맞힌 사람에게만 가므로 계정 유무가 새지 않는다 (FR-014)

### `POST /api/v1/auth/password-reset`

- 쿠키 `password_reset` 필요. 요청 `{ "newPassword": "…" }`
- 204. 비밀번호를 바꾸고, 리프레시 토큰을 모두 끊고, 비밀번호 변경 요구와 임시 잠금을 푼다. 쿠키를 지운다 (FR-013, US3-AC4·AC5)
- 오류: 401 `A503`(쿠키 없음·만료·이미 씀, US3-AC7), 400 `V001`(규칙)

## 로그인 (기존 `POST /api/v1/auth/login`, 키트)

- 요청·성공 응답은 그대로다
- 새 오류 401 `A501` `details: { "lockedUntil": "2026-11-28T10:15:00+09:00" }`(시간대 포함, `ApiTimes`): 다섯째로 틀렸을 때와 잠금 중의 모든 시도 (US4-AC2·AC3·AC6). 없는 아이디도 같다. 동시 요청에서 앞선 시도가 이미 5번이면 비밀번호를 보지 않고 A501 (SC-003, research R6)
- 순서와 접속 이력의 실패 코드는 research R7 표
- 010 로그인 연동(`POST /api/v1/auth/oauth/link`, 010 FR-016)의 비밀번호 확인도 같은 실패 기록(키는 대상 회원 아이디)과 같은 A006·A501을 쓴다. 로그인 폼과 합쳐 5번이다 (FR-015, 2026-12-04)

## 관리자: 로그인 실패 잠금 (2026-12-27, US7, FR-026)

`/api/v1/auth/` 밖이다. 사용자 관리 API(002)와 같이 `@RequirePermission(UserPermissions.MANAGE)`이고 경로는 `/api/v1/admin/users/{id}/login-failure`다.

### `GET /api/v1/admin/users/{id}/login-failure` — 잠금 상태

- 200 `{ "lockedUntil": "2026-12-27T14:30:00+09:00" }`(시간대 포함, `ApiTimes`). 잠기지 않았으면(기록 없음, 잠기지 않음, 풀리는 시각이 지남) `lockedUntil: null`
- 없는 계정 R001. 읽기만이라 다루기 범위·최고 관리자는 막지 않는다(드로어는 누구에게나 열린다)

### `DELETE /api/v1/admin/users/{id}/login-failure` — 잠금 풀기

- 204. 그 계정 아이디의 실패 기록 행을 지우고, 같은 트랜잭션에서 작업 이력 `LOGIN_FAILURE_UNLOCK` 한 줄
- 없는 계정 R001, 다룰 수 없는 계정 A005, 최고 관리자 계정 B001, 잠기지 않음 B509. 오류면 아무것도 바뀌지 않는다
- 사용자 행을 먼저 잠근다(002 잠금·풀기와 같은 `lockRows`). 실패 기록 행도 잠가 읽어, 동시에 두 번 풀면 하나만 204이고 하나는 B509다

## 로컬 전용

### `GET /api/local/mail-outbox`

- local 프로필에서만 등록된다. 200 `[{ "to": "a@b.com", "kind": "SIGNUP_CODE", "code": "123456", "sentAt": "…" }]`(최근 50통). 가짜 발송기의 우편함을 보인다. 로그에는 쓰지 않는다 (FR-019·FR-020)

## 오류 코드 (잠정)

| 코드 | HTTP | 이름 | 뜻 |
|---|---|---|---|
| A501 | 401 | `LOGIN_TEMPORARILY_LOCKED` | 로그인 실패 5번으로 15분 잠김 |
| A502 | 401 | `EMAIL_SIGNUP_EXPIRED` | 인증된 가입 상태가 없거나 끝남. 쿠키의 쓰임(새 가입 / 더하기)과 다른 API를 부름, 더하기 대상이 그사이 더할 수 없게 됨 (2026-12-04) |
| A503 | 401 | `PASSWORD_RESET_EXPIRED` | 재설정 허락이 없거나 끝남 |
| A504 | 404 | `EMAIL_DISABLED` | 이 환경은 메일을 쓰지 않는다 |
| B501 | 400 | `VERIFICATION_CODE_MISMATCH` | 코드가 맞지 않음 |
| B502 | 400 | `VERIFICATION_CODE_EXPIRED` | 코드가 만료됨 |
| B503 | 400 | `VERIFICATION_CODE_LOCKED` | 5번 틀려 새 코드가 필요함 |
| B504 | 429 | `VERIFICATION_RESEND_TOO_SOON` | 60초 안에 다시 받음 |
| B505 | 429 | `VERIFICATION_SEND_LIMIT` | 1시간 5번을 넘음 |
| B506 | 409 | `EMAIL_ALREADY_REGISTERED` | 회원 이메일로 쓰임 (코드를 맞힌 사람에게만) |
| B507 | 409 | `EMAIL_USED_BY_SOCIAL` | 소셜 계정 연결의 이메일이고 그 회원에 더할 수 없음(이미 비밀번호가 있음, 관리자 잠금, 탈퇴 유예) (코드를 맞힌 사람에게만). 더할 수 있으면 B507이 아니라 `next = ADD_CREDENTIALS` (2026-12-04) |
| B508 | 409 | `LOGIN_ID_TAKEN` | 이미 쓰는 아이디 |
| B509 | 409 | `LOGIN_FAILURE_NOT_LOCKED` | 로그인 실패로 잠긴 계정이 아님 (관리자 잠금 풀기, 2026-12-27 FR-026) |

- 프론트 `messages/ko.json`의 `errors`에 같은 키로 문구를 둔다. 접속 이력 화면의 실패 사유 `loginHistory.failure.A501` = "임시 잠금" (005 화면, plan "다른 담당 코드")
