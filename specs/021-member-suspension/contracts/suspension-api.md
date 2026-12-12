# Contract: 정지 API (021)

시각은 ISO-8601 오프셋(`2026-12-12T10:00:00+09:00`). 오류 응답 모양은 기존과 같다(`code`, `message`, `details`).

## 오류 코드 (`ErrorCode`에 더함, research R6)

| 코드 | HTTP | 뜻 | details |
|---|---|---|---|
| A405 `ACCOUNT_SUSPENDED` | 401 | 접속 차단 정지 계정이다 (본인 확인 뒤에만) | `until`(영구면 없음), `supportEmail` |
| A406 `ACCOUNT_READ_ONLY` | 403 | 읽기 전용 정지 중이라 할 수 없다 | `until` |
| A407 `SUSPENSION_PERMANENT` | 409 | 영구 정지 중이라 탈퇴·삭제할 수 없다 | 한꺼번에 삭제면 `ids` |

## 관리자 (권한 `UserPermissions.MANAGE`, 002와 같다)

### POST `/api/v1/admin/users/{id}/suspension` — 정지 (또는 바꾸기)

```json
{ "type": "READ_ONLY", "period": "DAYS_7", "reason": "욕설 반복" }
```

- `type`: `READ_ONLY`·`ACCESS_BLOCKED`, `period`: `DAYS_1`·`DAYS_3`·`DAYS_7`·`DAYS_30`·`PERMANENT`, `reason`: 앞뒤 공백 뺀 2~200자. 하나라도 없거나 틀리면 V001(칸 이름)
- 200 `{ suspension: { type, period, startedAt, endsAt, reason }, noticeChannel }` (`endsAt`은 영구면 null)
- 이미 정지 중이면 새 정지로 바꾼다(이전 이력 `REPLACED`, spec D6)
- 접속 차단이면 리프레시 토큰을 모두 지우고 커밋 뒤 실시간 연결을 닫는다
- 커밋 뒤 정지 메일 (주소가 있을 때만)
- 오류: 없는 회원 R001, 회원(`USER`)이 아니거나 시스템·탈퇴 유예·관리자가 지운 계정 B001

### DELETE `/api/v1/admin/users/{id}/suspension` — 정지 해제

- 204. 지금 행을 지우고 이력에 `RELEASED`, 해제한 관리자·시각. 커밋 뒤 해제 메일
- 정지 중이 아니면(없거나 끝 시각 지남) B001

### GET `/api/v1/admin/users/{id}/suspensions?page=0&size=5` — 정지 이력

- `PageResponse` of `{ id, type, period, startedAt, endsAt, reason, suspendedBy: {id, name}, end: { type: "RELEASED"|"REPLACED"|"EXPIRED"|null, at, by: {id, name}|null } }`, 최근 것부터
- `EXPIRED`는 저장하지 않고 읽을 때 정한다. 지금 걸린 정지는 `end`가 null

### 002 기존 API에 더하는 것 (더하기만)

- GET `/api/v1/admin/users?suspended=true` — 지금 정지 중인 계정만
- 목록·하나 조회 응답에 `suspension: { type, endsAt } | null` (지금 정지일 때만)
- DELETE `/api/v1/admin/users/{id}`, POST `/api/v1/admin/users/bulk-delete` — 영구 정지 계정이 있으면 A407(한꺼번에는 아무것도 지우지 않고 `ids`)

## 회원

### GET `/api/v1/users/me/suspension` — 내 정지

- 정지 중이면 200 `{ type, endsAt, reason, supportEmail }`, 아니면 204
- 관리자 계정은 늘 204

### 읽기 전용 정지 회원의 쓰기 요청

- 허용 목록(research R2) 밖의 쓰기 요청은 403 A406. 허용 목록은 지금처럼 된다
- POST `/api/v1/users/me/withdrawal` (요청 `{ password, confirmation }`, 018 2026-12-06): 영구 정지면 409 A407 (읽기 전용·접속 차단 모두. 접속 차단은 세션이 없어 실제로는 읽기 전용만). 확인 문구·비밀번호를 비교하기 전에 본다(plan P11). 이미 탈퇴했으면 지금처럼 처음 시각으로 200. 기간 정지는 018대로(틀리면 V001)
- POST `/api/v1/users/me/social-accounts/{provider}/link`·`/{provider}/complete`(010 연결, 설정 화면): 허용 목록 밖이라 403 A406. DELETE `/{provider}`(해제)는 된다

### POST `/api/v1/auth/login` (기존, 응답이 늘어남)

- 비밀번호가 맞고 접속 차단 정지 중이면 401 A405. 틀리면 지금처럼 A006

### GET `/api/v1/auth/oauth/{provider}/callback` (기존, 갈 곳이 늘어남)

| 경우 | 갈 곳 | 접속 이력 |
|---|---|---|
| 연결된 회원이 접속 차단 정지 중 | `/sign-in?oauthError=suspended&suspendedUntil=<ISO>` (영구면 `suspendedUntil` 없음). 프론트 `/sign-in`이 같은 쿼리로 랜딩 `/`에 보낸다(020) | 실패 A405 |
| 설정 화면 연결(010 US5)인데 그 회원이 정지 중 | 시작 POST가 A406이라 제공자로 가지 않는다. 정지 전에 시작했으면 `/settings?socialLink=confirm…`으로 돌아오고 마침 POST가 A406 | 없음 |
| 연결된 회원이 읽기 전용 정지 중 | 지금처럼 로그인 (`/auth/oauth/done`) | 성공 |

### POST `/api/v1/auth/oauth/link` (019 연동, 기존)

- 비밀번호가 맞고 대상 회원이 접속 차단 정지면 401 A405, 읽기 전용 정지면 403 A406. 연결하지 않고 토큰을 주지 않는다. 실패 기록은 지운다

### POST `/api/v1/auth/recovery` (018 복구, 기존)

- 복구한 뒤 접속 차단 정지 중이면 토큰 대신 401 A405 (복구는 된 채로)

### STOMP

- CONNECT: 접속 차단 정지면 거절(018과 같이 A002)
- SEND: 읽기 전용 정지면 거절(A406). SUBSCRIBE는 된다

## 메일 (커밋 뒤, 실패해도 되돌리지 않음)

| 종류 | 제목 | 내용 |
|---|---|---|
| `ACCOUNT_SUSPENDED` | [moa] 계정 이용이 정지됐어요 | 종류와 뜻, 시작·끝 시각(영구: "해제될 때까지", Asia/Seoul), 사유, 문의: 운영 이메일 |
| `ACCOUNT_SUSPENSION_RELEASED` | [moa] 계정 정지가 풀렸어요 | 푼 시각, 문의: 운영 이메일 |

받는 주소: 회원 이메일 → 먼저 연결한 소셜 이메일 → 보내지 않음 (018 FR-024와 같다)
