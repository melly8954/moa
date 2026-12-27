# Contract: 길드 REST API

모두 `/api/v1` 아래다. "누구나"(길드 찾기, 공개·승인 길드 상세)는 로그인 없이 부르고, 나머지는 로그인해야 한다(401 A001). 관리자·운영자 계정은 만들기, 가입, 신청, 초대 수락, 내 길드에서 403 A604다 (FR-023). 요청·응답 전체는 local 프로필의 `/v3/api-docs`가 기준이다.

회원은 `{userId, displayName}`으로 나간다(로그인 아이디 없음, FR-024). 시각은 OffsetDateTime이다.

## 응답 모양

- **GuildSummary**: id, name, description, gameCode, joinPolicy, memberCount, capacity, owner, createdAt
- **GuildDetail**: GuildSummary 전부 +
  - members: `[{userId, displayName, role, joinedAt}]` 역할(길드장, 운영진, 길드원) 다음 들어온 순
  - channels: `[{id, name}]` 순서대로. 길드원에게만 싣는다(아니면 빈 목록)
  - me: `{relation: NONE|MEMBER|MANAGER|OWNER|PENDING|BANNED, joinRequestId?}`
  - pendingRequestCount: 길드장·운영진에게만 수, 아니면 null
- **GuildMessage**: id, channelId, type, sender, content, systemEvent, subject, sentAt

## 길드

| 호출 | 누가 | 성공 | 오류 | AC |
|---|---|---|---|---|
| `GET /guilds?name&gameCode&page=0&size=20` | 누구나 | 200 `PageResponse<GuildSummary>`. OPEN·APPROVAL만 member_count 내림차순, id 내림차순 | V001 | US2-AC1, US2-AC2 |
| `POST /guilds` `{name, description, gameCode?, joinPolicy}` | 회원 | 201 GuildDetail. 만든 회원이 OWNER, "일반" 채널 | V001, B601 (이름 겹침), B603 (5개 상한), A604 | US1-AC1~AC5 |
| `GET /guilds/{id}` | 누구나. INVITE_ONLY는 길드원만 | 200 GuildDetail | R001 | US2-AC7, US2-AC8 |
| `PUT /guilds/{id}` `{name, description, gameCode?, joinPolicy}` | 길드장 | 200 GuildDetail. APPROVAL에서 바뀌면 대기 신청 CANCELLED | A601, V001, B601 | US6-AC1, US6-AC6 |
| `DELETE /guilds/{id}` | 길드장 | 204. 소프트 삭제, 신청 CANCELLED, 초대 CANCELLED | A601 | US6-AC5 |
| `GET /guilds/me` | 회원 | 200 `{guilds: [GuildSummary + myRole], joinRequests: [{joinRequestId, guild: {id, name}, appliedAt}], invitations: [{invitationId, guild: {id, name, gameCode}, inviter, invitedAt, expiresAt}]}` | A604 | US7-AC1, US4-AC1, US4-AC7 |

## 길드원

| 호출 | 누가 | 성공 | 오류 | AC |
|---|---|---|---|---|
| `POST /guilds/{id}/members` | OPEN 길드의 비길드원 | 200 GuildDetail | R001 (INVITE_ONLY), B606 (APPROVAL), B604, B605, B602, B603, A604 | US2-AC3, US2-AC5, US2-AC6 |
| `DELETE /guilds/{id}/members/me` | 길드원 | 204. 혼자인 길드장이면 해산 | A603, B611 (다른 길드원이 있는 길드장) | US7-AC2~AC4 |
| `DELETE /guilds/{id}/members/{userId}` | 길드장·운영진 | 204. tb_guild_ban에 넣음 | A602, A605 (운영진이 운영진·길드장을), B616 (자기 자신), R001 (길드원 아님) | US5-AC4, US5-AC6 |
| `PUT /guilds/{id}/members/{userId}/role` `{role: MANAGER\|MEMBER}` | 길드장 | 200 GuildDetail | A601, R001, B616 (자기 자신) | US5-AC3 |
| `POST /guilds/{id}/owner` `{userId}` | 길드장 | 200 GuildDetail. 그 회원이 OWNER, 나는 MANAGER | A601, R001, B616 | US5-AC5 |

멤버가 되는 길(가입, 승인, 초대 수락)의 순서: 길드 락 → 회원 행 락(5개 상한) → 해산, 참가 제한(초대 수락은 건너뜀), 이미 길드원, 정원, 5개 상한 순서로 확인 → 길드원 행, member_count + 1 → 그 길드의 대기 신청 CANCELLED, 그 길드의 대기 초대 CANCELLED(수락한 것은 ACCEPTED) → JOINED 안내 → 커밋 뒤 실시간.

## 가입 신청

