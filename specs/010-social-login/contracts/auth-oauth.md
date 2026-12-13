# Contract: 소셜 로그인·가입·연결 API (010)

모든 경로는 프론트 출처에서 `src/proxy.ts`를 거쳐 백엔드로 간다 ([research.md](../research.md) R4).
"공개"는 `PublicPaths` 빈으로 연 경로다 (공용 `SecurityConfig`는 고치지 않는다). 제공자 쪽 처리(인가 URL, 코드 교환, 신원 확인)는 키트 oauth 헬퍼로 바뀔 수 있다 (R2, 팀 확인 후 바뀔 수 있음). 아래 외부 동작은 헬퍼와 상관없이 같다.

경로 변수 `{provider}`는 `google` 또는 `discord`다(2026-12-13 `naver` 더함, `022-naver-login` contracts/auth-naver.md). 모르는 값이거나 설정이 꺼진 제공자면 A008.

## 오류 코드 (`ErrorCode`에 더함, 번호는 구현 때 다시 확인)

| 코드 | 이름 | HTTP | 언제 |
|---|---|---|---|
| A008 | `OAUTH_PROVIDER_DISABLED` | 404 | 모르는 제공자이거나 그 제공자 설정이 없는데 시작·콜백·가입·연결을 부름 (US3-AC3) |
| A009 | `OAUTH_FAILED` | 400 | state 불일치·만료, 코드 교환 실패, 신원 확인 실패 (US3-AC2). 가입 대기·연동 대기 쿠키가 없거나 만료 (US1-AC5, US6-AC8) |
| A010 | `SOCIAL_LINK_NOT_ALLOWED` | 403 | 관리자·운영자 계정이 연결하려 함 (FR-007, US5-AC7) |
| A011 | `SOCIAL_MEMBER_ROLE_NOT_ALLOWED` | 409 | 소셜 회원에게 `ADMIN`·업무 역할을 주려 함 (FR-007, US1-AC6) |
| A012 | `SOCIAL_ACCOUNT_IN_USE` | 409 | 그 소셜 계정이 이미 다른 회원에 연결됨, 또는 동시 가입에서 진 쪽 (US5-AC3) |
| A013 | `SOCIAL_UNLINK_LAST_METHOD` | 409 | 비밀번호 없는 회원이 마지막 소셜 연결을 해제하려 함 (US5-AC6) |
| A014 | `SOCIAL_EMAIL_UNVERIFIED` | 400 | 제공자가 이메일을 주지 않거나 인증되지 않은 이메일 (FR-014, US1-AC12, US5-AC10) |
| A015 | `SOCIAL_EMAIL_IN_USE` | 409 | 다른 회원이 쓰는 이메일 (FR-014, US1-AC9, US5-AC8). 가입(LOGIN)에서 그 이메일이 연동할 수 있는 기본 회원의 회원 이메일이면 A015가 아니라 연동이다(FR-016). 연동 제출 때 그사이 대상이 연동할 수 없게 됐어도 A015 (US6-AC6·AC8, 2026-12-04) |
| A016 | `SOCIAL_REJOIN_RESTRICTED` | 403 | 재가입 제한 기록에 걸림 (FR-015, US1-AC10·AC11, US5-AC9) |
| A017 | `TERMS_NOT_AGREED` | 400 | 필수 약관에 동의하지 않았거나 현재 버전이 아님 (FR-013, US1-AC7) |
| B201 | `NICKNAME_TAGS_EXHAUSTED` | 409 | 그 닉네임(대소문자 무시)의 태그 9999개가 모두 쓰임 (FR-005, US1-AC14). `009-mypage` contracts와 같은 코드다. 010이 먼저 더한다 (2026-11-19) |

기존 A007 `ACCOUNT_LOCKED`는 잠긴 회원의 소셜 로그인에도 쓴다 (US2-AC2).
로그인 연동(FR-016, US6)의 비밀번호 확인은 기존 A006 `INVALID_CREDENTIALS`와 019 A501 `LOGIN_TEMPORARILY_LOCKED`(`details.lockedUntil`)를 그대로 쓴다. 새 코드는 없다 (2026-12-04).

## GET `/api/v1/auth/oauth/providers` — 공개

설정된 제공자 목록. 로그인 화면이 어떤 단추를 보일지 정한다 (US3-AC3, R9).

- 200 `{ "providers": ["google", "discord"] }` / 일부만 설정이면 그것만 / 없으면 `{ "providers": [] }`

## GET `/api/v1/terms` — 공개

가입 때 동의받을 현재 약관 버전 (FR-013, R11).

- 200 `{ "terms": [ { "type": "SERVICE", "version": "string", "required": true }, { "type": "PRIVACY", "version": "string", "required": true } ] }`
- 문안은 프론트가 `type`·`version`으로 정적 파일을 고른다

