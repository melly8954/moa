# Contract: 파티 REST API

모두 `/api/v1` 아래에 있다. 아래 표에서 "누구나"인 것(모집 페이지 목록, 파티 상세, 초대 미리보기)은 로그인 없이 부를 수 있고, 나머지는 로그인해야 한다(없으면 401 A001). 관리자·운영자 계정(`ADMIN`)은 파티 만들기, 참가, 신청, 초대 입장, 내 파티를 부르면 403 A103이다 (spec.md FR-012, research.md R14). 요청·응답 전체는 구현 뒤 local 프로필의 `/v3/api-docs`가 기준이다. 여기에는 경로, 누가 부르는지, 성공 응답, 오류 코드, AC와의 대응만 적는다.

회원은 응답에서 늘 `{ userId, displayName }`으로 나간다. 로그인 아이디는 싣지 않는다 (FR-027). 시각은 `ApiTimes.of`의 OffsetDateTime이다.

## 응답 모양

- **PartySummary**(모집 페이지 카드)
  - id, gameCode, modeCode, title, joinPolicy
  - memberCount, capacity
  - openPositions: `[{positionCode, remaining}]`
  - tierMinCode, tierMaxCode
  - host: `{userId, displayName}`
  - createdAt
- **PartyDetail**
  - PartySummary의 항목 전부
  - description, status, closedByHost, positionEnabled
  - positions: `[{positionCode, slots, filled}]`
  - members: `[{userId, displayName, role, positionCode, tierCode, joinedAt}]`
  - me: `{relation: NONE|MEMBER|HOST|PENDING|BANNED, joinRequestId?}`
  - invite: `{code, url}`. 방장에게만 싣는다 (US4-AC1, 2026-12-27). `url`은 화면 경로 `/invite/{code}`이고 앞의 주소는 화면이 붙인다. 화면은 `url`만 보이고 `code`를 따로 보이지 않는다
- **InvitePreview**
  - id, gameCode, modeCode, title, host, memberCount, capacity
  - positions
  - me.relation, joinable, reasonCode
  - reasonCode는 들어올 수 없는 이유의 오류 코드다. B104(참가 제한), B103(이미 파티에 속함), B101(정원 참), B102(마감) 순서로 보고 처음 걸린 것 하나를 싣는다. 들어올 수 있으면 null이고 joinable이 true다. 로그인하지 않았으면 B104·B103은 보지 않는다

## 모집 페이지와 파티

| 호출 | 누가 | 성공 | 오류 | AC |
|---|---|---|---|---|
| `GET /parties?gameCode&modeCode&page=0&size=20` | 누구나 | 200 `PageResponse<PartySummary>`. `RECRUITING`이고 `OPEN`·`APPROVAL`인 것만 최신순 | V001 (모드만 있고 게임이 없음) | US2-AC1, US2-AC2, FR-004 |
| `POST /parties` | 파티에 속하지 않은 회원 | 201 PartyDetail. 만든 회원이 HOST | V001 (칸 검증, 목록에 없는 코드, 포지션 없는 게임에 포지션, 자리 합이 2~10을 벗어남), B103 | US1-AC1~AC3, US10-AC1~AC4, US3-AC6 |
| `GET /parties/{id}` | 누구나. PRIVATE는 멤버만 | 200 PartyDetail | R001 (없음, 해산, 멤버가 아닌 회원의 PRIVATE) | US2-AC3~AC5, FR-014 |
| `PUT /parties/{id}` | 방장 | 200 PartyDetail. 게임, 모드, 제목, 소개, 인원, 포지션, 티어 | A101, V001, B109 (인원이 지금보다 작음), B110 (차지된 포지션 빼기·줄이기), B111 (멤버가 있는 포지션 파티의 게임 바꾸기) | US7-AC1, US10-AC10 |
| `PUT /parties/{id}/join-policy` `{joinPolicy}` | 방장 | 200 PartyDetail. APPROVAL에서 바뀌면 대기 신청을 CANCELLED로 | A101 | US7-AC2~AC4 |
| `POST /parties/{id}/close` | 방장 | 200 PartyDetail. CLOSED, closedByHost=true | A101 | US7-AC6 |
| `POST /parties/{id}/reopen` | 방장 | 200 PartyDetail. RECRUITING | A101, B101 (정원 참) | US7-AC6 |
| `POST /parties/{id}/invite-code` | 방장 | 200 `{code, url}`. 이전 링크는 못 쓴다 | A101 | US7-AC7 |
| `DELETE /parties/{id}` | 방장 | 204. 해산 | A101 | US7-AC8 |