| 호출 | 누가 | 성공 | 오류 | AC |
|---|---|---|---|---|
| `POST /guilds/{id}/join-requests` `{message}` | APPROVAL 길드의 비길드원 | 201 `{joinRequestId}`. 길드장·운영진에게 `GUILD_APPLIED` | R001 (INVITE_ONLY), B606 (OPEN), B604, B605, B602, B607, B608, V001 | US2-AC4~AC6 |
| `GET /guilds/{id}/join-requests` | 길드장·운영진 | 200 `[{joinRequestId, user, message, appliedAt}]` 신청순 | A602 | US5-AC1 |
| `POST /guilds/{id}/join-requests/{rid}/approve` | 길드장·운영진 | 200 GuildDetail. `GUILD_APPROVED` | A602, R001 (대기 아님), B602, B603 (신청자가 5개), B604 | US5-AC2 |
| `POST /guilds/{id}/join-requests/{rid}/reject` | 길드장·운영진 | 204. `GUILD_REJECTED` | A602, R001 | US5-AC2 |
| `DELETE /guilds/{id}/join-requests/me` | 신청자 | 204 | R001 | US2-AC4 |

## 초대

| 호출 | 누가 | 성공 | 오류 | AC |
|---|---|---|---|---|
| `POST /guilds/{id}/invitations` `{userId}` | 길드장·운영진 | 201 `{invitationId}`. `GUILD_INVITED` | A602, R001 (없는·탈퇴·ADMIN 회원), B610 (이미 길드원이거나 대기 초대), B618 (24시간 안에 거절) | US4-AC1, US4-AC4, US4-AC5, US4-AC9 |
| `POST /guilds/invitations/{iid}/accept` | 받은 회원 | 200 GuildDetail. 참가 제한을 지운다 | R001 (없거나 남의 초대), B609 (끝남·만료·해산), B602, B603, B604, A604 | US4-AC2, US4-AC6~AC8 |
| `POST /guilds/invitations/{iid}/decline` | 받은 회원 | 204 | R001, B609 | US4-AC3, US4-AC8 |

## 채널과 채팅

| 호출 | 누가 | 성공 | 오류 | AC |
|---|---|---|---|---|
| `POST /guilds/{id}/channels` `{name}` | 길드장·운영진 | 201 `{id, name}` | A602, V001, B612 (20개), B613 (이름 겹침) | US6-AC2, US6-AC3 |
| `PUT /guilds/{id}/channels/{cid}` `{name}` | 길드장·운영진 | 200 `{id, name}` | A602, R001, V001, B613 | US6-AC4 |
| `DELETE /guilds/{id}/channels/{cid}` | 길드장·운영진 | 204. 소프트 삭제 | A602, R001, B614 (마지막 채널) | US6-AC4 |
| `GET /guilds/{id}/channels/{cid}/messages?before&after&size=50` | 길드원 | 200 `{items: [GuildMessage], hasMore}` 오래된 것부터 | A603, R001 (지운 채널), V001 | US3-AC2, US3-AC4, US3-AC7 |
| `POST /guilds/{id}/channels/{cid}/messages` `{content}` | 길드원 | 201 GuildMessage. 커밋 뒤 `/topic/guilds/{id}` | A603, R001, V001 (빈 값, 1000자 넘음), B617 (5초에 5개 넘음) | US3-AC1, US3-AC5, US3-AC8 |

## 오류 코드

A1xx는 파티(008)가 쓰므로 길드의 권한 오류는 B6xx와 같은 6번대(A6xx)를 쓴다.

| 코드 | 상태 | 뜻 |
|---|---|---|
| A601 | 403 | 길드장만 할 수 있다 |
| A602 | 403 | 길드장·운영진만 할 수 있다 |
| A603 | 403 | 길드원만 할 수 있다 |
| A604 | 403 | 관리자 계정은 길드를 쓸 수 없다 |
| A605 | 403 | 그 길드원에게는 할 수 없다 (운영진이 운영진·길드장을 내보냄) |
| B601 | 409 | 이미 쓰는 길드 이름이다 |
| B602 | 409 | 길드 정원이 찼다 |
| B603 | 409 | 길드는 5개까지 들 수 있다 |
| B604 | 409 | 이미 이 길드의 길드원이다 |
| B605 | 409 | 이 길드에는 들어올 수 없다 (내보내짐) |
| B606 | 409 | 이 참가 방식으로는 들어올 수 없다 |
| B607 | 409 | 이미 대기 중인 신청이 있다 |
| B608 | 409 | 거절된 날에는 다시 신청할 수 없다 |
| B609 | 404 | 유효하지 않은 초대다 |
| B610 | 409 | 이미 길드원이거나 초대를 받은 회원이다 |
| B611 | 409 | 길드장을 넘긴 뒤 나갈 수 있다 |
| B612 | 409 | 채널은 20개까지다 |
| B613 | 409 | 이미 있는 채널 이름이다 |
| B614 | 409 | 마지막 채널은 지울 수 없다 |
| B616 | 409 | 자기 자신에게는 할 수 없다 |
| B617 | 429 | 메시지를 너무 빨리 보내고 있다. 한 길드에 5초 동안 5개까지다 (채널 합쳐) |
| B618 | 409 | 지금은 이 회원을 초대할 수 없다. 받은 회원이 24시간 안에 이 길드의 초대를 거절했다. 문구에 거절했다는 말을 넣지 않는다 |