## GET `/api/v1/auth/oauth/{provider}/authorize` — 공개, 브라우저 이동

| 쿼리 | 뜻 |
|---|---|
| `mode` | `login`(기본) 또는 `link` |
| `next` | 로그인 뒤 돌아갈 같은 사이트 경로 (`safeNextPath` 규칙과 같게 서버도 검사) |

- `login`: 새 `oauth_state` 쿠키를 심고 302로 제공자 인가 화면 (구글: scope `openid email profile`, PKCE S256, nonce / 디스코드: scope `identify email`, PKCE S256)
- `link`: `POST …/link`(아래)가 심은 같은 제공자의 `LINK` 모드 `oauth_state`가 있어야 한다. 없거나 만료면 302 `/account/profile/manage?socialLink=failed&provider={provider}` (2026-12-05: 처음에는 `/settings`, 결정 D1)
- 설정 없음: 302 `/sign-in?oauthError=disabled`

## GET `/api/v1/auth/oauth/{provider}/callback` — 공개, 제공자가 돌려보냄

쿼리 `code`, `state` 또는 `error`. 결과는 모두 302 이동이다 (JSON을 돌려주지 않는다). LINK 이동에는 모두 `&provider={provider}`가 붙는다.

| 경우 | 처리 | 이동 |
|---|---|---|
| `error=access_denied` (취소) | 아무것도 안 함 | LOGIN: `/sign-in` / LINK: `/settings` (US3-AC1) |
| state 불일치·만료, 교환·확인 실패 | 실패 이력 (R8) | LOGIN: `/sign-in?oauthError=failed` / LINK: `/settings?socialLink=failed` (US3-AC2) |
| LOGIN, 연결된 회원 있음, 잠김 | 실패 이력 (A007) | `/sign-in?oauthError=locked` (US2-AC2) |
| LOGIN, 연결된 회원 있음, 탈퇴 유예 중 (`018-member-withdrawal`) | 실패 이력 (A401), 로그인시키지 않음, 복구 쿠키 | `/sign-in/recover?next=…` (018 US2-AC1) |
| LOGIN, 연결된 회원 있음, 유예가 끝나고 파기 전 (`018-member-withdrawal`) | 실패 이력 (A402), 로그인시키지 않음 | `/sign-in?oauthError=purgePending` (018 US2-AC9) |
| LOGIN, 연결된 회원을 관리자가 지운 지 30일 안 (스스로 탈퇴하지 않음, `018-member-withdrawal` US5, 2026-12-05) | 실패 이력 (A404), 로그인시키지 않음, 회원 안 만듦 | `/sign-in?oauthError=deletedByAdmin` (018 US5-AC11). 30일이 지났으면 지금처럼 아래 "연결 없음" 길 |
| LOGIN, 연결된 회원 있음 | 성공 이력, `AuthTokenService.issue` → 리프레시 쿠키 심기 | `/auth/oauth/done?next=…` (US2-AC1, US5-AC2) |
| LOGIN, 연결 없음, 이메일 없음·미인증 | 실패 이력 (A014), 회원 안 만듦 | `/sign-in?oauthError=emailUnverified` (US1-AC12) |
| LOGIN, 연결 없음, 재가입 제한 | 실패 이력 (A016), 회원 안 만듦 | `/sign-in?oauthError=rejoinBlocked` (US1-AC10·AC11) |
| LOGIN, 연결 없음, 이메일이 연동할 수 있는 기본 회원의 회원 이메일 (2026-12-04) | 이력 없음(아직 moa 로그인 시도 전), 회원·연결 안 만듦, `oauth_link` 쿠키 | `/sign-in/link?next=…` (US6-AC1, FR-016) |
| LOGIN, 연결 없음, 이메일 중복 (그 밖: 다른 소셜 회원, 관리자·운영자, 관리자 잠금, 탈퇴 유예, 회원 이메일이 아닌 이메일) | 실패 이력 (A015), 회원 안 만듦 | `/sign-in?oauthError=emailInUse` (US1-AC9, US6-AC6) |
| LOGIN, 연결 없음, 확인 통과 | 회원을 만들지 않음, `oauth_signup` 쿠키 | `/sign-up/nickname?next=…` (US1-AC1, US1-AC3, US5-AC4) |
| LINK, 회원이 관리자·운영자 | 막음 (A010) | `/settings?socialLink=notAllowed` (US5-AC7) |
| LINK, 이메일 없음·미인증 | 막음 (A014) | `/settings?socialLink=emailUnverified` (US5-AC10) |
| LINK, 재가입 제한 | 막음 (A016) | `/settings?socialLink=rejoinBlocked` (US5-AC9) |
| LINK, 그 소셜 계정이 다른 회원에 있음 | 막음 (A012) | `/settings?socialLink=inUse` (US5-AC3) |
| LINK, 이메일을 다른 회원이 씀 (본인 행 제외) | 막음 (A015) | `/settings?socialLink=emailInUse` (US5-AC8) |
| LINK, 성공 | 연결 행 만들기 | `/settings?socialLink=linked` (US5-AC1) |