만들기·고치기 요청의 칸

- `gameCode`, `title`(1~50자)은 꼭 있다. `description`은 0~1000자이고 비우면 빈 문자열로 저장한다. `modeCode`, `tierMinCode`, `tierMaxCode`는 선택이다
- 코드는 그 게임의 사용 중인 공통코드(`GAME`, `<게임>_MODE`·`_POSITION`·`_TIER`)에 있어야 한다. 없거나 꺼진 그룹은 빈 목록으로 본다. 고치기에서 게임을 바꾸지 않으면 그 게임이 꺼져 있어도 그대로 둔다
- `positions: [{positionCode, slots}]`와 `hostPositionCode`
  - `positions`가 비었으면 포지션 조건이 없다. 이때 `capacity`(2~10)가 꼭 있고 `hostPositionCode`는 보내지 않는다
  - `positions`가 있으면 `hostPositionCode`가 꼭 있다. `hostPositionCode`가 `positions`에 없으면 그 포지션에 1자리를 더한다(롤은 모집할 포지션만 보낸다). `capacity`는 쓰지 않고 자리의 합(방장 포함)으로 정한다. 합이 2~10을 벗어나면 V001(`positions`)이다
  - 롤은 자리가 늘 1이다. 같은 포지션을 두 번 보내면 V001이다
- 고치기에서 포지션을 끄거나 켜서 멤버(방장 제외)의 포지션이 맞지 않게 되면 B110이다. 방장의 포지션은 `hostPositionCode`로 바뀐다
- 고치기에서 인원을 지금 인원과 같게 하면 자동 마감하고, 자리가 늘면 방장이 직접 마감한 경우가 아닐 때 다시 모집한다

## 참가와 나가기

| 호출 | 누가 | 성공 | 오류 | AC |
|---|---|---|---|---|
| `POST /parties/{id}/members` `{positionCode?, tierCode?}` | OPEN 파티의 비멤버 | 200 PartyDetail | B101 (정원 참), B102 (마감), B103 (이미 이 파티나 다른 파티에 속함), B104 (참가 제한), B105 (포지션 참), B106 (포지션 안 고름), B112 (APPROVAL 파티), R001 (없음, 해산, PRIVATE 파티), V001 (그 게임에 없는 tierCode) | US3-AC1~AC6, US10-AC5~AC8 |
| `GET /parties/invites/{code}` | 누구나 | 200 InvitePreview | B107 (없는 코드, 바뀐 코드, 해산) | 화면 "초대 입장 화면" |
| `POST /parties/invites/{code}/members` `{positionCode?, tierCode?}` | 비멤버 | 200 PartyDetail. 방식과 상관없이 바로 멤버. 그 회원의 대기 신청은 모두 CANCELLED | B107, B101, B102, B103, B104, B105, B106, V001 (그 게임에 없는 tierCode) | US4-AC2~AC7 |
| `DELETE /parties/{id}/members/me` | 멤버 | 204. 방장이면 다음 방장으로 넘김. 마지막이면 해산 | A102 | US6-AC1~AC5 |
| `DELETE /parties/{id}/members/{userId}` | 방장 | 204. tb_party_ban에 KICKED | A101, R001 (멤버 아님), B113 (자기 자신) | US7-AC5 |

- 참가·초대 입장·신청의 본문은 조건이 없는 파티면 비워 보내도 된다
- 초대 링크 끝의 값(`code`)은 대소문자를 가리지 않는다 (대문자로 바꿔 찾는다). 화면에 값을 입력받는 칸은 없다 (2026-12-27)
- `tierCode`는 선택이고, 보내면 그 파티 게임의 `<게임>_TIER` 코드여야 한다(아니면 V001). 티어 범위 밖이어도 막지 않는다 (FR-024)
- 멤버가 아닌 회원에게 PRIVATE 파티는 없는 파티다 (FR-014). 그래서 PRIVATE 파티에 참가·신청하면 B112가 아니라 R001이다

멤버가 되는 모든 길(참가, 승인, 초대 입장)에서 처리 순서는 같다.

