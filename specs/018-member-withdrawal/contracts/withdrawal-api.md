# Contract: 탈퇴·복구 API (018)

오류 응답 형식은 골격 `ErrorResponse`를 따른다. 근거는 [research.md](../research.md) R2·R4·R5, 상태는 [data-model.md](../data-model.md).

## 오류 코드 (`ErrorCode`에 더함, 번호는 구현 때 다시 확인)

| 코드 | 이름 | HTTP | 언제 |
|---|---|---|---|
| A401 | `ACCOUNT_WITHDRAWN` | 401 | 본인 확인에 성공했지만 유예 중 (FR-010). 복구 쿠키가 함께 온다 |
| A402 | `ACCOUNT_PURGE_PENDING` | 401 | 유예가 끝나고 파기 전 (FR-012). 복구할 수 없다 |
| A403 | `RECOVERY_NOT_AVAILABLE` | 400 | 복구 쿠키가 없거나, 만료·위조이거나, 지금 상태와 다름 (US2-AC10) |

이미 있는 것: A001, A002, A003, A006, A007, A201, V001.

## POST `/api/v1/users/me/withdrawal` — 탈퇴

- 로그인 필요. 요청 `{ "password": "string | null", "confirmation": "탈퇴하겠습니다" }` (2026-12-06, 전에는 `nickname`). `password`는 비밀번호가 있는 계정만 보낸다
- 200 `{ "purgeAt": "2026-12-25T10:00:00+09:00" }`. 리프레시 쿠키를 지운다 (US1-AC5)
- 그 회원의 푸시 구독을 모두 지운다 (US1-AC11)
- 403 A201 관리자 계정 (US1-AC10)
- 400 V001(칸 `confirmation`) 확인 문구가 다름, (칸 `password`) 비밀번호가 있는 계정의 비밀번호가 비었거나 틀림. 둘 다면 칸 오류 두 개 (US1-AC4)
- 이미 탈퇴한 요청이 겹치면 처음 시각으로 200

## 탈퇴한 뒤의 모든 API

- 탈퇴 전에 받은 액세스 토큰: 로그인이 필요한 API는 401 A002. 로그인 없이 되는 API는 로그인하지 않은 것으로 답한다 (US1-AC6)
- `POST /api/v1/auth/token/refresh`: 401 A003
- 웹소켓 `CONNECT`: 거절. 열린 연결은 닫힌다

## POST `/api/v1/auth/login` — 로그인 (기존, 응답이 늘어남)

| 상황 | 응답 |
|---|---|
| 아이디·비밀번호가 틀림 (탈퇴했어도) | 401 A006, 쿠키 없음 (US2-AC3) |
| 맞음, 잠김 (탈퇴했어도) | 401 A007, 쿠키 없음 (US2-AC8) |
| 맞음, 유예 중 | 401 A401, `withdrawal_recovery` 쿠키 (US2-AC2) |
| 맞음, 파기 대기 | 401 A402 (US2-AC9) |

## GET `/api/v1/auth/oauth/{provider}/callback` — 소셜 콜백 (기존, 갈 곳이 늘어남)

| 상황 | 이동 |
|---|---|
| 연결된 회원, 잠김 | 지금처럼 `/sign-in?oauthError=locked` |
| 연결된 회원, 유예 중 | `withdrawal_recovery` 쿠키 + `/sign-in/recover` (`next`가 있으면 붙임) (US2-AC1) |
| 연결된 회원, 파기 대기 | `/sign-in?oauthError=purgePending` (US2-AC9) |

## GET `/api/v1/auth/recovery` — 복구 안내

- 로그인 없이 부른다. 복구 쿠키로 확인한다
- 200 `{ "purgeAt": "…" }`
- 400 A403 쿠키 없음·만료·위조, 이미 복구됨, 다시 탈퇴함
- 401 A402 유예가 지남 (POST와 같다)

## POST `/api/v1/auth/recovery` — 복구

- 로그인 없이 부른다. 본문 없음. 복구 쿠키로 확인한다
- 200 로그인과 같은 토큰 응답. 리프레시 쿠키를 쓰고 복구 쿠키를 지운다 (US2-AC4)
- 400 A403 쿠키 없음·만료·위조, 이미 복구됨, 다시 탈퇴함 (US2-AC10)
- 401 A007 잠김, 401 A402 유예가 지남

## 관리자 API (코드는 바뀌지 않음)

- 계정 만들기: 유예 중·파기 대기인 회원의 아이디는 지금처럼 409 R002 (US2-AC12)
- 사용자 관리 목록·하나 조회·바꾸기·지우기: 유예 중·파기 대기인 회원은 없는 사용자다(목록에 없음, 404 R001). 복구하면 다시 나온다 (US1-AC13)
- 파기 이력 목록: 대상 종류 `MEMBER`가 늘어난다. 스스로 탈퇴한 회원과 관리자가 지운 회원이 같은 종류다

