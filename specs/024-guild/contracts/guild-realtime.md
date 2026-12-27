# Contract: 길드 실시간 이벤트

파티(`008-party` contracts/party-realtime.md)와 같은 STOMP 연결을 쓴다. 모양은 `{type, guildId, payload, occurredAt}`이고 커밋한 뒤에만 보낸다.

## 구독

| 주소 | 누가 | 검사 |
|---|---|---|
| `/topic/guilds/{id}` | 그 길드의 길드원 | 구독할 때 서버가 길드원인지 본다. 아니면 막는다. 나가거나 내보내지면 서버가 구독을 끊는다 |
| `/user/queue/guilds` | 로그인한 회원 | 나에게만 오는 일 |

화면은 길드원일 때만 `/topic/guilds/{id}`를 구독한다. 막힌 구독은 알림과 함께 쓰는 연결을 끊을 수 있기 때문이다 (008 research R3).

## 이벤트

| type | 주소 | payload | 언제 |
|---|---|---|---|
| `MESSAGE` | 길드 | GuildMessage (channelId 포함) | 메시지·안내가 남음 (US3-AC1, US3-AC6) |
| `MEMBERS_CHANGED` | 길드 | `{members, memberCount, ownerUserId}` | 가입, 나감, 내보냄, 역할·길드장 바뀜 |
| `GUILD_UPDATED` | 길드 | `{name, description, gameCode, joinPolicy}` | 길드장이 정보를 고침 |
| `CHANNELS_CHANGED` | 길드 | `{channels: [{id, name}]}` | 채널을 더하고 바꾸고 지움 |
| `GUILD_DISBANDED` | 길드 | `{}` | 해산 |
| `KICKED` | 개인 | `{guildId}` | 내가 내보내짐 (US5-AC7) |
| `JOIN_REQUESTS_CHANGED` | 개인 | `{guildId, pendingCount}` | 길드장·운영진에게, 신청이 오거나 취소·처리됨 |

다시 이어진 뒤 빠진 메시지는 화면이 채널 메시지를 `after`로 다시 읽어 채운다 (US3-AC7).