1. 파티 락을 잡는다.
2. 해산, 참가 제한, 이미 속함, 정원, 마감, 포지션 순서로 확인한다.
   - 정원을 마감보다 먼저 본다. 정원이 차면 자동으로 CLOSED가 되므로, 순서가 반대면 꽉 찬 파티에서 B101 대신 B102가 나간다 (US3-AC3)
   - 방장의 승인은 마감을 확인하지 않는다. 마감 중에도 자리가 있으면 승인할 수 있다 (FR-008)
   - 승인 신청을 받을 때(`POST /parties/{id}/join-requests`)도 정원, 마감 순서로 확인한다
3. 멤버 행을 넣는다.
4. 나머지 대기 신청을 CANCELLED로 바꾼다.
5. 정원이 차면 CLOSED로 바꾼다.
6. 안내 메시지(JOINED)를 남긴다.
7. 커밋한 뒤 실시간 알림을 보낸다.

## 승인 신청

| 호출 | 누가 | 성공 | 오류 | AC |
|---|---|---|---|---|
| `POST /parties/{id}/join-requests` `{positionCode?, tierCode?}` | APPROVAL 파티의 비멤버 | 201 `{joinRequestId}` PENDING | B101, B102, B103 (다른 파티에 속함), B104, B105, B106, B108 (이미 대기 중), B112 (OPEN 파티), R001 (없음, 해산, PRIVATE 파티), V001 (그 게임에 없는 tierCode) | US5-AC1, US5-AC7 |
| `GET /parties/{id}/join-requests` | 방장 | 200 `[{joinRequestId, user, positionCode, tierCode, appliedAt}]` 대기 중만 신청순 | A101 | US5-AC2, US5-AC8 |
| `POST /parties/{id}/join-requests/{joinRequestId}/approve` | 방장 | 200 PartyDetail | A101, B101, B105, B103 (신청자가 그사이 다른 파티에 들어감), R001 (대기 중이 아님), A103 (신청자가 관리자 계정) | US5-AC3, US5-AC5 |
| `POST /parties/{id}/join-requests/{joinRequestId}/reject` | 방장 | 204. tb_party_ban에 REJECTED | A101, R001 | US5-AC4 |
| `DELETE /parties/{id}/join-requests/me` | 신청자 | 204. CANCELLED | R001 (대기 신청 없음) | US5-AC6 |

## 내 파티

| 호출 | 누가 | 성공 | AC |
|---|---|---|---|
| `GET /parties/me` | 회원 | 200 `{party: PartySummary + myRole \| null, joinRequests: [{joinRequestId, party: {id, title, gameCode}, positionCode, appliedAt}], invitations: [{invitationId, party: {id, title, gameCode, positionEnabled}, inviter: {userId, displayName}, invitedAt, expiresAt}]}`. invitations는 대기 중이고 24시간이 안 지난 것만 받은 순 | US8-AC1, US8-AC2, US3-AC7, US11-AC1, US11-AC8 |

## 회원 초대 (US11)

| 호출 | 누가 | 성공 | 오류 | AC |
|---|---|---|---|---|
| `GET /members/search?nickname&page=0&size=20` | 회원 | 200 `PageResponse<{userId, nickname, tag, avatarKey}>`. 닉네임이 그 글자로 시작하는 회원, 닉네임·태그순. 나, `ADMIN`, 탈퇴한 회원은 빠진다 | V001 (닉네임이 비었거나 20자 넘음) | US11-AC1, US11-AC9, FR-033 |
| `POST /parties/{id}/invitations` `{userId}` | 방장. 공개 파티면 멤버도 | 201 `{invitationId}` PENDING. 받은 회원에게 `PARTY_INVITED` | A102, A101 (승인·비공개 파티의 방장 아닌 멤버), R001 (해산, 없는 회원, 탈퇴, `ADMIN`), B114 (이미 멤버이거나 대기 초대가 있음), B104 (참가 제한), B115 (그 회원이 24시간 안에 이 파티의 초대를 거절함) | US11-AC1, US11-AC4, US11-AC5, US11-AC9, US11-AC11, US11-AC13 |
| `GET /parties/invitations/{invitationId}` | 받은 회원 | 200 PartyDetail. 비멤버로 본 모양(invite 없음). 비공개 파티도 본다 | R001 (없거나 남의 초대), B107 | US11-AC7 |
| `POST /parties/invitations/{invitationId}/accept` `{positionCode?, tierCode?}` | 받은 회원 | 200 PartyDetail. 방식과 상관없이 바로 멤버. 대기 신청과 다른 받은 초대는 CANCELLED | R001 (없거나 남의 초대), B107 (끝났거나 24시간 지났거나 해산, 방장 아닌 멤버의 초대인데 파티가 공개가 아님), B101, B102, B103, B104, B105, B106, V001, A103 | US11-AC2, US11-AC6~AC8, US11-AC10, US11-AC12 |
| `POST /parties/invitations/{invitationId}/decline` | 받은 회원 | 204. DECLINED | R001, B107 | US11-AC3, US11-AC10 |