- 콜백은 `oauth_state` 쿠키를 늘 지운다. 경로의 제공자와 쿠키의 제공자가 다르면 state 불일치로 본다
- 확인 순서는 research R12: 이메일 없음·미인증 → 재가입 제한 → 이메일 점유 주인(없으면 가입, 연동할 수 있는 기본 회원이면 연동, 그 밖이면 이메일 중복). 연동 판단은 research R15

## POST `/api/v1/auth/oauth/sign-up` — 공개 (가입 대기 쿠키 필요)

닉네임과 약관 동의를 받아 회원·연결·동의 기록을 만들고 로그인시킨다 (FR-005, FR-013, US1). 제공자는 가입 대기 쿠키에 있다.

- 요청
  ```json
  { "nickname": "string", "agreements": [ { "type": "SERVICE", "version": "string" }, { "type": "PRIVACY", "version": "string" } ] }
  ```
  - `nickname`: 잠정 규칙(data-model, `009-mypage` FR-003과 같음) — 앞뒤 공백 제거 뒤 2~12자, 한글·영문·숫자·`_`만, 예약어 금지는 V00x. 다른 회원과 겹쳐도 된다. 서버가 4자리 태그를 정한다(응답에 싣지 않음). 그 닉네임(대소문자 무시)의 태그가 다 찼으면 409 B201 `NICKNAME_TAGS_EXHAUSTED`(`009-mypage` contracts와 같은 코드, 010이 먼저 더함)
  - `agreements`: 필수 두 종류가 모두 있고 버전이 `GET /api/v1/terms`의 현재 버전과 같아야 한다
- 처리: 가입 확인(R12·R13)을 다시 한 뒤 한 트랜잭션으로 회원·프로필(`nickname_key`, 태그)·연결·약관 동의 2행 (research R14)
- 200 기존 `POST /api/v1/auth/login`과 같은 응답 모양(`AuthRefreshResponse`) + 리프레시 쿠키. `oauth_signup` 쿠키 지움. 성공 이력
- 400 V00x 닉네임 검증 실패 / A017 약관 미동의·버전 다름 / A009 가입 대기 쿠키 없음·만료 / A014·A015·A016 쿠키 발급 뒤 상황이 바뀌어 막힘 / 409 A012 동시 가입에서 이미 가입됨 / 409 B201 닉네임 태그가 다 참(가입 대기 쿠키는 그대로, US1-AC14)

## GET `/api/v1/auth/oauth/link` — 공개 (연동 대기 쿠키 필요, 2026-12-04)

연동 화면(`/sign-in/link`)이 보일 내용 (FR-016, US6-AC1, research R15).

- 200 `{ "provider": "GOOGLE", "loginId": "moa_user" }` — 쿠키가 가리키는 대상 회원의 아이디와 제공자. 이메일은 싣지 않는다
  - 2026-12-13 `022-naver-login`: `method`(`PASSWORD`·`CODE`)와 코드 연동의 `nickname`·`tag`가 더해진다. 코드 연동은 `POST /link/verified`로 한다 (`022` contracts/auth-naver.md)
- 400 A009 `oauth_link` 쿠키 없음·만료·위조

## POST `/api/v1/auth/oauth/link` — 공개 (연동 대기 쿠키 필요, 2026-12-04)

대상 회원의 비밀번호를 한 번 맞히면 소셜 계정을 그 회원에 연결하고 로그인시킨다 (FR-016, US6, research R15).

- 요청 `{ "password": "string" }` (빈 값은 V001)
- 처리 순서
  1. 쿠키 확인(없거나 만료 A009). 대상 자격 다시 확인(`USER`, 비밀번호 있음, 관리자 잠금·탈퇴 아님, 회원 이메일이 쿠키의 이메일) — 아니면 A015, 비밀번호를 보지 않는다
  2. 019 시도 세기(`LoginFailureService.reserve`, 키는 대상 회원의 아이디). 잠금 중이면 A501, 비밀번호를 보지 않는다
  3. 비밀번호 확인. 틀리면 실패 기록(019와 같은 키) 뒤 A006, 다섯째면 A501
  4. 맞으면 한 트랜잭션에서 자격·이메일 점유를 다시 확인하고 연결 행을 만들고 실패 기록을 지운다. `(provider, subject)` 유일 위반이면 A012
  5. 토큰 발급
