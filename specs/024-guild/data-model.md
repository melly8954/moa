# Data Model: 길드 (guild)

테이블·열·인덱스 규칙은 `docs/db.md`를 따른다. 감사 열(created_at, updated_at, created_by, updated_by)은 모든 테이블에 있다. 마이그레이션은 파일 하나 `V<다음 번호>__guild.sql`에 테이블, 메뉴 시드, `tb_notification.type` COMMENT를 함께 둔다 (research.md R8).

## tb_guild (길드)

소프트 삭제(해산하면 deleted_at이 찬다). 엔터티 `Guild`.

| 컬럼 | 형 | 규칙 |
|---|---|---|
| id | BIGINT PK | |
| name | VARCHAR(20) NOT NULL | 표시 이름 (앞뒤 공백 뺌, 2~20자) |
| name_key | VARCHAR(20) NOT NULL | 이름 비교 키 (NFC, 앞뒤 공백 뺌, 소문자) |
| description | VARCHAR(500) NOT NULL | 소개 (0~500자) |
| game_code | VARCHAR(50) NULL | 주 게임 (`GAME` 그룹; NULL: 없음) |
| join_policy | VARCHAR(20) NOT NULL | `OPEN`, `APPROVAL`, `INVITE_ONLY` |
| owner_user_id | BIGINT NOT NULL | 지금 길드장 |
| member_count | INT NOT NULL | 길드원 수. 길드 락 안에서 늘고 준다 (목록 정렬용) |
| deleted_at, deleted_by | | 소프트 삭제 |
| active_key | 가상 컬럼 | deleted_at이 NULL이면 1 |

- `uk_guild_name_key_active_key (name_key, active_key)`: 해산하지 않은 길드 사이에서 이름이 겹치지 않는다 (FR-002)
- `idx_guild_list (join_policy, member_count, id)`: 길드 찾기 (FR-019)
- `idx_guild_owner_user_id (owner_user_id)`

## tb_guild_member (길드원)

하드 삭제. 엔터티 `GuildMember`.

| 컬럼 | 형 | 규칙 |
|---|---|---|
| id | BIGINT PK | |
| guild_id | BIGINT NOT NULL | |
| user_id | BIGINT NOT NULL | |
| role | VARCHAR(20) NOT NULL | `OWNER`, `MANAGER`, `MEMBER` |
| joined_at | DATETIME(6) NOT NULL | 들어온 시각 (길드장을 잇는 순서) |

- `uk_guild_member_guild_id_user_id (guild_id, user_id)`
- `idx_guild_member_user_id (user_id)`: 내 길드, 5개 상한

## tb_guild_join_request (가입 신청)

하드 삭제(처리된 신청은 상태로 남김). 엔터티 `GuildJoinRequest`.

| 컬럼 | 형 | 규칙 |
|---|---|---|
| id | BIGINT PK | |
| guild_id, user_id | BIGINT NOT NULL | |
| message | VARCHAR(200) NOT NULL | 한마디 (0~200자) |
| status | VARCHAR(20) NOT NULL | `PENDING`, `APPROVED`, `REJECTED`, `CANCELLED` |
| decided_at | DATETIME(6) NULL | |
| pending_key | 가상 컬럼 | PENDING이면 1 |

- `uk_guild_join_request_guild_id_user_id_pending_key`: 한 길드에 대기 신청은 하나 (FR-008)
- `idx_guild_join_request_user_id (user_id)`
- 거절 뒤 다시 신청: 같은 길드에 REJECTED이고 decided_at이 오늘(한국 시간)인 행이 있으면 B608 (FR-008)

## tb_guild_invitation (길드 초대)

하드 삭제(끝난 초대는 상태로 남김). 엔터티 `GuildInvitation`. 모양은 `tb_party_invitation`과 같다.

| 컬럼 | 형 | 규칙 |
|---|---|---|
| id | BIGINT PK | |
| guild_id | BIGINT NOT NULL | |
| inviter_user_id, invitee_user_id | BIGINT NOT NULL | |
| status | VARCHAR(20) NOT NULL | `PENDING`, `ACCEPTED`, `DECLINED`, `CANCELLED` |
| expires_at | DATETIME(6) NOT NULL | 보낸 시각 + 7일 |
| decided_at | DATETIME(6) NULL | |
| pending_key | 가상 컬럼 | PENDING이면 1 |

- `uk_guild_invitation_guild_id_invitee_user_id_pending_key`, `idx_guild_invitation_invitee_user_id`
- 해산하면 대기 초대를 CANCELLED로 바꾼다 (수락하면 B609, US4-AC7)

## tb_guild_ban (참가 제한)

하드 삭제. 엔터티 `GuildBan`. 내보내면 넣고, 초대 수락으로 지운다 (FR-007).

| 컬럼 | 형 | 규칙 |
|---|---|---|
| id | BIGINT PK | |
| guild_id, user_id | BIGINT NOT NULL | |

- `uk_guild_ban_guild_id_user_id`

## tb_guild_channel (채널)

소프트 삭제(지운 채널의 메시지를 보이지 않게). 엔터티 `GuildChannel`.

| 컬럼 | 형 | 규칙 |
|---|---|---|
| id | BIGINT PK | |
| guild_id | BIGINT NOT NULL | |
| name | VARCHAR(20) NOT NULL | 1~20자 |
| name_key | VARCHAR(20) NOT NULL | 이름 비교 키 (소문자) |
| sort_order | INT NOT NULL | 만든 순서. 맨 앞 채널(가장 작은 값)이 안내를 받는다 |
| deleted_at, deleted_by, active_key | | 소프트 삭제 |

- `uk_guild_channel_guild_id_name_key_active_key`: 같은 길드에 같은 이름 없음 (FR-013)
- `idx_guild_channel_guild_id_sort_order (guild_id, sort_order)`

## tb_guild_message (길드 메시지)

하드 삭제(지우는 기능 없음). 엔터티 `GuildMessage`. 파티 메시지와 같은 모양에 채널이 더해졌다.

| 컬럼 | 형 | 규칙 |
|---|---|---|
| id | BIGINT PK | 커서 |
| guild_id, channel_id | BIGINT NOT NULL | |
| type | VARCHAR(20) NOT NULL | `CHAT`, `SYSTEM` |
| sender_user_id | BIGINT NULL | SYSTEM이면 NULL |
| content | VARCHAR(1000) NULL | CHAT이면 1~1000자 |
| system_event | VARCHAR(30) NULL | `JOINED`, `LEFT`, `KICKED`, `ROLE_CHANGED`, `OWNER_CHANGED` |
| subject_user_id | BIGINT NULL | 안내 대상 |

- `idx_guild_message_channel_id_id (channel_id, id)`, `idx_guild_message_sender_user_id`, `idx_guild_message_subject_user_id`

## 메뉴 시드

`tb_menu`에 사용자 메뉴 두 줄 (FR-022): "길드"(`GUILDS`, `PUBLIC`, 아이콘 `castle`, 순서 32: 모집 30과 알림 35 사이), "내 길드"(`MY_GUILDS`, `MEMBER`, 아이콘 `castle`, 순서 45: 내 파티 40 다음). `screen_key`로 없을 때만 넣는다.

## 알림 종류

`tb_notification.type` COMMENT에 FR-020의 8종을 더한다.