- 수락은 "멤버가 되는 모든 길"의 하나다. 순서는 초대 링크 입장과 같다 (4번에서 받은 초대도 CANCELLED)
- 받은 초대 목록은 `GET /parties/me`의 `invitations`로 나간다

## 채팅

| 호출 | 누가 | 성공 | 오류 | AC |
|---|---|---|---|---|
| `GET /parties/{id}/messages?before={id}&size=50` | 멤버 | 200 `{items: [Message], hasMore}`. 오래된 것부터. `before`도 `after`도 없으면 마지막 `size`개 | A102, R001 (해산), V001 (`before`와 `after`를 함께 줌) | US9-AC2, US9-AC4, US9-AC6 |
| `GET /parties/{id}/messages?after={id}` | 멤버 | 200 `{items, hasMore}`. 그 id 뒤의 것 (다시 연결된 뒤) | A102 | FR-018 |
| `POST /parties/{id}/messages` `{content}` | 멤버 | 201 Message. 커밋 뒤 `/topic/parties/{id}`로 보낸다 | A102, V001 (빈 값, 500자 넘음), R001, B116 (5초에 5개 넘음) | US9-AC1, US9-AC5, US9-AC10 |

`size`는 1~100이고 기본 50이다. `hasMore`는 그 방향(`before`면 더 오래된 쪽, `after`면 더 새 쪽)으로 더 있는지다.

Message의 항목은 id, type(`CHAT`·`SYSTEM`), sender(`{userId, displayName}`), content, systemEvent, subject(`{userId, displayName}`), sentAt이다.

## 오류 코드

`ErrorCode`에 더한다. 화면 문구는 `messages/ko.json` `errors`에 더한다 (research.md R9).

| 코드 | 상태 | 뜻 |
|---|---|---|
| A101 | 403 | 방장만 할 수 있다 |
| A102 | 403 | 파티 멤버만 할 수 있다 |
| A103 | 403 | 관리자·운영자 계정은 파티를 쓸 수 없다 (FR-012) |
| B101 | 409 | 정원이 찼다 |
| B102 | 409 | 모집이 마감됐다 |
| B103 | 409 | 이미 파티에 속해 있다 (이 파티든 다른 파티든) |
| B104 | 409 | 이 파티에는 들어올 수 없다 (내보내짐, 거절됨) |
| B105 | 409 | 그 포지션은 자리가 찼다. `details.openPositions`에 남은 포지션 |
| B106 | 400 | 포지션을 골라야 한다 |
| B107 | 404 | 유효하지 않은 초대다 |
| B108 | 409 | 이미 대기 중인 신청이 있다 |
| B109 | 409 | 모집 인원을 지금 인원보다 작게 할 수 없다 |
| B110 | 409 | 멤버가 있는 포지션은 빼거나 줄일 수 없다 |
| B111 | 409 | 멤버가 있는 포지션 파티는 게임을 바꿀 수 없다 |
| B112 | 409 | 이 참가 방식으로는 들어올 수 없다 (OPEN이 아닌데 참가, APPROVAL이 아닌데 신청) |
| B113 | 409 | 자기 자신을 내보낼 수 없다 |
| B114 | 409 | 이미 이 파티의 멤버이거나 대기 중인 초대가 있는 회원이다 (US11-AC4) |
| B115 | 409 | 지금은 이 회원을 초대할 수 없다. 받은 회원이 24시간 안에 이 파티의 초대를 거절했다. 문구에는 거절했다는 말을 넣지 않는다 (US11-AC13) |
| B116 | 429 | 메시지를 너무 빨리 보내고 있다. 같은 파티에 5초 동안 5개까지다 (US9-AC10) |

US1-AC3·US9-AC5처럼 칸이 잘못된 경우는 기존 V001에 `errors[]`(칸별 이유)를 붙여 알린다.