- 200 기존 `POST /api/v1/auth/login`과 같은 응답(`AuthRefreshResponse`) + 리프레시 쿠키. `oauth_link` 쿠키를 지운다. 접속 이력: 그 제공자의 소셜 로그인 성공 (US6-AC2·AC9)
- 401 A006 비밀번호가 틀림 (US6-AC4) / 401 A501 `details.lockedUntil`(019 contracts와 같다, US6-AC4·AC5) / 400 A009 쿠키 없음·만료 / 409 A015 그사이 대상이 연동할 수 없게 됨 / 409 A012 그사이 그 소셜 계정이 다른 회원에 연결됨 (US6-AC8). A009·A012·A015면 화면은 "처음부터 다시"와 로그인 화면 길을 보인다
- 접속 이력: 틀린 비밀번호는 A006, 잠금 중 시도는 A501 (019 research R7 표와 같은 키·코드)

## DELETE `/api/v1/auth/oauth/link` — 공개 (2026-12-05)

- `oauth_link` 쿠키를 지운다. 연동 화면의 취소가 부른다. 연결도 회원도 만들지 않는다 (US6-AC7)
- 204. 쿠키가 없어도 같다

## GET `/api/v1/users/me/social-accounts` — 로그인 필요 (2026-12-05, 결정 D1)

계정 관리 탭의 제공자별 연결 상태. 관리자·운영자면 403 A010.

- 200 `{ "accounts": [{ "provider": "GOOGLE", "email": "kim@example.com", "linkedAt": "…" }], "hasPassword": true }` — 켜진 제공자 중 연결된 것만. `hasPassword`는 "유일한 로그인 수단" 안내용

## POST `/api/v1/users/me/social-accounts/{provider}/link` — 로그인 필요

연결을 시작한다 (R6, 2026-12-05 결정 D9). GET으로 시작하지 않는다. 관리자·운영자면 403 A010, 그 제공자가 이미 연결돼 있으면 409 B001, 설정 없는 제공자면 404 A008.

- 200 `{ "authorizeUrl": "/api/v1/auth/oauth/{provider}/authorize?mode=link" }` + `LINK` 모드 `oauth_state` 쿠키(회원 id 포함). 프론트는 이 주소로 이동한다
- 이메일 확인은 제공자 신원을 받은 콜백에서 미리 하고, 마칠 때 다시 한다

## POST `/api/v1/users/me/social-accounts/{provider}/complete` — 로그인 필요 (2026-12-05, 결정 D9)

콜백이 심은 `oauth_connect` 쿠키의 신원을 지금 로그인한 회원에 연결한다 (US5-AC1·AC11, R6). 본문 없음.

- 쿠키의 회원 id(시작한 회원)와 토큰의 회원 id가 같아야 한다. 다르거나 쿠키가 없거나 만료면 400 A009 (화면은 `failed`)
- 한 트랜잭션: 회원이 활동 중이고 관리자가 아님(403 A010) → 그 소셜 계정이 다른 회원에 연결 안 됨(409 A012) → 이메일 점유 주인이 다른 회원이 아님(409 A015, 주인이 없으면 이 회원이 점유) → 연결 행 저장(유일 위반 A012)
- 200 그 계정의 연결 목록(위 GET과 같다). `oauth_connect`를 지운다

## 콜백 `mode=link` 갈 곳 (2026-12-05)

| 상황 | 이동 |
|---|---|
| 취소(`access_denied`) | `/account/profile/manage` |
| state·제공자·교환 실패, LINK state 없음 | `/account/profile/manage?socialLink=failed&provider=…` |
| 이메일 없음·미인증 | `…?socialLink=emailUnverified&provider=…` (US5-AC10) |
| 다른 회원에 연결됨 | `…?socialLink=inUse&provider=…` (US5-AC3) |
| 이메일 점유 주인이 다른 회원 | `…?socialLink=emailInUse&provider=…` (US5-AC8) |
| 통과 | `oauth_connect` 쿠키 + `…?socialLink=confirm&provider=…` (연결은 아직, 탭이 `complete`로 마친다) |

- 접속 이력은 남기지 않는다 (결정 D10)

## DELETE `/api/v1/users/me/social-accounts/{provider}` — 로그인 필요

연결 해제 (FR-006, US5-AC5). 회원 행을 잠그고(D13) 비밀번호가 없고 남은 연결이 이것 하나면 409 A013 (US5-AC6). 관리자·운영자면 403 A010. 연결이 없으면 204 그대로. 그 이메일을 회원 이메일·남은 연결이 쓰지 않으면 점유를 푼다(US5-AC12, D4). 파기 이력·접속 이력은 남기지 않는다(D5·D10).

- 204
