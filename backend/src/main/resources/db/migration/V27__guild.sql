-- moa: 길드 테이블, 길드 메뉴, 길드 알림 종류. 스펙 specs/024-guild (data-model.md, FR-020, FR-022)
-- 메뉴는 관리자가 화면에서 고치는 데이터라 없는 행만 넣고 있는 행은 고치지 않는다 (docs/db.md "마이그레이션")

-- 1. 길드 (소프트 삭제: 해산하면 deleted_at이 찬다)
CREATE TABLE tb_guild (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    name           VARCHAR(20)   NOT NULL COMMENT '이름 (앞뒤 공백 뺌, 2~20자)',
    name_key       VARCHAR(20)   NOT NULL COMMENT '이름 비교 키 (NFC, 앞뒤 공백 뺌, 소문자)',
    description    VARCHAR(500)  NOT NULL COMMENT '소개 (0~500자)',
    game_code      VARCHAR(50)   NULL     COMMENT '주 게임 코드 (GAME 그룹; NULL: 없음)',
    join_policy    VARCHAR(20)   NOT NULL COMMENT '참가 방식 (OPEN, APPROVAL, INVITE_ONLY)',
    owner_user_id  BIGINT        NOT NULL COMMENT '지금 길드장 회원 ID',
    member_count   INT           NOT NULL COMMENT '길드원 수 (길드 락 안에서 바꾼다. 목록 정렬용)',
    created_at     DATETIME(6)   NOT NULL,
    updated_at     DATETIME(6)   NOT NULL,
    created_by     BIGINT        NOT NULL,
    updated_by     BIGINT        NOT NULL,
    deleted_at     DATETIME(6)   NULL,
    deleted_by     BIGINT        NULL,
    active_key     TINYINT AS (IF(deleted_at IS NULL, 1, NULL)) VIRTUAL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_guild_name_key_active_key (name_key, active_key),
    KEY idx_guild_list (join_policy, member_count, id) COMMENT '길드 찾기 목록 (join_policy, member_count, id)',
    KEY idx_guild_owner_user_id (owner_user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '길드';

-- 2. 길드원 (하드 삭제)
CREATE TABLE tb_guild_member (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    guild_id    BIGINT       NOT NULL COMMENT '길드 ID',
    user_id     BIGINT       NOT NULL COMMENT '회원 ID',
    role        VARCHAR(20)  NOT NULL COMMENT '역할 (OWNER, MANAGER, MEMBER)',
    joined_at   DATETIME(6)  NOT NULL COMMENT '들어온 시각 (길드장을 잇는 순서)',
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    created_by  BIGINT       NOT NULL,
    updated_by  BIGINT       NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_guild_member_guild_id_user_id (guild_id, user_id),
    KEY idx_guild_member_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
    COMMENT = '길드원 (하드 삭제: 나가면 행을 지운다. 이력은 채널 안내로 남는다)';

-- 3. 가입 신청 (하드 삭제: 처리된 신청은 상태로 남김)
CREATE TABLE tb_guild_join_request (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    guild_id     BIGINT        NOT NULL COMMENT '길드 ID',
    user_id      BIGINT        NOT NULL COMMENT '신청한 회원 ID',
    message      VARCHAR(200)  NOT NULL COMMENT '한마디 (0~200자)',
    status       VARCHAR(20)   NOT NULL COMMENT '신청 상태 (PENDING, APPROVED, REJECTED, CANCELLED)',
    decided_at   DATETIME(6)   NULL     COMMENT '처리한 시각 (NULL: 대기 중)',
    created_at   DATETIME(6)   NOT NULL,
    updated_at   DATETIME(6)   NOT NULL,
    created_by   BIGINT        NOT NULL,
    updated_by   BIGINT        NOT NULL,
    pending_key  TINYINT AS (IF(status = 'PENDING', 1, NULL)) VIRTUAL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_guild_join_request_guild_id_user_id_pending_key (guild_id, user_id, pending_key),
    KEY idx_guild_join_request_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
    COMMENT = '길드 가입 신청 (하드 삭제: 처리된 신청은 상태로 남김)';

-- 4. 길드 초대 (하드 삭제: 끝난 초대는 상태로 남김. 해산하면 대기 초대를 CANCELLED로)
CREATE TABLE tb_guild_invitation (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    guild_id         BIGINT       NOT NULL COMMENT '길드 ID',
    inviter_user_id  BIGINT       NOT NULL COMMENT '초대한 길드장·운영진 회원 ID',
    invitee_user_id  BIGINT       NOT NULL COMMENT '초대받은 회원 ID',
    status           VARCHAR(20)  NOT NULL COMMENT '초대 상태 (PENDING, ACCEPTED, DECLINED, CANCELLED)',
    expires_at       DATETIME(6)  NOT NULL COMMENT '만료 시각 (보낸 시각 + 7일)',
    decided_at       DATETIME(6)  NULL     COMMENT '수락·거절·취소한 시각 (NULL: 대기 중)',
    created_at       DATETIME(6)  NOT NULL,
    updated_at       DATETIME(6)  NOT NULL,
    created_by       BIGINT       NOT NULL,
    updated_by       BIGINT       NOT NULL,
    pending_key      TINYINT AS (IF(status = 'PENDING', 1, NULL)) VIRTUAL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_guild_invitation_guild_id_invitee_user_id_pending_key (guild_id, invitee_user_id, pending_key),
    KEY idx_guild_invitation_invitee_user_id (invitee_user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
    COMMENT = '길드 초대 (하드 삭제: 끝난 초대는 상태로 남김)';

-- 5. 참가 제한 (하드 삭제: 초대 수락으로 지운다)
CREATE TABLE tb_guild_ban (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    guild_id    BIGINT       NOT NULL COMMENT '길드 ID',
    user_id     BIGINT       NOT NULL COMMENT '내보내진 회원 ID',
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    created_by  BIGINT       NOT NULL,
    updated_by  BIGINT       NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_guild_ban_guild_id_user_id (guild_id, user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
    COMMENT = '길드 참가 제한 (하드 삭제: 운영진 초대를 수락하면 지운다)';

-- 6. 채널 (소프트 삭제: 지운 채널의 메시지를 보이지 않게)
CREATE TABLE tb_guild_channel (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    guild_id    BIGINT       NOT NULL COMMENT '길드 ID',
    name        VARCHAR(20)  NOT NULL COMMENT '이름 (1~20자)',
    name_key    VARCHAR(20)  NOT NULL COMMENT '이름 비교 키 (앞뒤 공백 뺌, 소문자)',
    sort_order  INT          NOT NULL COMMENT '순서 (만든 순서. 가장 작은 채널이 안내를 받는다)',
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    created_by  BIGINT       NOT NULL,
    updated_by  BIGINT       NOT NULL,
    deleted_at  DATETIME(6)  NULL,
    deleted_by  BIGINT       NULL,
    active_key  TINYINT AS (IF(deleted_at IS NULL, 1, NULL)) VIRTUAL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_guild_channel_guild_id_name_key_active_key (guild_id, name_key, active_key),
    KEY idx_guild_channel_guild_id_sort_order (guild_id, sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '길드 채널';

-- 7. 길드 메시지 (하드 삭제: 지우는 기능이 없다)
CREATE TABLE tb_guild_message (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    guild_id         BIGINT         NOT NULL COMMENT '길드 ID',
    channel_id       BIGINT         NOT NULL COMMENT '채널 ID',
    type             VARCHAR(20)    NOT NULL COMMENT '종류 (CHAT, SYSTEM)',
    sender_user_id   BIGINT         NULL     COMMENT '보낸 회원 ID (SYSTEM이면 NULL)',
    content          VARCHAR(1000)  NULL     COMMENT '내용 (CHAT이면 1~1000자, SYSTEM이면 NULL)',
    system_event     VARCHAR(30)    NULL     COMMENT '안내 종류 (JOINED, LEFT, KICKED, ROLE_CHANGED, OWNER_CHANGED)',
    subject_user_id  BIGINT         NULL     COMMENT '안내의 대상 회원 ID',
    created_at       DATETIME(6)    NOT NULL,
    updated_at       DATETIME(6)    NOT NULL,
    created_by       BIGINT         NOT NULL,
    updated_by       BIGINT         NOT NULL,
    PRIMARY KEY (id),
    KEY idx_guild_message_channel_id_id (channel_id, id),
    KEY idx_guild_message_sender_user_id (sender_user_id),
    KEY idx_guild_message_subject_user_id (subject_user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
    COMMENT = '길드 메시지 (하드 삭제: 지우는 기능이 없고 해산해도 남긴다)';

-- 8. 사용자 메뉴 "길드"(누구나)와 "내 길드"(회원만) (spec.md FR-022, 001 FR-007). 모집(30) 다음, 내 파티(40) 다음에 둔다
INSERT INTO tb_menu (parent_id, name, screen_key, icon, sort_order, enabled, audience, visibility,
                     created_at, updated_at, created_by, updated_by)
SELECT NULL, v.name, v.screen_key, v.icon, v.sort_order, TRUE, 'USER', v.visibility, NOW(6), NOW(6), 1, 1
FROM (SELECT '길드' AS name, 'GUILDS' AS screen_key, 'castle' AS icon, 'PUBLIC' AS visibility, 32 AS sort_order
      UNION ALL SELECT '내 길드', 'MY_GUILDS', 'castle', 'MEMBER', 45) v
WHERE NOT EXISTS (SELECT 1 FROM tb_menu t WHERE t.screen_key = v.screen_key AND t.deleted_at IS NULL);

-- 9. 알림 종류 COMMENT에 길드 알림 8개 (spec.md FR-020). 타입은 그대로 옮겨 적는다
ALTER TABLE tb_notification
    MODIFY COLUMN type VARCHAR(30) NOT NULL COMMENT '알림 종류 (SYSTEM, INQUIRY_ANSWERED, PARTY_APPLIED, PARTY_APPROVED, PARTY_REJECTED, PARTY_HOST_CHANGED, PARTY_KICKED, PARTY_DISSOLVED, PARTY_INVITED, GUILD_INVITED, GUILD_APPLIED, GUILD_APPROVED, GUILD_REJECTED, GUILD_KICKED, GUILD_ROLE_CHANGED, GUILD_OWNER_CHANGED, GUILD_DISBANDED)';