## 개인 알림 (007 `NotificationApplication.notify`)

- 유예 중인 회원이면 저장하지 않고 null을 돌려준다. 실시간·푸시도 없다 (US1-AC12)

## 접속 이력

- A401·A402는 실패, 복구는 성공으로 남는다

---

# 2026-12-05 더함: 관리자가 지운 회원 (US5, FR-023~FR-029)

근거는 [research.md](../research.md) R14~R19. `002-admin-users` API에 더하기만 한다(haily 승인).

## 오류 코드 (더함)

| 코드 | 이름 | HTTP | 언제 |
|---|---|---|---|
| A404 | `ACCOUNT_DELETED_BY_ADMIN` | 401 | 관리자가 지운 지 30일이 안 된 계정(스스로 탈퇴하지 않음)으로 본인 확인에 성공함. `details.supportEmail`(없으면 빠짐) |
| B401 | `ADMIN_RESTORE_NOT_AVAILABLE` | 409 | 지운 지 30일이 지남, 관리자 계정 |

그대로 쓰는 것: V001(칸 `reason`), R001, B508(019, 아이디를 새 계정이 씀), A005, B001.

## DELETE `/api/v1/admin/users/{id}` — 지우기 (기존, 본문이 생김)

- 요청 `{ "reason": "string" }` — 앞뒤 공백을 뺀 2~200자. 없거나 어긋나면 400 V001(칸 `reason`) (US5-AC1)
- 204 (지금과 같음). 저장된 뒤 받는 주소가 있으면 알림 메일 (US5-AC2~AC5)
- 그 밖의 오류는 지금과 같다(R001, A005, B001)

## POST `/api/v1/admin/users/bulk-delete` — 한꺼번에 지우기 (기존, 칸이 늘어남)

- 요청 `{ "ids": [1, 2], "reason": "string" }`. 사유 규칙은 위와 같다. 모두에게 같은 사유 (US5-AC13)
- 204. 회원마다 받는 주소가 있으면 메일 하나씩

## GET `/api/v1/admin/users` — 목록 (기존, 조건이 늘어남)

- `deleted=true`면 관리자가 지우고 파기되지 않은 계정만, `deletedAt` 최신 순 (US5-AC6). 없으면 지금과 같다
- 2026-12-27 (US6, FR-031): `deleted=true`는 "파기 예정 계정"이다. 스스로 탈퇴하고 파기되지 않은 회원도 함께, 요청 시각(`withdrawnAt` 또는 `deletedAt`) 최신 순. 선택 `pending=WITHDRAWAL|DELETION`(탈퇴 예정만 / 지운 계정만, 지운 관리자 계정 포함). `deleted`가 없으면 `pending`은 무시한다
- 2026-12-27 응답 칸 더함: `pendingStatus`(`WITHDRAWAL` 탈퇴 예정, `DELETION` 삭제 예정, `DELETED_NOT_PURGED` 관리자 계정 삭제됨·파기 안 함, 기본 목록은 null), `requestedAt`(탈퇴한 때 또는 지운 때), `withdrawnAt`. `purgeAt`은 관리자 계정이면 null, `restorable`은 탈퇴 예정이면 탈퇴한 지 30일 안
- 응답 항목에 칸을 더한다(기본 목록에서는 비어 있음): `deletedAt`, `deletedReason`, `purgeAt`, `restorable`(회원이고 30일 안)

## GET `/api/v1/admin/users/{id}` — 하나 (기존, 칸이 늘어남)

- `noticeChannel`: `MEMBER_EMAIL` | `SOCIAL_EMAIL` | `NONE`. 주소 원문은 없다. 지우기 확인 창이 `NONE`이면 "알림 메일을 보낼 주소가 없어요" (US5-AC4)
- 지운 계정을 열 때(`deleted=true` 목록에서): 위 지운 칸들

## POST `/api/v1/admin/users/{id}/restore` — 복구 (새)

