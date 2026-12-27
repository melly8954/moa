# Contract: 파티 실시간 (STOMP)

서버가 브라우저에 먼저 알리는 길이다. 보내기는 모두 REST로 한다 ([party-api.md](./party-api.md), research.md R2).

## 연결

알림과 같은 연결 하나를 쓴다. 연결·인증·다시 잇기는 `007-notifications` contracts/realtime.md "연결"을 따른다 (research.md R1, R4).

- 주소 `ws(s)://<백엔드>/ws`(프론트 서버 환경 변수 `WS_URL`), CONNECT 헤더 `Authorization: Bearer <액세스 토큰>`
- 끊기면 `RealtimeProvider`가 5초 뒤 다시 잇는다. 파티 화면은 다시 이은 뒤 `GET /parties/{id}/messages?after={마지막 id}`로 빠진 메시지를 채우고 파티 화면을 다시 불러온다 (FR-018, research.md R5)

## 구독 주소

| 주소 | 누가 구독 | 받는 것 |
|---|---|---|
| `/topic/parties/{id}` | 그 파티의 지금 멤버. 아니면 ERROR 프레임 | 채팅 메시지, 파티 변화 |
| `/user/queue/parties` | 본인 | 나에게만 오는 일 (내보내짐, 방장에게 오는 신청 변화) |

- 경로 이름은 007 규칙(`/topic/<기능>`, `/user/queue/<기능>`)을 따른다
- 멤버가 아니게 된 회원(나감, 내보내짐)의 `/topic/parties/{id}` 구독은 서버가 끊는다
- 화면은 멤버일 때만 `/topic/parties/{id}`를 구독한다. 막힌 구독이 알림과 함께 쓰는 연결을 끊을 수 있기 때문이다 (research.md R3)

## 이벤트

모든 이벤트는 `{ type, partyId, payload, occurredAt }` 모양이다. 트랜잭션이 커밋된 뒤에만 보낸다.

| type | 주소 | payload | 화면이 할 일 | AC |
|---|---|---|---|---|
| `MESSAGE` | topic | Message ([party-api.md](./party-api.md) 채팅). 나간 회원의 LEFT 안내를 보낸 뒤 그 회원의 구독을 끊는다 | 채팅 끝에 붙인다 | US9-AC1, US9-AC3 |
| `MEMBERS_CHANGED` | topic | `{members, positions, memberCount, capacity, status, hostUserId}`. 들어옴, 나감(해산이 아닐 때), 내보냄, 정보 고치기 뒤 | 멤버 목록, 빈자리, 방장 표시를 바꾼다 | US9-AC7 |
| `PARTY_UPDATED` | topic | `{id, gameCode, modeCode, title, description, joinPolicy, status, closedByHost, capacity, memberCount, positionEnabled, tierMinCode, tierMaxCode, positions, openPositions}`. 정보 고치기, 참가 방식 바꾸기, 마감, 재개 뒤. 초대 링크는 싣지 않는다: 방장만 보는 값이라 멤버 모두가 받는 주소에 실으면 안 된다. 방장은 상세와 새로 만들기 응답으로 받는다 (2026-12-27). 파티 주소는 멤버만 구독하므로 `invite`도 싣는다 | 정보, 참가 방식, 상태, 초대 코드를 바꾼다 | FR-028 |
| `PARTY_DISSOLVED` | topic | `{}`. 방장이 해산할 때만. 마지막 멤버가 나가 해산되면 받을 사람이 없어 보내지 않는다 | 알리고 모집 페이지로 보낸다 | US9-AC8 |
| `KICKED` | 내보내진 회원의 user queue | `{partyId}`. 보낸 뒤 그 회원의 파티 주소 구독을 끊는다 | 알리고 모집 페이지로 보낸다 | US9-AC8 |
| `JOIN_REQUESTS_CHANGED` | 방장의 user queue | `{pendingCount}`. 신청, 취소, 승인, 거절 뒤와, 대기 신청이 저절로 취소될 때(신청자가 다른 파티에 들어감, 승인 방식에서 바뀜, 신청자 탈퇴) 그 파티의 방장에게 | 신청 목록을 다시 불러온다 | US9-AC9 |

## 개인 알림과의 관계

위 이벤트는 파티 화면을 바꾸는 것이다. 회원에게 가는 개인 알림(벨, 토스트, 브라우저 알림)은 따로 007의 `/user/queue/notifications`로 간다 (spec.md FR-029, research.md R13).

- 내보내지거나 해산되면 둘 다 간다: 파티 화면은 `KICKED`·`PARTY_DISSOLVED` 이벤트로 알리고 모집 페이지로 보낸다. 벨에는 `PARTY_KICKED`·`PARTY_DISSOLVED` 알림이 쌓인다
- 그 파티 화면을 보고 있었으면 알림 토스트는 띄우지 않는다 (007 FR-007, FR-029 관련 화면)

## 확인 방법

- 구독 권한과 이벤트 전달은 기존 `RealtimeAcceptanceTest`를 상속한 `PartyRealtimeAcceptanceTest`에서 STOMP 클라이언트로 확인한다 (plan.md Testing)
- 화면 e2e는 Playwright `page.routeWebSocket`으로 가짜 서버를 둔다