- 권한은 지우기와 같다. 본문은 없어도 된다. 2026-12-13: 선택 본문 `{ "unlock": true }`면 관리자 잠금도 같은 트랜잭션에서 푼다(없거나 false면 잠금 그대로, 예전 호출과 같다) (US5-AC15)
- 200 그 계정(`UserAdminResponse`, 잠금을 풀었으면 `locked: false`). 사유는 비고, 저장된 뒤 받는 주소가 있으면 "계정이 복구됐어요" 메일. 잠금이 남으면 메일 종류가 `ACCOUNT_RESTORED_STILL_LOCKED`다 (US5-AC7·AC15)
- 404 R001 지운 계정이 아님(지우지 않음, 파기됨, 없음)
- 409 B401 30일 지남, 관리자 계정 (US5-AC9) / 409 B508 같은 아이디의 계정이 있음 (US5-AC8)
- 2026-12-27 (US6-AC4~AC6, FR-032): 탈퇴 예정 회원이면 탈퇴 취소다. `withdrawn_at`을 비우고, `unlock`은 위와 같다. 메일은 `ACCOUNT_WITHDRAWAL_CANCELED_BY_ADMIN`(잠금이 남으면 `ACCOUNT_WITHDRAWAL_CANCELED_STILL_LOCKED`). 탈퇴한 지 30일 지남은 409 B401, 탈퇴 뒤 관리자가 지운 상태는 404 R001. B508은 없다. 작업 이력 `WITHDRAWAL_CANCEL`

## POST `/api/v1/auth/login` — 로그인 (기존, 응답이 늘어남)

| 상황 | 응답 |
|---|---|
| 지우지 않은 계정을 못 찾고, 같은 아이디의 관리자가 지운 지 30일이 안 된 계정(스스로 탈퇴하지 않음)이 있음, 비밀번호 맞음 | 401 A404 `details.supportEmail` (US5-AC10) |
| 같은 상황, 비밀번호 틀림 | 401 A006 (지금과 같음) |

## GET `/api/v1/auth/oauth/{provider}/callback` — 소셜 콜백 (기존, 갈 곳이 늘어남)

| 상황 | 이동 |
|---|---|
| 연결된 회원이 관리자가 지운 지 30일이 안 된 상태(스스로 탈퇴하지 않음). 30일이 지났으면 지금처럼 `emailInUse` | `/sign-in?oauthError=deletedByAdmin`. 접속 이력 A404 (US5-AC11). 지금은 A015 `emailInUse`로 갔다 |

## GET `/api/v1/auth/support-contact` — 운영 이메일 (새, 공개)

- 로그인 없이 부른다. 200 `{ "email": "help@moa.example" }`. 설정이 모두 비면 `{ "email": null }` (FR-025)

## 메일 (019 `AuthMailSender`에 더함)

| 종류 | 제목 | 본문에 담는 것 |
|---|---|---|
| `ACCOUNT_DELETED_BY_ADMIN` | [moa] 관리자가 계정을 탈퇴 처리했어요 | 탈퇴 처리 사실, 사유, 처리 시각, 완전 삭제 예정일(Asia/Seoul), (운영 이메일이 있으면) "완전 삭제 전까지는 운영 이메일로 문의하면 복구할 수 있습니다" |
| `ACCOUNT_RESTORED_BY_ADMIN` | [moa] 계정이 복구됐어요 | 복구 사실, 처리 시각, 다시 로그인할 수 있다는 것 |
| `ACCOUNT_RESTORED_STILL_LOCKED` (2026-12-13) | [moa] 계정이 복구됐어요 | 복구 사실, 처리 시각, "계정은 복구됐지만 아직 로그인이 제한돼 있습니다" (US5-AC15) |
| `ACCOUNT_WITHDRAWAL_CANCELED_BY_ADMIN` (2026-12-27) | [moa] 탈퇴 신청이 취소됐어요 | "moa 관리자가 회원님의 탈퇴 신청을 취소해 계정을 되돌렸습니다.", 처리 시각, "이제 전처럼 로그인할 수 있습니다.", (운영 이메일이 있으면) "직접 요청하지 않았다면 {운영 이메일}로 알려 주세요." (US6-AC4) |
| `ACCOUNT_WITHDRAWAL_CANCELED_STILL_LOCKED` (2026-12-27) | [moa] 탈퇴 신청이 취소됐어요 | 위와 같고 "계정은 되돌렸지만 아직 로그인이 제한돼 있습니다." (US6-AC5) |
| `SIGNUP_BLOCKED_DELETED_BY_ADMIN` (2026-12-13) | [moa] 관리자가 삭제한 계정의 이메일이에요 | 관리자가 삭제한 계정이라 새로 가입할 수 없다는 것, 완전 삭제 예정일(Asia/Seoul), (운영 이메일이 있으면) "이 날짜 전까지는 운영 이메일로 문의하면 계정을 복구할 수 있습니다". 사유는 없다. 019 코드 받기에서 보낸다(인증 행 `mail_kind = DELETED_BY_ADMIN`, V21) (US5-AC14) |

- 모든 계정 알림(위 넷과 021 정지·해제)은 운영 이메일이 있으면 본문 끝에 "문의: {운영 이메일}" 한 줄, 없으면 문의 줄을 뺀다 (2026-12-13, US5-AC16)
